package net.fusionapp.project;

import com.android.tools.smali.dexlib2.DexFileFactory;
import com.android.tools.smali.dexlib2.Opcodes;
import com.android.tools.smali.dexlib2.dexbacked.DexBackedDexFile;
import com.android.tools.smali.dexlib2.iface.ClassDef;
import com.android.tools.smali.dexlib2.writer.io.FileDataStore;
import com.android.tools.smali.dexlib2.writer.pool.DexPool;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * MT Manager style DEX redistribution ("DEX 重新划分").
 *
 * <p>Every class of every root-level {@code classes*.dex} of the APK being packaged
 * (including the template's own {@code classes.dex}) and of the project DEX files
 * under {@code assets/libs} is pooled again and written to the minimum number of DEX
 * files so that none of the 16-bit constant pools (method_ids, field_ids, type_ids,
 * proto_ids, call sites, method handles) exceeds the limit, 65536 entries by default.
 * The original root files are only replaced after every output DEX has been written
 * successfully; merged {@code assets/libs} DEX files are removed only after that.
 * A failure keeps the input untouched.</p>
 *
 * <p>This class is plain Java on purpose: it does not touch Android APIs so the exact
 * same code can be exercised on the host with real DEX files.</p>
 */
public final class DexRepartitioner {

    /** method_ids and the other 16-bit index pools per output DEX. */
    public static final int DEFAULT_MAX_METHODS = 65536;

    private static final Pattern ROOT_DEX = Pattern.compile("^classes(\\d*)\\.dex$");
    private static final String TEMP_DIR_NAME = ".dex_repartition_tmp";

    public interface Listener {
        void log(String message);
    }

    public static final class Result {
        public int inputDexCount;
        public int outputDexCount;
        public int classCount;
        public int duplicateClassCount;
    }

    private DexRepartitioner() {
    }

    /**
     * Redistributes all classes from the root {@code classes*.dex} files into new
     * {@code classes.dex}, {@code classes2.dex}, ... files written to {@code root}.
     *
     * @param root       the extracted APK working directory
     * @param maxMethods maximum entries in any 16-bit constant pool of one DEX
     * @param listener   optional progress log sink
     */
    public static Result run(File root, int maxMethods, Listener listener) throws IOException {
        if (root == null || !root.isDirectory()) {
            throw new IOException("APK 工作目录不存在");
        }
        if (maxMethods <= 0 || maxMethods > DEFAULT_MAX_METHODS) {
            throw new IllegalArgumentException("无效的 DEX 索引上限: " + maxMethods);
        }
        Result result = new Result();
        long startedAt = System.currentTimeMillis();
        List<File> rootInputs = rootDexFiles(root);
        File libsDir = new File(new File(root, "assets"), "libs");
        List<File> libsInputs = libsDexFiles(libsDir);
        List<File> inputs = new ArrayList<>(rootInputs);
        inputs.addAll(libsInputs);
        result.inputDexCount = inputs.size();
        if (inputs.isEmpty()) {
            log(listener, "DEX 重新划分：未发现可重新划分的 DEX（APK 根目录 classes*.dex 或 assets/libs/*.dex）");
            return result;
        }
        if (inputs.size() <= 1) {
            // The project only has the template's own classes.dex: nothing would be
            // gained by rewriting it, so skip the whole redistribution.
            log(listener, "DEX 重新划分：整个工程只有 1 个 DEX（"
                    + displayName(inputs.get(0), root) + "），无需重新划分");
            return result;
        }
        long totalInputClasses = 0;
        long totalInputMethods = 0;
        for (File input : inputs) {
            int[] headerCounts = readHeaderCounts(input);
            totalInputMethods += headerCounts[0];
            totalInputClasses += headerCounts[1];
        }

        File tempDir = new File(root, TEMP_DIR_NAME);
        deleteTree(tempDir);
        if (!tempDir.mkdirs() && !tempDir.isDirectory()) {
            throw new IOException("无法创建 DEX 重新划分临时目录: " + tempDir);
        }
        try {
            Opcodes opcodes;
            try {
                int dexVersion = maxDexVersion(inputs);
                opcodes = Opcodes.forDexVersion(dexVersion);
            } catch (Throwable error) {
                throw new IOException("不支持的 DEX 版本: " + describe(error), error);
            }
            log(listener, "DEX 重新划分：开始，共 " + inputs.size() + " 个 DEX（根目录 "
                    + rootInputs.size() + " 个、assets/libs " + libsInputs.size()
                    + " 个，含模板 classes.dex），" + totalInputClasses + " 个类、"
                    + totalInputMethods + " 个方法引用；每个 DEX 最多 " + maxMethods
                    + " 个方法/字段/类型等索引");

            List<File> outputs = new ArrayList<>();
            Set<String> seenTypes = new HashSet<>();
            DexPool pool = new DexPool(opcodes);
            int poolClasses = 0;
            int totalClasses = 0;
            int skippedDuplicates = 0;

            int processedInputs = 0;
            long processedClasses = 0;
            String readProgress = "已读取 0/" + inputs.size() + " 个 DEX";
            for (int inputIndex = 0; inputIndex < inputs.size(); inputIndex++) {
                File input = inputs.get(inputIndex);
                DexBackedDexFile dex;
                try {
                    dex = DexFileFactory.loadDexFile(input, null);
                } catch (Throwable error) {
                    throw new IOException("无法读取 DEX " + input.getName() + ": "
                            + describe(error), error);
                }
                int inputClasses = 0;
                for (ClassDef classDef : dex.getClasses()) {
                    processedClasses++;
                    String type = classDef.getType();
                    if (!seenTypes.add(type)) {
                        skippedDuplicates++;
                        continue;
                    }
                    pool.mark();
                    boolean overflow;
                    try {
                        pool.internClass(classDef);
                        overflow = pool.hasOverflowed(maxMethods);
                    } catch (Throwable error) {
                        pool.reset();
                        throw new IOException("无法写入类 " + type + ": " + describe(error), error);
                    }
                    if (overflow) {
                        pool.reset();
                        if (poolClasses == 0) {
                            throw new IOException("单个类超出上限 " + maxMethods + ": " + type);
                        }
                        outputs.add(writePool(pool, outputs.size() + 1, tempDir, listener,
                                "读取第 " + (inputIndex + 1) + "/" + inputs.size() + " 个 DEX"));
                        pool = new DexPool(opcodes);
                        pool.mark();
                        try {
                            pool.internClass(classDef);
                        } catch (Throwable error) {
                            throw new IOException("无法写入类 " + type + ": "
                                    + describe(error), error);
                        }
                        if (pool.hasOverflowed(maxMethods)) {
                            throw new IOException("单个类超出上限 " + maxMethods + ": " + type);
                        }
                        poolClasses = 1;
                    } else {
                        poolClasses++;
                    }
                    totalClasses++;
                    inputClasses++;
                }
                processedInputs++;
                log(listener, "DEX 重新划分：读取 [" + processedInputs + "/" + inputs.size()
                        + "，输入进度 " + percent(processedInputs, inputs.size()) + "%] "
                        + displayName(input, root) + "：本次 " + inputClasses + " 个类；累计 "
                        + processedClasses + "/" + totalInputClasses + " 个类（"
                        + percent(processedClasses, totalInputClasses) + "%）");
                readProgress = "已读取 " + processedInputs + "/" + inputs.size() + " 个 DEX";
                dex = null;
            }
            if (poolClasses > 0) {
                outputs.add(writePool(pool, outputs.size() + 1, tempDir, listener, readProgress));
            }
            pool = null;

            result.classCount = totalClasses;
            result.duplicateClassCount = skippedDuplicates;
            result.outputDexCount = outputs.size();
            if (totalClasses == 0) {
                log(listener, "DEX 重新划分：未发现可重新划分的类，保留原 DEX");
                return result;
            }
            if (skippedDuplicates > 0) {
                log(listener, "DEX 重新划分：跳过 " + skippedDuplicates + " 个重复类（保留先出现的定义）");
            }
            replaceRootDexFiles(root, rootInputs, outputs, tempDir);
            int removedLibs = 0;
            for (File libsDex : libsInputs) {
                if (libsDex.exists()) {
                    if (libsDex.delete()) {
                        removedLibs++;
                    } else {
                        log(listener, "DEX 重新划分：警告，无法删除 " + displayName(libsDex, root));
                    }
                }
            }
            if (removedLibs > 0) {
                log(listener, "DEX 重新划分：已并入并移除 assets/libs 下 " + removedLibs + " 个 DEX");
            }
            File[] libsLeft = libsDir.listFiles();
            if (removedLibs > 0 && libsLeft != null && libsLeft.length == 0) {
                //noinspection ResultOfMethodCallIgnored
                libsDir.delete();
            }
            long elapsed = Math.max(0, System.currentTimeMillis() - startedAt);
            log(listener, "DEX 重新划分完成：" + result.inputDexCount + " 个 DEX → "
                    + result.outputDexCount + " 个 DEX，" + totalClasses + " 个类"
                    + (skippedDuplicates > 0 ? "（跳过 " + skippedDuplicates + " 个重复类）" : "")
                    + "，耗时 " + (elapsed / 1000) + "." + ((elapsed % 1000) / 100) + " 秒");
            return result;
        } finally {
            deleteTree(tempDir);
        }
    }

    private static File writePool(DexPool pool, int index, File tempDir, Listener listener,
                                  String progress) throws IOException {
        String name = dexName(index);
        File target = new File(tempDir, name);
        if (target.exists()) {
            //noinspection ResultOfMethodCallIgnored
            target.delete();
        }
        FileDataStore store = null;
        try {
            store = new FileDataStore(target);
            pool.writeTo(store);
        } catch (Throwable error) {
            throw new IOException("写入 " + name + " 失败: " + describe(error), error);
        } finally {
            if (store != null) {
                try {
                    store.close();
                } catch (IOException ignored) {
                    // ignore
                }
            }
        }
        int[] counts = readHeaderCounts(target);
        log(listener, "DEX 重新划分：写出 " + name + "："
                + counts[1] + " 个类，" + counts[0] + " 个方法引用（" + progress + "）");
        return target;
    }

    /**
     * Moves the original root DEX files into the temp backup directory and then moves
     * the freshly written DEX files into the root. On failure everything is restored.
     */
    private static void replaceRootDexFiles(File root, List<File> inputs, List<File> outputs,
                                            File tempDir) throws IOException {
        File backupDir = new File(tempDir, "old");
        if (!backupDir.isDirectory() && !backupDir.mkdirs() && !backupDir.isDirectory()) {
            throw new IOException("无法创建 DEX 备份目录: " + backupDir);
        }
        try {
            for (File input : inputs) {
                File backup = new File(backupDir, input.getName());
                if (!input.renameTo(backup)) {
                    throw new IOException("无法备份 " + input.getName());
                }
            }
            for (File output : outputs) {
                File target = new File(root, output.getName());
                if (target.exists() && !target.delete()) {
                    throw new IOException("无法覆盖 " + output.getName());
                }
                if (!output.renameTo(target)) {
                    throw new IOException("无法写入 " + output.getName());
                }
            }
        } catch (Throwable error) {
            // Remove whatever new DEX files were already placed in the root.
            for (File output : outputs) {
                File target = new File(root, output.getName());
                if (target.exists()) {
                    //noinspection ResultOfMethodCallIgnored
                    target.delete();
                }
            }
            // Restore the original DEX files.
            File[] backups = backupDir.listFiles();
            if (backups != null) {
                for (File backup : backups) {
                    File target = new File(root, backup.getName());
                    if (!backup.renameTo(target)) {
                        try {
                            copyFile(backup, target);
                            //noinspection ResultOfMethodCallIgnored
                            backup.delete();
                        } catch (IOException ignored) {
                            // Best effort; the working directory is a temporary copy.
                        }
                    }
                }
            }
            if (error instanceof IOException) {
                throw (IOException) error;
            }
            throw new IOException("替换 DEX 文件失败: " + describe(error), error);
        }
    }

    /** Method ids count and class defs count from the DEX header. */
    private static int[] readHeaderCounts(File file) throws IOException {
        byte[] header = new byte[0x64];
        FileInputStream in = new FileInputStream(file);
        try {
            int offset = 0;
            while (offset < header.length) {
                int read = in.read(header, offset, header.length - offset);
                if (read < 0) {
                    break;
                }
                offset += read;
            }
            if (offset < header.length) {
                throw new IOException("DEX 头部不完整: " + file.getName());
            }
        } finally {
            try {
                in.close();
            } catch (IOException ignored) {
                // ignore
            }
        }
        return new int[]{readIntLE(header, 0x58), readIntLE(header, 0x60)};
    }

    private static int readIntLE(byte[] data, int offset) {
        return (data[offset] & 0xff)
                | ((data[offset + 1] & 0xff) << 8)
                | ((data[offset + 2] & 0xff) << 16)
                | ((data[offset + 3] & 0xff) << 24);
    }

    private static int maxDexVersion(List<File> inputs) throws IOException {
        int max = -1;
        for (File input : inputs) {
            byte[] magic = new byte[8];
            FileInputStream in = new FileInputStream(input);
            try {
                int offset = 0;
                while (offset < magic.length) {
                    int read = in.read(magic, offset, magic.length - offset);
                    if (read < 0) {
                        break;
                    }
                    offset += read;
                }
                if (offset < magic.length || magic[0] != 'd' || magic[1] != 'e'
                        || magic[2] != 'x' || magic[3] != '\n') {
                    throw new IOException("不是有效的 DEX 文件: " + input.getName());
                }
            } finally {
                try {
                    in.close();
                } catch (IOException ignored) {
                    // ignore
                }
            }
            int version = 0;
            for (int i = 4; i < 7; i++) {
                char c = (char) (magic[i] & 0xff);
                if (c < '0' || c > '9') {
                    throw new IOException("无法识别的 DEX 版本: " + input.getName());
                }
                version = version * 10 + (c - '0');
            }
            if (version > max) {
                max = version;
            }
        }
        if (max < 0) {
            throw new IOException("没有可读取的 DEX");
        }
        return max;
    }

    private static List<File> rootDexFiles(File root) {
        List<File> dexFiles = new ArrayList<>();
        File[] children = root.listFiles();
        if (children == null) {
            return dexFiles;
        }
        for (File child : children) {
            if (child.isFile() && ROOT_DEX.matcher(child.getName()).matches()) {
                dexFiles.add(child);
            }
        }
        Collections.sort(dexFiles, new Comparator<File>() {
            @Override
            public int compare(File left, File right) {
                int a = dexIndex(left.getName());
                int b = dexIndex(right.getName());
                if (a != b) {
                    return a < b ? -1 : 1;
                }
                return left.getName().compareToIgnoreCase(right.getName());
            }
        });
        return dexFiles;
    }

    /** Top-level project DEX files under {@code assets/libs} (what DEX migration used). */
    private static List<File> libsDexFiles(File libsDir) {
        List<File> dexFiles = new ArrayList<>();
        File[] children = libsDir == null ? null : libsDir.listFiles();
        if (children == null) {
            return dexFiles;
        }
        for (File child : children) {
            if (child.isFile()
                    && child.getName().toLowerCase(Locale.ROOT).endsWith(".dex")) {
                dexFiles.add(child);
            }
        }
        Collections.sort(dexFiles, new Comparator<File>() {
            @Override
            public int compare(File left, File right) {
                int a = dexIndex(left.getName());
                int b = dexIndex(right.getName());
                if (a != b) {
                    return a < b ? -1 : 1;
                }
                return left.getName().compareToIgnoreCase(right.getName());
            }
        });
        return dexFiles;
    }

    private static String displayName(File input, File root) {
        String rootPath = root.getAbsoluteFile().getPath();
        String path = input.getAbsoluteFile().getPath();
        if (path.startsWith(rootPath + File.separator)) {
            return path.substring(rootPath.length() + 1).replace(File.separatorChar, '/');
        }
        return input.getName();
    }

    private static int percent(long done, long total) {
        if (total <= 0) {
            return 100;
        }
        long value = done * 100L / total;
        return (int) Math.max(0L, Math.min(100L, value));
    }

    private static int dexIndex(String name) {
        Matcher matcher = ROOT_DEX.matcher(name);
        if (matcher.matches()) {
            String digits = matcher.group(1);
            if (digits == null || digits.isEmpty()) {
                return 1;
            }
            try {
                return Integer.parseInt(digits);
            } catch (NumberFormatException ignored) {
                // fall through
            }
        }
        return Integer.MAX_VALUE;
    }

    private static String dexName(int index) {
        return index == 1 ? "classes.dex" : "classes" + index + ".dex";
    }

    private static void log(Listener listener, String message) {
        if (listener != null) {
            listener.log(message);
        }
    }

    private static String describe(Throwable error) {
        if (error == null) {
            return "未知错误";
        }
        String message = error.getMessage();
        if (message == null || message.trim().isEmpty()) {
            message = error.getClass().getSimpleName();
        }
        message = message.replace('\n', ' ').replace('\r', ' ').trim();
        if (message.length() > 160) {
            message = message.substring(0, 157) + "...";
        }
        return message;
    }

    private static void copyFile(File src, File dst) throws IOException {
        FileInputStream in = new FileInputStream(src);
        java.io.FileOutputStream out = new java.io.FileOutputStream(dst);
        try {
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            out.flush();
        } finally {
            try {
                in.close();
            } catch (IOException ignored) {
                // ignore
            }
            try {
                out.close();
            } catch (IOException ignored) {
                // ignore
            }
        }
    }

    private static void deleteTree(File file) {
        if (file == null || !file.exists()) {
            return;
        }
        if (file.isDirectory()) {
            File[] children = file.listFiles();
            if (children != null) {
                for (File child : children) {
                    deleteTree(child);
                }
            }
        }
        //noinspection ResultOfMethodCallIgnored
        file.delete();
    }
}
