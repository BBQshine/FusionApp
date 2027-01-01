package net.fusionapp.templatebaselineprofile;

import static org.junit.Assert.assertNotNull;

import androidx.benchmark.macro.junit4.BaselineProfileRule;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.uiautomator.By;
import androidx.test.uiautomator.UiDevice;
import androidx.test.uiautomator.UiObject2;
import androidx.test.uiautomator.Until;

import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * Captures FusionCore's own launcher startup on a connected API 33+ device.
 *
 * <p>The template's {@code nonMinifiedRelease} variant carries a small sample
 * project (see {@code template/src/templateProfile/assets}) so the capture
 * covers the real Lua startup path instead of stopping at WelcomeActivity.</p>
 *
 * <p>Run: gradlew :template:generateBaselineProfile</p>
 */
@RunWith(AndroidJUnit4.class)
public class TemplateBaselineProfileGenerator {
    private static final String PACKAGE_NAME = "net.fusionapp.core";
    private static final String READY_TEXT = "ProfileReady";
    private static final String TOGGLE_TEXT = "切换";
    private static final String CLICKED_TEXT = "状态：已点击";

    @Rule
    public final BaselineProfileRule rule = new BaselineProfileRule();

    @Test
    public void startupProfile() {
        rule.collect(
                PACKAGE_NAME,
                15,
                3,
                "startup",
                true,
                false,
                line -> true,
                scope -> {
                    scope.pressHome();
                    scope.startActivityAndWait();
                    // Wait for the sample page to actually render: by then
                    // WelcomeActivity has unpacked assets, FusionActivity has read
                    // app.json / theme / view config, StorageLoader loaded main.lua
                    // and loadlayout built the view tree.
                    UiDevice device = UiDevice.getInstance(
                            InstrumentationRegistry.getInstrumentation());
                    UiObject2 ready = device.wait(
                            Until.findObject(By.text(READY_TEXT)), 10_000);
                    assertNotNull("sample page did not render: " + READY_TEXT, ready);
                    device.waitForIdle();
                    return kotlin.Unit.INSTANCE;
                });
    }

    @Test
    public void pageInteractionProfile() {
        rule.collect(
                PACKAGE_NAME,
                15,
                3,
                "page",
                false,
                false,
                line -> true,
                scope -> {
                    scope.pressHome();
                    scope.startActivityAndWait();
                    UiDevice device = UiDevice.getInstance(
                            InstrumentationRegistry.getInstrumentation());
                    UiObject2 ready = device.wait(
                            Until.findObject(By.text(READY_TEXT)), 10_000);
                    assertNotNull("sample page did not render: " + READY_TEXT, ready);
                    UiObject2 toggle = device.wait(
                            Until.findObject(By.text(TOGGLE_TEXT)), 10_000);
                    assertNotNull("sample toggle button not found", toggle);
                    toggle.click();
                    UiObject2 clicked = device.wait(
                            Until.findObject(By.text(CLICKED_TEXT)), 5_000);
                    assertNotNull("click callback did not run", clicked);
                    device.waitForIdle();
                    return kotlin.Unit.INSTANCE;
                });
    }
}
