package net.fusionapp.project;

import android.content.Context;
import android.util.Log;

import com.android.dex.Dex;
import com.android.dx.command.dexer.DxContext;
import com.android.dx.merge.CollisionPolicy;
import com.android.dx.merge.DexMerger;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Packaging-time DEX migration (IDE setting "dex_migration").
 *
 * <p>When enabled, the top-level {@code *.dex} files of the project's {@code libs} directory
 * (copied into the packaged APK's {@code assets/libs}) are merged with AOSP dx's
 * {@link DexMerger} and written as {@code classes2.dex} (or the next free index after
 * existing root dex files). The template's own {@code classes.dex} is never read or
 * modified. If merging all at once fails (for example duplicate classes or a 64K
 * DEX limit), the project DEX files are folded one by one into the merge result:
 * a DEX that cannot be added is skipped, the remaining compatible DEX files are
 * still merged into one class file, and every skipped DEX is moved separately to
 * its own {@code classesN.dex}. The {@code libs} directory is removed only when
 * it becomes empty; otherwise the remaining (non-dex) files stay there untouched.</p>
 */
public final class DexMigration {

    private static final String TAG = "DexMigration";
    private static final String PREF_KEY = "dex_migration";
    private static final Pattern ROOT_DEX = Pattern.compile("^classes(\\d*)\\.dex$");
    private static final Comparator<File> DEX_FILE_ORDER = new Comparator<File>() {
        @Override
        public int compare(File left, File right) {
            int a = dexIndex(left.getName());
            int b = dexIndex(right.getName());
            if (a != b) {
                return a < b ? -1 : 1;
            }
            return left.getName().compareToIgnoreCase(right.getName());
        }
    };

    private DexMigration() {
    }

    /**
     * @param context   used to read the "dex_migration" default shared preference
     * @param assetsDir the {@code assets} directory of the extracted APK being packaged
     */
    public static void migrate(Context context, File assetsDir) {
        if (context == null || assetsDir == null) {
            return;
        }
        if (ProjectBuildConfig.isActive(PREF_KEY)) {
            if (ProjectBuildConfig.isActive(ProjectBuildConfig.KEY_DEX_REPARTITION)) {
                // Repartitioning pools every root DEX and assets/libs DEX anyway, so
                // running dx's DexMerger here first would just repeat the work. Only
                // move the project DEX files to the APK root and let repartition do
                // the single parsing/grouping pass.
                moveProjectDex(assetsDir);
            } else {
                migrateProjectDex(assetsDir);
            }
        }
        // "DEX 重新划分" is only allowed when DEX migration is enabled, and always
        // runs after the migration pass has moved/merged assets/libs DEX into the
        // APK root.
        DexRepartition.runIfEnabled(assetsDir.getParentFile());
    }

    /**
     * Repartition-only migration: move assets/libs/*.dex to classesN.dex at the APK
     * root without merging or parsing them. DexRepartition then reads the root DEX
     * together with the template DEX and regroups everything in one pass.
     */
    private static void moveProjectDex(File assetsDir) {
        try {
            File libs = new File(assetsDir, "libs");
            List<File> dexFiles = collectLibsDexFiles(libs);
            if (dexFiles.isEmpty()) {
                ProjectBuildEvents.log("DEX 迁移：未发现可迁移的 DEX 文件");
                return;
            }
            File root = assetsDir.getParentFile();
            if (root == null) {
                return;
            }
            ProjectBuildEvents.log("DEX 迁移：重新划分已开启，仅移动 DEX，不做合并");
            int index = nextDexIndex(root);
            int moved = 0;
            for (File dex : dexFiles) {
                File target = new File(root, "classes" + index + ".dex");
                if (!moveFile(dex, target)) {
                    Log.w(TAG, "unable to move " + dex.getAbsolutePath()
                            + " to " + target.getAbsolutePath());
                    ProjectBuildEvents.log("DEX 迁移：无法移动 " + dex.getName()
                            + "，留给重新划分处理");
                    continue;
                }
                Log.i(TAG, "migrated (no merge) " + dex.getName()
                        + " -> " + target.getName());
                ProjectBuildEvents.log("DEX 迁移：" + dex.getName() + " → "
                        + target.getName());
                index++;
                moved++;
            }
            if (moved > 0) {
                File[] remaining = libs.listFiles();
                if (remaining != null && remaining.length == 0) {
                    //noinspection ResultOfMethodCallIgnored
                    libs.delete();
                }
            }
        } catch (Throwable t) {
            Log.w(TAG, "dex move failed", t);
            ProjectBuildEvents.log("DEX 迁移失败：" + t.getMessage());
        }
    }

    private static void migrateProjectDex(File assetsDir) {
        try {
            File libs = new File(assetsDir, "libs");
            List<File> dexFiles = collectLibsDexFiles(libs);
            if (dexFiles.isEmpty()) {
                ProjectBuildEvents.log("DEX 迁移：未发现可迁移的 DEX 文件");
                return;
            }
            File root = assetsDir.getParentFile();
            if (root == null) {
                return;
            }
            int next = nextDexIndex(root);
            List<Dex> validDexes = new ArrayList<>();
            List<File> validFiles = new ArrayList<>();
            for (File file : dexFiles) {
                try {
                    validDexes.add(new Dex(file));
                    validFiles.add(file);
                } catch (Throwable error) {
                    Log.w(TAG, "unable to read dex, migrating separately: "
                            + file.getAbsolutePath(), error);
                    ProjectBuildEvents.log("DEX 迁移：跳过无法读取的 DEX "
                            + file.getName() + "（" + describeError(error)
                            + "），将单独迁移");
                }
            }
            Dex mergedDex = null;
            List<File> mergedSources = new ArrayList<>();
            if (validDexes.size() > 1) {
                try {
                    mergedDex = mergeDexes(validDexes);
                    if (mergedDex == null) {
                        throw new IOException("DexMerger returned null");
                    }
                    mergedSources.addAll(validFiles);
                } catch (Throwable error) {
                    Log.w(TAG, "full dex merge failed, trying a compatible subset: " + error,
                            error);
                    ProjectBuildEvents.log("DEX 迁移：整体合并失败，尝试跳过不兼容 DEX 后继续合并");
                    Dex accumulator = validDexes.get(0);
                    List<File> accumulatorSources = new ArrayList<>();
                    accumulatorSources.add(validFiles.get(0));
                    List<Dex> selectedDexes = new ArrayList<>();
                    selectedDexes.add(validDexes.get(0));
                    for (int i = 1; i < validDexes.size(); i++) {
                        File candidate = validFiles.get(i);
                        try {
                            Dex nextMerged = mergeDexes(
                                    Arrays.asList(accumulator, validDexes.get(i)));
                            if (nextMerged == null) {
                                throw new IOException("DexMerger returned null");
                            }
                            accumulator = nextMerged;
                            accumulatorSources.add(candidate);
                            selectedDexes.add(validDexes.get(i));
                        } catch (Throwable mergeError) {
                            Log.w(TAG, "skip dex from merge: " + candidate.getAbsolutePath(),
                                    mergeError);
                            ProjectBuildEvents.log("DEX 迁移：跳过合并 " + candidate.getName()
                                    + "（" + describeError(mergeError) + "），将单独迁移");
                        }
                    }
                    if (accumulatorSources.size() > 1) {
                        // The incremental result proves the selected subset is compatible.
                        // Merge the original inputs once so the final artifact is identical
                        // to a normal one-shot merge of that same subset (and no larger).
                        try {
                            Dex canonical = mergeDexes(selectedDexes);
                            mergedDex = canonical != null ? canonical : accumulator;
                        } catch (Throwable finalError) {
                            Log.w(TAG, "unable to re-merge selected dex; using incremental result",
                                    finalError);
                            mergedDex = accumulator;
                        }
                        mergedSources.addAll(accumulatorSources);
                    }
                }
            }

            int index = next;
            boolean mergedWritten = false;
            if (mergedDex != null) {
                if (writeMergedDex(root, index, mergedDex)) {
                    mergedWritten = true;
                    Log.i(TAG, "merged " + mergedSources.size()
                            + " project dex -> classes" + index + ".dex");
                    ProjectBuildEvents.log("DEX 迁移：合并 " + mergedSources.size()
                            + " 个 DEX → classes" + index + ".dex");
                    for (File source : mergedSources) {
                        if (!source.delete() && source.exists()) {
                            Log.w(TAG, "merged dex could not remove source: "
                                    + source.getAbsolutePath());
                        }
                    }
                    index++;
                } else {
                    Log.w(TAG, "unable to write merged dex; migrating each dex separately");
                    ProjectBuildEvents.log("DEX 迁移：写入合并结果失败，改回逐个迁移");
                }
            }
            for (File dex : dexFiles) {
                if (mergedWritten && mergedSources.contains(dex)) {
                    continue;
                }
                File target = new File(root, "classes" + index + ".dex");
                if (!moveFile(dex, target)) {
                    Log.w(TAG, "unable to move " + dex.getAbsolutePath()
                            + " to " + target.getAbsolutePath());
                    continue;
                }
                Log.i(TAG, "migrated " + dex.getName() + " -> " + target.getName());
                ProjectBuildEvents.log("DEX 迁移：" + dex.getName() + " → "
                        + target.getName());
                index++;
            }
            File[] remaining = libs.listFiles();
            if (remaining != null && remaining.length == 0) {
                //noinspection ResultOfMethodCallIgnored
                libs.delete();
            }
        } catch (Throwable t) {
            Log.w(TAG, "dex migration failed", t);
            ProjectBuildEvents.log("DEX 迁移失败：" + t.getMessage());
        }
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

    /** Top-level *.dex files of assets/libs, ordered by classesN index then name. */
    private static List<File> collectLibsDexFiles(File libs) {
        List<File> dexFiles = new ArrayList<>();
        if (libs == null || !libs.isDirectory()) {
            return dexFiles;
        }
        File[] children = libs.listFiles();
        if (children == null) {
            return dexFiles;
        }
        for (File child : children) {
            if (child.isFile() && child.getName().toLowerCase(Locale.ROOT).endsWith(".dex")) {
                dexFiles.add(child);
            }
        }
        Collections.sort(dexFiles, DEX_FILE_ORDER);
        return dexFiles;
    }

    /**
     * Merge the supplied already-validated DEX files using AOSP dx's DexMerger.
     * The template's classes.dex is deliberately NOT an input and is not touched.
     * CollisionPolicy.FAIL ensures that conflicting classes are never dropped;
     * callers handle such failures by skipping the DEX that could not be added.
     */
    private static Dex mergeDexes(List<Dex> inputs) throws IOException {
        if (inputs.size() == 1) {
            return inputs.get(0);
        }
        return new DexMerger(inputs.toArray(new Dex[0]), CollisionPolicy.FAIL, new DxContext())
                .merge();
    }

    private static boolean writeMergedDex(File root, int next, Dex merged) {
        File target = new File(root, "classes" + next + ".dex");
        File temp = new File(root, "classes" + next + ".dex.merge-tmp");
        try {
            if (merged == null) {
                throw new IOException("DexMerger returned null");
            }
            if (temp.exists()) {
                temp.delete();
            }
            try (FileOutputStream output = new FileOutputStream(temp)) {
                output.write(merged.getBytes());
            }
            if (target.exists()) {
                target.delete();
            }
            if (!temp.renameTo(target)) {
                copyFile(temp, target);
                temp.delete();
            }
            return true;
        } catch (Throwable error) {
            Log.w(TAG, "unable to write merged dex: " + error, error);
            if (temp.exists()) {
                temp.delete();
            }
            if (target.exists()) {
                target.delete();
            }
            return false;
        }
    }

    private static String describeError(Throwable error) {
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

    private static int nextDexIndex(File root) {
        int max = 1;
        File[] files = root.listFiles();
        if (files != null) {
            for (File file : files) {
                if (!file.isFile()) {
                    continue;
                }
                Matcher matcher = ROOT_DEX.matcher(file.getName());
                if (!matcher.matches()) {
                    continue;
                }
                String digits = matcher.group(1);
                if (digits == null || digits.isEmpty()) {
                    max = Math.max(max, 1);
                    continue;
                }
                try {
                    max = Math.max(max, Integer.parseInt(digits));
                } catch (NumberFormatException ignored) {
                    // ignore
                }
            }
        }
        return max + 1;
    }

    private static boolean moveFile(File src, File dst) {
        if (src.renameTo(dst)) {
            return true;
        }
        try {
            copyFile(src, dst);
            //noinspection ResultOfMethodCallIgnored
            src.delete();
            return true;
        } catch (IOException e) {
            Log.w(TAG, "copy failed: " + src.getAbsolutePath(), e);
            //noinspection ResultOfMethodCallIgnored
            dst.delete();
            return false;
        }
    }

    private static void copyFile(File src, File dst) throws IOException {
        FileInputStream in = new FileInputStream(src);
        FileOutputStream out = new FileOutputStream(dst);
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
}
