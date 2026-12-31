package net.fusionapp.project;

/**
 * Pure generator for the fail-closed package guard injected at the top of each
 * page's main.lua. No Android dependencies, so it is covered by a host test.
 * The generated Lua must only let the page continue when activity.getPackageName()
 * succeeds AND equals the packaged package name; any exception, missing activity
 * or unexpected value falls into the block branch that finishes the page, tries
 * to exit and raises an error to abort the chunk.
 */
public final class PageGuardScript {

    public static final String MARKER = "-- FusionApp package guard";
    public static final String ERROR_MESSAGE = "FusionApp page guard: package mismatch";

    private PageGuardScript() {
    }

    public static String build(String packageName) {
        String pkg = packageName == null ? "" : packageName;
        return MARKER + "\n"
                + "local __fa2_guard_ok = false\n"
                + "local __fa2_guard_pc, __fa2_guard_pkg = pcall(function()\n"
                + "  return activity.getPackageName()\n"
                + "end)\n"
                + "if __fa2_guard_pc and __fa2_guard_pkg == \""
                + escapeLua(pkg) + "\" then\n"
                + "  __fa2_guard_ok = true\n"
                + "end\n"
                + "if not __fa2_guard_ok then\n"
                + "  pcall(function() if activity then activity.finish() end end)\n"
                + "  pcall(function() os.exit() end)\n"
                + "  error(\"" + ERROR_MESSAGE + "\")\n"
                + "end\n";
    }

    static String escapeLua(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\r", "\\r").replace("\n", "\\n");
    }
}
