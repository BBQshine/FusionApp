package net.fusionapp.project;

import android.util.Log;

import java.io.File;

/**
 * Module documentation/metadata is for the IDE only. It must not be copied
 * into the packaged app's lua/ modules (the module directory is first copied
 * as a whole by ProjectBuilder, then these two root files are removed).
 */
public final class ProjectModuleMetadata {

    private static final String TAG = "FusionBuild";

    private ProjectModuleMetadata() {
    }

    public static void removePackagingFiles(File moduleDir) {
        if (moduleDir == null || !ProjectBuildConfig.isActive(ProjectBuildConfig.KEY_RESOURCE_CLEANUP)) {
            return;
        }
        delete(new File(moduleDir, "config.json"));
        delete(new File(moduleDir, "README.md"));
        ProjectBuildEvents.log("资源清理：已移除模块 " + moduleDir.getName() + " 的配置与说明");
    }

    private static void delete(File file) {
        if (file.exists() && !file.delete() && file.exists()) {
            Log.w(TAG, "could not remove module metadata from packaged app: " + file);
        }
    }
}
