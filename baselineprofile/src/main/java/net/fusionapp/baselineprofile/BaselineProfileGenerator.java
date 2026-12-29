package net.fusionapp.baselineprofile;

import androidx.benchmark.macro.junit4.BaselineProfileRule;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * Captures the IDE's cold-start journey on a connected API 33+ device.
 *
 * <p>Run: gradlew :app:generateReleaseBaselineProfile</p>
 */
@RunWith(AndroidJUnit4.class)
public class BaselineProfileGenerator {
    @Rule
    public final BaselineProfileRule rule = new BaselineProfileRule();

    @Test
    public void startupProfile() {
        rule.collect(
                "net.fusionapp",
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
