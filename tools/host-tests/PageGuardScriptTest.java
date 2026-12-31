import net.fusionapp.project.PageGuardScript;

/** Host test for the generated fail-closed page guard Lua text. */
public final class PageGuardScriptTest {

    private static int checks;

    public static void main(String[] args) {
        String script = PageGuardScript.build("com.example.app");
        check(script.startsWith(PageGuardScript.MARKER + "\n"), "starts with idempotency marker");
        check(script.contains("local __fa2_guard_ok = false\n"), "defaults to rejected");
        check(script.contains("local __fa2_guard_pc, __fa2_guard_pkg = pcall(function()\n"),
                "reads package name under pcall");
        check(script.contains("if __fa2_guard_pc and __fa2_guard_pkg == \"com.example.app\" then\n"),
                "only explicit successful match passes");
        check(script.contains("if not __fa2_guard_ok then\n"), "blocks by default");
        check(script.contains("pcall(function() if activity then activity.finish() end end)\n"),
                "finish wrapped in pcall");
        check(script.contains("pcall(function() os.exit() end)\n"), "exit wrapped in pcall");
        check(script.contains("error(\"FusionApp page guard: package mismatch\")\n"),
                "error aborts the chunk");
        check(!script.contains("if activity.getPackageName() ~="), "no fail-open package mismatch");
        check(!script.contains("    return\n"), "no return inside an anonymous pcall");

        String escaped = PageGuardScript.build("a\"b\\c\nd");
        check(escaped.contains("== \"a\\\"b\\\\c\\nd\" then\n"), "escapes quotes, slashes, newline");

        System.out.println("RESULT: PASS (" + checks + " checks)");
    }

    private static void check(boolean value, String name) {
        checks++;
        if (!value) {
            throw new AssertionError("failed: " + name);
        }
        System.out.println("ok  " + name);
    }
}
