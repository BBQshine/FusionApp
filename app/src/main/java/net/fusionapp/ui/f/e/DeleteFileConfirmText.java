package net.fusionapp.ui.f.e;

import java.io.File;

/**
 * Message used by the IDE file browser's delete confirmation dialog.
 *
 * The original dialog asked the user to solve a random addition problem when
 * deleting .lua/.aly sources. File deletion now uses an explicit confirmation
 * like every other file: the user sees exactly what will be removed and must
 * still press the destructive action button.
 */
public final class DeleteFileConfirmText {

    private DeleteFileConfirmText() {
    }

    public static String message(File file) {
        if (file == null) {
            return "确定要删除这个项目项吗？\n\n删除后无法恢复。";
        }
        String kind = file.isDirectory() ? "文件夹" : "文件";
        return "确定要删除" + kind + "“" + file.getName() + "”吗？\n\n"
                + file.getAbsolutePath() + "\n\n删除后无法恢复。";
    }
}
