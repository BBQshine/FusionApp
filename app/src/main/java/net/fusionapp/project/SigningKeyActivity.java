package net.fusionapp.project;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Rect;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.view.View;
import android.view.WindowInsets;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AlertDialog;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import net.fusionapp.R;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;

/**
 * Per-project signing key screen opened from the project's 清单 tab.
 * Default uses the existing IDE built-in certificate; JKS imports a private key into
 * <project>/.signing/. Both modes can choose from the same seven APK signature schemes,
 * including V1 + V2 + V3 for the built-in certificate.
 */
public final class SigningKeyActivity extends net.fusionapp.a {

    public static final String EXTRA_PROJECT_DIR = "project_dir";
    private static final int REQUEST_PICK_JKS = 0x5347;
    private static final int MAX_KEY_FILE_BYTES = 8 * 1024 * 1024;
    private static final int COLOR_OK = 0xFF4CAF50;
    private static final int COLOR_ERROR = 0xFFEF5350;

    private File projectDir;
    private RadioGroup modeGroup;
    private RadioButton modeDefault;
    private RadioButton modeJks;
    private LinearLayout jksPanel;
    private TextView keyFileView;
    private TextView schemeTitle;
    private TextView schemeValue;
    private TextView statusView;
    private TextInputEditText storePassword;
    private TextInputEditText alias;
    private TextInputEditText keyPassword;
    private ProjectSigningConfig.Scheme selectedScheme =
            ProjectSigningConfig.Scheme.V1_V2_V3;
    private ProjectSigningConfig.Data savedData = new ProjectSigningConfig.Data();
    private byte[] pendingKeyBytes;
    private String pendingKeyName = "";
    private boolean loading = true;

    public static void openFromProject(Activity activity, g projectInfo) {
        if (activity == null || projectInfo == null) {
            return;
        }
        File dir = projectInfo.j();
        if (dir == null || !dir.isDirectory()) {
            return;
        }
        open(activity, dir);
    }

    public static void open(Activity activity, File projectDir) {
        if (activity == null || projectDir == null) {
            return;
        }
        Intent intent = new Intent(activity, SigningKeyActivity.class);
        intent.putExtra(EXTRA_PROJECT_DIR, projectDir.getAbsolutePath());
        activity.startActivity(intent);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        String path = getIntent() == null ? null : getIntent().getStringExtra(EXTRA_PROJECT_DIR);
        if (path == null || path.isEmpty()) {
            finish();
            return;
        }
        projectDir = new File(path);
        if (!projectDir.isDirectory()) {
            finish();
            return;
        }

        setContentView(R.layout.activity_signing_key);
        installInsetHandling();
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        ActionBar actionBar = getSupportActionBar();
        if (actionBar != null) {
            actionBar.setDisplayHomeAsUpEnabled(true);
            actionBar.setTitle("签名配置");
            actionBar.setSubtitle(projectDir.getName());
        }

        modeGroup = findViewById(R.id.signing_mode_group);
        modeDefault = findViewById(R.id.signing_mode_default);
        modeJks = findViewById(R.id.signing_mode_jks);
        jksPanel = findViewById(R.id.signing_jks_panel);
        keyFileView = findViewById(R.id.signing_pick_jks);
        schemeTitle = findViewById(R.id.signing_scheme_title);
        schemeValue = findViewById(R.id.signing_scheme_value);
        statusView = findViewById(R.id.signing_status);
        storePassword = findViewById(R.id.signing_store_password);
        alias = findViewById(R.id.signing_alias);
        keyPassword = findViewById(R.id.signing_key_password);

        modeGroup.setOnCheckedChangeListener((group, checkedId) -> updateModePanel());
        MaterialButton pick = findViewById(R.id.signing_pick_jks);
        pick.setOnClickListener(v -> pickJksFile());
        findViewById(R.id.signing_scheme_card).setOnClickListener(v -> showSchemePicker());
        findViewById(R.id.signing_save).setOnClickListener(v -> saveSettings());

        try {
            savedData = ProjectSigningConfig.load(projectDir);
        } catch (Throwable t) {
            savedData = new ProjectSigningConfig.Data();
            setStatus("读取签名配置失败：" + message(t), true);
        }
        selectedScheme = savedData.schemeEnum();
        refreshSchemeCard();
        storePassword.setText(savedData.storePassword);
        alias.setText(savedData.keyAlias);
        keyPassword.setText(savedData.keyPassword);
        modeJks.setChecked(savedData.isJks());
        modeDefault.setChecked(!savedData.isJks());
        updateModePanel();
        refreshKeyFileLabel();
        loading = false;
        // Mask passwords on screen but keep their values available to the signer.
        storePassword.setSelection(storePassword.getText().length());
        keyPassword.setSelection(keyPassword.getText().length());
    }

    /**
     * Keeps the bottom "save" bar above the gesture bar on every device and
     * above the soft keyboard while typing, so neither the save button nor the
     * password fields can be covered. The page itself draws edge-to-edge under
     * the transparent navigation bar (IdeEdgeToEdge), so the bottom inset has
     * to be reserved here: the bar's background still extends to the physical
     * bottom edge while its padding grows by the system-bars/IME inset, which
     * also shrinks the weighted ScrollView above it.
     */
    private void installInsetHandling() {
        final View bottomBar = findViewById(R.id.signing_bottom_bar);
        if (bottomBar == null) {
            return;
        }
        final int basePaddingBottom = bottomBar.getPaddingBottom();
        bottomBar.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override
            public WindowInsets onApplyWindowInsets(View view, WindowInsets insets) {
                int bottomInset;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    bottomInset = insets.getInsets(
                            WindowInsets.Type.systemBars() | WindowInsets.Type.ime()).bottom;
                } else {
                    bottomInset = insets.getSystemWindowInsetBottom();
                }
                int targetPadding = basePaddingBottom + Math.max(0, bottomInset);
                if (view.getPaddingBottom() != targetPadding) {
                    view.setPadding(view.getPaddingLeft(), view.getPaddingTop(),
                            view.getPaddingRight(), targetPadding);
                }
                return insets;
            }
        });
        // The bottom bar grew by the IME inset, so the weighted ScrollView above
        // gets shorter on the next layout pass. Wait for that new height before
        // scrolling the focused field into view; scrolling before layout would
        // still use the old (full-screen) height and leave the field hidden
        // behind the keyboard.
        final View scroll = findViewById(R.id.signing_scroll);
        if (scroll != null) {
            scroll.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
                @Override
                public void onLayoutChange(View v, int left, int top, int right, int bottom,
                        int oldLeft, int oldTop, int oldRight, int oldBottom) {
                    if (bottom - top != oldBottom - oldTop) {
                        scrollFocusedFieldIntoView();
                    }
                }
            });
        }
        bottomBar.requestApplyInsets();
    }

    /** Bring the focused input back into view after the keyboard resized the page. */
    private void scrollFocusedFieldIntoView() {
        final View scroll = findViewById(R.id.signing_scroll);
        if (!(scroll instanceof ScrollView)) {
            return;
        }
        final ScrollView scrollView = (ScrollView) scroll;
        final View focused = getCurrentFocus();
        if (focused == null) {
            return;
        }
        Rect rect = new Rect(0, 0, focused.getWidth(), focused.getHeight());
        scrollView.requestChildRectangleOnScreen(focused, rect, true);
    }

    private void updateModePanel() {
        if (jksPanel == null || modeJks == null) {
            return;
        }
        boolean useJks = modeJks.isChecked();
        jksPanel.setVisibility(useJks ? View.VISIBLE : View.GONE);
    }

    private void refreshKeyFileLabel() {
        if (pendingKeyBytes != null) {
            keyFileView.setText("待保存：" + pendingKeyName + "（" + pendingKeyBytes.length
                    + " 字节，点击更换）");
            return;
        }
        File keyFile = ProjectSigningConfig.keyFileFor(projectDir);
        if (keyFile.isFile()) {
            String name = savedData.originalName == null || savedData.originalName.isEmpty()
                    ? ProjectSigningConfig.KEY_FILE : savedData.originalName;
            keyFileView.setText("已保存：" + name + "（点击更换）");
        } else {
            keyFileView.setText("尚未选择密钥库文件（点击选择）");
        }
    }

    private void refreshSchemeCard() {
        if (schemeValue != null) {
            schemeValue.setText(selectedScheme.label + " ▾");
        }
        if (schemeTitle != null) {
            String base = selectedScheme.label;
            int suffix = base.indexOf(" (");
            if (suffix >= 0) {
                base = base.substring(0, suffix);
            }
            schemeTitle.setText(base.replace(" + ", " / ") + " 签名");
        }
    }

    private void showSchemePicker() {
        ProjectSigningConfig.Scheme[] schemes = ProjectSigningConfig.Scheme.values();
        String[] labels = new String[schemes.length];
        for (int i = 0; i < schemes.length; i++) {
            labels[i] = schemes[i].label;
        }
        int checked = 0;
        for (int i = 0; i < schemes.length; i++) {
            if (schemes[i] == selectedScheme) {
                checked = i;
                break;
            }
        }
        new AlertDialog.Builder(this)
                .setTitle("签名方案")
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    selectedScheme = schemes[which];
                    refreshSchemeCard();
                    dialog.dismiss();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void pickJksFile() {
        if (loading) {
            return;
        }
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        try {
            startActivityForResult(intent, REQUEST_PICK_JKS);
        } catch (ActivityNotFoundException e) {
            setStatus("未找到可用的文件选择器", true);
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQUEST_PICK_JKS || resultCode != RESULT_OK || data == null
                || data.getData() == null) {
            return;
        }
        Uri uri = data.getData();
        try {
            byte[] bytes = readKeyFile(uri);
            if (bytes.length == 0) {
                throw new IOException("所选文件为空");
            }
            pendingKeyBytes = bytes;
            pendingKeyName = displayName(uri);
            modeJks.setChecked(true);
            updateModePanel();
            refreshKeyFileLabel();
            setStatus("已选择文件。填写密钥库密码、别名（alias）和密钥密码，选择签名方案后点保存。", false);
        } catch (Throwable t) {
            pendingKeyBytes = null;
            pendingKeyName = "";
            refreshKeyFileLabel();
            setStatus("读取 JKS 文件失败：" + message(t), true);
            Toast.makeText(this, message(t), Toast.LENGTH_LONG).show();
        }
    }

    private byte[] readKeyFile(Uri uri) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int total = 0;
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            if (in == null) {
                throw new IOException("无法打开所选 JKS 文件");
            }
            int read;
            while ((read = in.read(buffer)) != -1) {
                total += read;
                if (total > MAX_KEY_FILE_BYTES) {
                    throw new IOException("JKS 文件过大（最大 8MB）");
                }
                out.write(buffer, 0, read);
            }
        }
        return out.toByteArray();
    }

    private String displayName(Uri uri) {
        String name = null;
        try (Cursor cursor = getContentResolver().query(uri,
                new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (index >= 0) {
                    name = cursor.getString(index);
                }
            }
        } catch (Throwable ignored) {
        }
        if (name == null || name.trim().isEmpty()) {
            name = uri.getLastPathSegment();
        }
        if (name == null) {
            name = ProjectSigningConfig.KEY_FILE;
        }
        return new File(name).getName();
    }

    private void saveSettings() {
        if (modeJks.isChecked()) {
            saveJksSettings();
        } else {
            saveDefaultSettings();
        }
    }

    private void saveDefaultSettings() {
        savedData.mode = ProjectSigningConfig.MODE_DEFAULT;
        savedData.scheme = selectedScheme.id;
        try {
            ProjectSigningConfig.save(projectDir, savedData);
            setStatus("已保存：默认签名（IDE 内置证书），签名方案 " + selectedScheme.label, false);
            Toast.makeText(this, "签名设置已保存：默认签名", Toast.LENGTH_SHORT).show();
        } catch (Throwable t) {
            setStatus("保存失败：" + message(t), true);
            Toast.makeText(this, "保存失败：" + message(t), Toast.LENGTH_LONG).show();
        }
    }

    private void saveJksSettings() {
        String storePass = storePassword.getText() == null ? ""
                : storePassword.getText().toString();
        String aliasText = alias.getText() == null ? "" : alias.getText().toString().trim();
        String keyPass = keyPassword.getText() == null ? "" : keyPassword.getText().toString();
        if (storePass.isEmpty()) {
            showInputError("请输入密钥库密码");
            return;
        }
        if (aliasText.isEmpty()) {
            showInputError("请输入密钥别名（alias）");
            return;
        }
        if (keyPass.isEmpty()) {
            showInputError("请输入密钥密码");
            return;
        }
        byte[] keyBytes = pendingKeyBytes;
        if (keyBytes == null) {
            try {
                keyBytes = ProjectSigningConfig.readKeystore(projectDir);
            } catch (Throwable t) {
                showInputError(message(t));
                return;
            }
        }
        try {
            // Validate passwords, alias and private key before changing project files.
            ProjectSigningKeyLoader.load(keyBytes, storePass, aliasText, keyPass);
            ProjectSigningConfig.Data data = new ProjectSigningConfig.Data();
            data.mode = ProjectSigningConfig.MODE_JKS;
            data.scheme = selectedScheme.id;
            data.storePassword = storePass;
            data.keyAlias = aliasText;
            data.keyPassword = keyPass;
            data.originalName = pendingKeyBytes != null ? pendingKeyName : savedData.originalName;
            if (pendingKeyBytes != null) {
                ProjectSigningConfig.saveKeystore(projectDir, pendingKeyBytes, data.originalName);
                pendingKeyBytes = null;
                pendingKeyName = "";
            }
            ProjectSigningConfig.save(projectDir, data);
            savedData = data;
            refreshKeyFileLabel();
            setStatus("已保存：JKS 签名，别名 " + data.keyAlias + "，签名方案 " + selectedScheme.label, false);
            Toast.makeText(this, "签名设置已保存：JKS 签名", Toast.LENGTH_SHORT).show();
        } catch (Throwable t) {
            String error = message(t);
            setStatus("保存失败：" + error, true);
            Toast.makeText(this, "保存失败：" + error, Toast.LENGTH_LONG).show();
        }
    }

    private void showInputError(String text) {
        setStatus(text, true);
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show();
    }

    private void setStatus(String text, boolean error) {
        if (statusView == null) {
            return;
        }
        if (text == null || text.isEmpty()) {
            statusView.setText("");
            statusView.setVisibility(View.GONE);
            return;
        }
        statusView.setVisibility(View.VISIBLE);
        statusView.setText(text);
        statusView.setTextColor(error ? COLOR_ERROR : COLOR_OK);
    }

    private static String message(Throwable error) {
        String text = error == null ? null : error.getMessage();
        if (text == null || text.trim().isEmpty()) {
            return error == null ? "未知错误" : error.getClass().getSimpleName();
        }
        return text;
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}
