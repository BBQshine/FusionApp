package net.fusionapp.core;

/**
 * Host test for the IDE preview guard static scan. The real deletions must
 * still be blocked, but ordinary file.delete() calls must not be blocked just
 * because another line mentions packageName / getPackageName.
 */
public final class IdePreviewGuardTest {

    private static int checks;

    public static void main(String[] args) {
        // Clearly destructive patterns are blocked anywhere in code.
        expectBlocked("os.execute(\"pm clear net.fusionapp\")", "pm clear");
        expectBlocked("activity.getSystemService(\"cmd package clear\");", "cmd package clear");
        expectBlocked("activity.clearApplicationUserData()", "clear API");

        // This is the reported false positive: unrelated packageName in the
        // same file must no longer block a plain temp-file delete.
        String falsePositive =
                "local pkg = activity.getPackageName()\n"
                        + "local file = File(\"/sdcard/Download/tmp.txt\")\n"
                        + "file.delete()\n";
        expectAllowed(falsePositive, "unrelated packageName + safe file.delete");

        // Direct deletion of an app data root / project source is still blocked.
        expectBlocked("local f = File(activity.getFilesDir(), \"a.txt\")\nf.delete()",
                "delete inside getFilesDir");
        expectBlocked("local dir = activity.getFilesDir()\n"
                + "local f = File(dir, \"a.txt\")\n"
                + "f.delete()", "tainted variable delete inside getFilesDir");
        expectBlocked("File(activity.getProjectDir(), \"pages/main/main.lua\").delete()",
                "delete project source file");
        expectBlocked("os.remove(\"/sdcard/Android/data/net.fusionapp/files/projects/2/app.json\")",
                "delete protected path via os.remove");
        expectBlocked("LuaUtil.rmDir(activity.getProjectDir())", "rmDir project root");
        expectBlocked("local d = activity.getProjectDir()\n"
                + "d.deleteRecursively()", "recursive delete project root");
        expectBlocked("os.execute(\"rm -rf \" .. activity.getFilesDir())",
                "recursive rm app data");
        expectBlocked("local cmd = \"rm -rf \" .. activity.getProjectDir()\n"
                + "os.execute(cmd)", "recursive rm project root");

        // A single temp file inside the project root stays allowed; whole
        // directory deletes and project source paths stay blocked.
        String projectTemp =
                "local p = activity.getProjectDir()\n"
                        + "local f = File(p, \"tmp.txt\")\n"
                        + "f.delete()\n";
        expectAllowed(projectTemp, "single temp file delete in project root");

        // Comments are ignored (no false positive from commented examples).
        String comments =
                "-- os.execute(\"pm clear net.fusionapp\")\n"
                        + "--[[ file.delete() LuaUtil.rmDir(activity.getFilesDir()) ]]\n"
                        + "local f = File(activity.getProjectDir(), \"tmp.txt\")\n"
                        + "f.delete()\n";
        expectAllowed(comments, "commented destructive examples");

        // Running Lua code still contains strings with real commands.
        expectBlocked("os.execute(\"rm -rf /sdcard/Android/data/net.fusionapp/files\")",
                "literal rm -rf protected path");

        System.out.println("RESULT: PASS (" + checks + " checks)");
    }

    private static void expectBlocked(String source, String name) {
        String result = IdePreviewGuard.checkSource(source, "pages/main/main.lua");
        check(result != null, "blocked: " + name);
    }

    private static void expectAllowed(String source, String name) {
        String result = IdePreviewGuard.checkSource(source, "pages/main/main.lua");
        check(result == null, "allowed: " + name
                + (result == null ? "" : " -> " + result.replace('\n', ' ')));
    }

    private static void check(boolean value, String name) {
        checks++;
        if (!value) {
            throw new AssertionError("failed: " + name);
        }
        System.out.println("ok  " + name);
    }
}
