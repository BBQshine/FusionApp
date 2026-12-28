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
 * modified. If merging fails (for example duplicate classes or a 64K DEX limit),
 * the previous behaviour is kept as a fallback: each lib DEX is moved separately
 * to its own {@code classesN.dex}. The {@code libs} directory is removed only when
 * it becomes empty; otherwise the remaining (non-dex) files stay there untouched.</p>
 */
public final class DexMigration {

    private static final String TAG = "DexMigration";
    private static final String PREF_KEY = "dex_migration";
    private static final Pattern ROOT_DEX = Pattern.compile("^classes(\\d*)\\.dex$");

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
        if (!ProjectBuildConfig.isActive(PREF_KEY)) {
            return;
        }
        try {
            File libs = new File(assetsDir, "libs");
            if (!libs.isDirectory()) {
                ProjectBuildEvents.log("DEX 迁移：未发现可迁移的 DEX 文件");
                return;
            }
            File[] children = libs.listFiles();
            if (children == null) {
                return;
            }
            List<File> dexFiles = new ArrayList<>();
            for (File child : children) {
                if (child.isFile() && child.getName().toLowerCase(Locale.ROOT).endsWith(".dex")) {
                    dexFiles.add(child);
                }
            }
            if (dexFiles.isEmpty()) {
                ProjectBuildEvents.log("DEX 迁移：未发现可迁移的 DEX 文件");
                return;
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
            File root = assetsDir.getParentFile();
            if (root == null) {
                return;
            }
            int next = nextDexIndex(root);
            boolean merged = false;
            if (dexFiles.size() > 1) {
                merged = tryMergeDexFiles(root, dexFiles, next);
            }
            if (merged) {
                Log.i(TAG, "merged " + dexFiles.size() + " project dex -> classes"
                        + next + ".dex");
                ProjectBuildEvents.log("DEX 迁移：合并 " + dexFiles.size()
                        + " 个 DEX → classes" + next + ".dex");
            } else {
                for (File dex : dexFiles) {
                    File target = new File(root, "classes" + next + ".dex");
                    if (!moveFile(dex, target)) {
                        Log.w(TAG, "unable to move " + dex.getAbsolutePath()
                                + " to " + target.getAbsolutePath());
                        continue;
                    }
                    Log.i(TAG, "migrated " + dex.getName() + " -> " + target.getName());
                    ProjectBuildEvents.log("DEX 迁移：" + dex.getName() + " → "
                            + target.getName());
                    next++;
                }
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

    /**
     * Merge all project lib DEX files into one classesN.dex using AOSP dx's
     * DexMerger. The template's classes.dex is deliberately NOT an input and
     * is not touched. Duplicate classes use CollisionPolicy.FAIL so a
     * problematic project falls back to the old separate-migration behaviour
     * instead of silently dropping a class. A DEX limit overflow also throws
     * here and takes the same fallback.
     */
    private static boolean tryMergeDexFiles(File root, List<File> dexFiles, int next) {
        File target = new File(root, "classes" + next + ".dex");
        File temp = new File(root, "classes" + next + ".dex.merge-tmp");
        boolean wroteTarget = false;
        try {
            Dex[] inputs = new Dex[dexFiles.size()];
            for (int i = 0; i < dexFiles.size(); i++) {
                inputs[i] = new Dex(dexFiles.get(i));
            }
            DexMerger merger = new DexMerger(inputs, CollisionPolicy.FAIL, new DxContext());
            Dex merged = merger.merge();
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
            wroteTarget = true;
            for (File dex : dexFiles) {
                if (!dex.delete() && dex.exists()) {
                    Log.w(TAG, "merged dex could not remove source: " + dex.getAbsolutePath());
                }
            }
            return true;
        } catch (Throwable error) {
            Log.w(TAG, "dex merge failed, falling back to separate migration: " + error, error);
            if (temp.exists()) {
                temp.delete();
            }
            if (wroteTarget && target.exists()) {
                target.delete();
            }
            return false;
        }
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
