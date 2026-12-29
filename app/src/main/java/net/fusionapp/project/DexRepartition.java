package net.fusionapp.project;

import android.util.Log;

import java.io.File;

/**
 * Packaging step "DEX 重新划分".
 *
 * <p>Runs after {@link DexMigration} (both are invoked from the packaging pipeline
 * before the APK is zipped and signed). Unlike DEX migration, this step takes every
 * root-level {@code classes*.dex} of the APK being built into account, including the
 * template's own {@code classes.dex}, and regroups all classes into the minimum
 * number of DEX files with at most 65536 method/field/type/proto references per DEX.
 * The switch is per-project ({@link ProjectBuildConfig#KEY_DEX_REPARTITION}) and
 * defaults to off; the limit is fixed at {@link DexRepartitioner#DEFAULT_MAX_METHODS}.</p>
 */
public final class DexRepartition {

    private static final String TAG = "DexRepartition";

    private DexRepartition() {
    }

    /** Entry point called at the end of the DEX migration pass. */
    public static void runIfEnabled(File apkRoot) {
        if (apkRoot == null) {
            return;
        }
        // "DEX 重新划分" requires "DEX 迁移": without migration the project libs
        // DEX never reach the APK root, so the repartition pass must not run alone.
        if (!ProjectBuildConfig.isActive(ProjectBuildConfig.KEY_DEX_MIGRATION)) {
            return;
        }
        if (!ProjectBuildConfig.isActive(ProjectBuildConfig.KEY_DEX_REPARTITION)) {
            return;
        }
        try {
            DexRepartitioner.Result result = DexRepartitioner.run(apkRoot,
                    DexRepartitioner.DEFAULT_MAX_METHODS, new DexRepartitioner.Listener() {
                        @Override
                        public void log(String message) {
                            ProjectBuildEvents.log(message);
                        }
                    });
            Log.i(TAG, "dex repartition finished: inputDex=" + result.inputDexCount
                    + ", outputDex=" + result.outputDexCount
                    + ", classes=" + result.classCount
                    + ", duplicates=" + result.duplicateClassCount);
        } catch (Throwable error) {
            Log.w(TAG, "dex repartition failed; original dex kept", error);
            ProjectBuildEvents.log("DEX 重新划分失败，保留原 DEX：" + describe(error));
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
}
