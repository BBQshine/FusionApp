package net.fusionapp.templatebaselineprofile;

import androidx.benchmark.macro.junit4.BaselineProfileRule;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * Captures FusionCore's own launcher startup on a connected API 33+ device.
 *
 * <p>Run: gradlew :template:generateReleaseBaselineProfile</p>
 */
@RunWith(AndroidJUnit4.class)
public class TemplateBaselineProfileGenerator {
    @Rule
    public final BaselineProfileRule rule = new BaselineProfileRule();

    @Test
    public void startupProfile() {
        rule.collect(
                "net.fusionapp.core",
                10,
                3,
                "startup",
                true,
                false,
                line -> true,
                scope -> {
                    scope.pressHome();
                    scope.startActivityAndWait();
                    return kotlin.Unit.INSTANCE;
                });
    }
}
