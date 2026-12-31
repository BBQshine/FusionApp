package net.fusionapp.project;

/** Host test for ProjectBuildConfig option rules; does not touch Android APIs. */
public final class ProjectBuildConfigTest {

    private static int checks;

    public static void main(String[] args) {
        ProjectBuildConfig defaults = new ProjectBuildConfig();
        check(defaults.encryptionLua, "encryptionLua default on");
        check(defaults.pagePackageGuard, "pagePackageGuard default on");
        check(!defaults.configJsonBase64, "configJsonBase64 default off");
        check(defaults.resourceCleanup, "resourceCleanup default on");
        check(!defaults.dexMigration && !defaults.dexRepartition, "dex defaults off");

        defaults.set(ProjectBuildConfig.KEY_DEX_REPARTITION, true);
        check(!defaults.dexRepartition, "repartition cannot turn on without migration");
        defaults.set(ProjectBuildConfig.KEY_DEX_MIGRATION, true);
        defaults.set(ProjectBuildConfig.KEY_DEX_REPARTITION, true);
        check(defaults.dexMigration && defaults.dexRepartition,
                "repartition turns on when migration is on");
        defaults.set(ProjectBuildConfig.KEY_DEX_MIGRATION, false);
        check(!defaults.dexMigration && !defaults.dexRepartition,
                "disabling migration clears repartition");

        defaults.set(ProjectBuildConfig.KEY_DEX_MIGRATION, true);
        defaults.set(ProjectBuildConfig.KEY_DEX_REPARTITION, true);
        defaults.dexMigration = false;
        defaults.normalizeDependencies();
        check(!defaults.dexRepartition, "normalize clears repartition after loading");

        ProjectBuildConfig original = new ProjectBuildConfig();
        original.luaToSo = true;
        original.autoInstall = true;
        original.configJsonBase64 = true;
        ProjectBuildConfig copy = original.copy();
        check(copy.luaToSo && copy.autoInstall && copy.configJsonBase64, "copy keeps values");
        original.luaToSo = false;
        check(copy.luaToSo, "copy is independent");

        ProjectBuildConfig.activate(original);
        original.autoInstall = false;
        check(ProjectBuildConfig.isActive(ProjectBuildConfig.KEY_AUTO_INSTALL),
                "activate snapshots the config");
        ProjectBuildConfig.clearActive();
        check(!ProjectBuildConfig.isActive(ProjectBuildConfig.KEY_AUTO_INSTALL),
                "clearActive deactivates");
        check(!ProjectBuildConfig.isActive("unknown_key"), "unknown key is off");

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
