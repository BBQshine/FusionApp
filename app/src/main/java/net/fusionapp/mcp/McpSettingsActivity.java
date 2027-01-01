package net.fusionapp.mcp;

import android.Manifest;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.View;
import android.view.Window;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.app.NotificationManagerCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.textfield.TextInputEditText;

import net.fusionapp.R;

/**
 * “我的 → MCP 服务”页面：开关、端口、局域网访问、令牌和工具列表。
 */
public final class McpSettingsActivity extends AppCompatActivity {

    private static final int REQUEST_NOTIFICATIONS = 3001;

    private MaterialSwitch mEnable;
    private MaterialSwitch mAutoStart;
    private MaterialSwitch mAllowLan;
    private MaterialSwitch mRequireAuth;
    private View mStatusDot;
    private TextView mStatus;
    private TextView mStatusHint;
    private TextView mNotificationWarning;
    private TextInputEditText mPort;
    private TextView mEndpoint;
    private TextView mToken;
    private MaterialButton mApply;
    private MaterialButton mCopyLocal;
    private MaterialButton mCopyLan;
    private MaterialButton mCopyToken;
    private MaterialButton mResetToken;
    private TextView mToolsTitle;

    private boolean mUpdatingUi;
    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private final Runnable mStatusTicker = new Runnable() {
        @Override
        public void run() {
            refreshStatus();
            mHandler.postDelayed(this, 500);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        net.fusionapp.c.d.b().d(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_mcp_settings);
        setupStatusBar();

        Toolbar toolbar = findViewById(R.id.mcp_toolbar);
        toolbar.setTitle(R.string.mcp_service);
        toolbar.setSubtitle(R.string.mcp_subtitle);
        toolbar.setTitleTextColor(getColor(R.color.textColorPrimary));
        toolbar.setSubtitleTextColor(getColor(R.color.textColorSecondary));
        toolbar.setNavigationOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                finish();
            }
        });

        mEnable = findViewById(R.id.mcp_enable);
        mAutoStart = findViewById(R.id.mcp_auto_start);
        mAllowLan = findViewById(R.id.mcp_allow_lan);
        mRequireAuth = findViewById(R.id.mcp_require_auth);
        mStatusDot = findViewById(R.id.mcp_status_dot);
        mStatus = findViewById(R.id.mcp_status);
        mStatusHint = findViewById(R.id.mcp_status_hint);
        mNotificationWarning = findViewById(R.id.mcp_notification_warning);
        mPort = findViewById(R.id.mcp_port);
        mEndpoint = findViewById(R.id.mcp_endpoint);
        mToken = findViewById(R.id.mcp_token);
        mApply = findViewById(R.id.mcp_apply);
        mCopyLocal = findViewById(R.id.mcp_copy_local);
        mCopyLan = findViewById(R.id.mcp_copy_lan);
        mCopyToken = findViewById(R.id.mcp_copy_token);
        mResetToken = findViewById(R.id.mcp_regenerate_token);
        mToolsTitle = findViewById(R.id.mcp_tools_title);
        TextView tools = findViewById(R.id.mcp_tools);

        tools.setText(McpTools.uiSummary());
        mToolsTitle.setText(getString(R.string.mcp_tools_title, McpTools.count()));
        mPort.setText(String.valueOf(McpPrefs.getPort(this)));
        mAllowLan.setChecked(McpPrefs.isAllowLan(this));
        mRequireAuth.setChecked(McpPrefs.isAuthRequired(this));
        mAutoStart.setChecked(McpPrefs.isAutoStartEnabled(this));
        updateEndpointViews();
        setupListeners();
        refreshStatus();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (McpPrefs.isEnabled(this) && !McpServerService.isRunning()
                && !McpServerService.isStarting()) {
            ensureNotificationPermission();
            McpServerService.start(this);
        }
        refreshStatus();
        mHandler.removeCallbacks(mStatusTicker);
        mHandler.postDelayed(mStatusTicker, 500);
    }

    @Override
    protected void onPause() {
        mHandler.removeCallbacks(mStatusTicker);
        super.onPause();
    }

    private void setupListeners() {
        mEnable.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (mUpdatingUi) {
                return;
            }
            if (isChecked) {
                if (!saveSettingsFromFields(true)) {
                    setEnableChecked(false);
                    return;
                }
                ensureNotificationPermission();
                McpPrefs.setEnabled(this, true);
                McpServerService.start(this);
            } else {
                McpPrefs.setEnabled(this, false);
                McpServerService.stop(this);
            }
            refreshStatus();
        });

        mAutoStart.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (mUpdatingUi) {
                return;
            }
            McpPrefs.setAutoStartEnabled(this, isChecked);
            if (isChecked && !McpServerService.isRunning()
                    && !McpServerService.isStarting()) {
                ensureNotificationPermission();
                McpAutoStart.startNow(this);
            }
            refreshStatus();
        });

        mApply.setOnClickListener(view -> {
            int oldPort = McpPrefs.getPort(this);
            boolean oldLan = McpPrefs.isAllowLan(this);
            boolean oldAuth = McpPrefs.isAuthRequired(this);
            if (!saveSettingsFromFields(true)) {
                return;
            }
            boolean changed = oldPort != McpPrefs.getPort(this)
                    || oldLan != McpPrefs.isAllowLan(this)
                    || oldAuth != McpPrefs.isAuthRequired(this);
            boolean enabled = McpPrefs.isEnabled(this);
            if (enabled && (changed || !McpServerService.isRunning()
                    && !McpServerService.isStarting())) {
                McpServerService.start(this);
                Toast.makeText(this, R.string.mcp_settings_saved_restart, Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, R.string.mcp_settings_saved, Toast.LENGTH_SHORT).show();
            }
            refreshStatus();
        });

        mCopyLocal.setOnClickListener(view -> {
            copyText(getString(R.string.mcp_local_label), McpPrefs.localBaseUrl(this));
        });
        mCopyLan.setOnClickListener(view -> {
            String lan = McpPrefs.lanBaseUrl(this);
            if (lan == null) {
                Toast.makeText(this, R.string.mcp_lan_off, Toast.LENGTH_SHORT).show();
            } else {
                copyText(getString(R.string.mcp_copy_lan), lan);
            }
        });
        mCopyToken.setOnClickListener(view -> {
            copyText(getString(R.string.mcp_token_label), mToken.getText().toString());
        });
        mResetToken.setOnClickListener(view -> confirmResetToken());
        mNotificationWarning.setOnClickListener(view -> openNotificationSettings());
    }

    private void confirmResetToken() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.mcp_regenerate_token)
                .setMessage(R.string.mcp_regenerate_token_confirm)
                .setNegativeButton(net.fusionapp.R.string.cancel, null)
                .setPositiveButton(android.R.string.ok, (dialog, which) -> {
                    McpPrefs.regenerateToken(this);
                    if (McpPrefs.isEnabled(this)) {
                        McpServerService.start(this);
                    }
                    updateEndpointViews();
                    refreshStatus();
                    Toast.makeText(this, R.string.mcp_token_reset, Toast.LENGTH_SHORT).show();
                })
                .show();
    }

    private boolean saveSettingsFromFields(boolean showError) {
        String portText = mPort.getText() == null ? "" : mPort.getText().toString().trim();
        int port;
        try {
            port = Integer.parseInt(portText);
        } catch (NumberFormatException error) {
            if (showError) {
                mPort.setError(getString(R.string.mcp_port_invalid));
                Toast.makeText(this, R.string.mcp_port_invalid, Toast.LENGTH_SHORT).show();
            }
            return false;
        }
        if (!McpPrefs.isValidPort(port)) {
            if (showError) {
                mPort.setError(getString(R.string.mcp_port_invalid));
                Toast.makeText(this, R.string.mcp_port_invalid, Toast.LENGTH_SHORT).show();
            }
            return false;
        }
        mPort.setError(null);
        McpPrefs.setPort(this, port);
        McpPrefs.setAllowLan(this, mAllowLan.isChecked());
        McpPrefs.setAuthRequired(this, mRequireAuth.isChecked());
        updateEndpointViews();
        return true;
    }

    private void ensureNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && getApplicationInfo().targetSdkVersion >= Build.VERSION_CODES.TIRAMISU
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},
                    REQUEST_NOTIFICATIONS);
        }
    }

    private void refreshStatus() {
        boolean enabled = McpPrefs.isEnabled(this);
        boolean running = McpServerService.isRunning();
        boolean starting = McpServerService.isStarting();
        String lastError = McpServerService.getLastError();

        setEnableChecked(enabled);
        int color;
        String text;
        if (running) {
            color = Color.parseColor("#4CAF50");
            text = getString(R.string.mcp_status_on);
        } else if (enabled || starting) {
            color = Color.parseColor("#F5A623");
            text = getString(R.string.mcp_status_starting);
        } else if (lastError != null && !lastError.isEmpty()) {
            color = Color.parseColor("#E5484D");
            text = getString(R.string.mcp_status_start_failed, lastError);
        } else {
            color = Color.parseColor("#9E9E9E");
            text = getString(R.string.mcp_status_off);
        }
        mStatus.setText(text);
        mStatusDot.setBackgroundTintList(ColorStateList.valueOf(color));
        boolean allowLan = McpPrefs.isAllowLan(this);
        boolean authRequired = McpPrefs.isAuthRequired(this);
        if (allowLan) {
            mStatusHint.setText(authRequired
                    ? R.string.mcp_status_hint_lan : R.string.mcp_status_hint_lan_no_auth);
        } else {
            mStatusHint.setText(authRequired
                    ? R.string.mcp_status_hint_auth : R.string.mcp_status_hint);
        }
        boolean shouldWarn = !areNotificationsAllowed() && (enabled || running || starting);
        mNotificationWarning.setVisibility(shouldWarn ? View.VISIBLE : View.GONE);
    }

    private void setEnableChecked(boolean checked) {
        if (mEnable.isChecked() == checked) {
            return;
        }
        mUpdatingUi = true;
        mEnable.setChecked(checked);
        mUpdatingUi = false;
    }

    private void updateEndpointViews() {
        mToken.setText(McpPrefs.getToken(this));
        StringBuilder endpoint = new StringBuilder();
        endpoint.append(getString(R.string.mcp_local_label))
                .append(McpPrefs.localBaseUrl(this));
        String lan = null;
        if (McpPrefs.isAllowLan(this)) {
            lan = McpPrefs.lanBaseUrl(this);
            endpoint.append('\n').append(getString(R.string.mcp_lan_label))
                    .append(lan == null
                            ? getString(R.string.mcp_lan_unavailable) : lan);
        } else {
            endpoint.append('\n').append(getString(R.string.mcp_lan_label))
                    .append(getString(R.string.mcp_lan_off));
        }
        mEndpoint.setText(endpoint.toString());
        mCopyLan.setEnabled(lan != null);
    }

    private void copyText(CharSequence label, String text) {
        ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard == null) {
            Toast.makeText(this, R.string.mcp_copy_failed, Toast.LENGTH_SHORT).show();
            return;
        }
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text));
        Toast.makeText(this, R.string.mcp_copied, Toast.LENGTH_SHORT).show();
    }

    private void openNotificationSettings() {
        Intent intent;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            intent = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS);
            intent.putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
        } else {
            intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
            intent.setData(Uri.parse("package:" + getPackageName()));
        }
        try {
            startActivity(intent);
        } catch (Exception error) {
            Toast.makeText(this, R.string.mcp_open_settings_failed, Toast.LENGTH_SHORT).show();
        }
    }

    private boolean areNotificationsAllowed() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                    == PackageManager.PERMISSION_GRANTED;
        }
        return NotificationManagerCompat.from(this).areNotificationsEnabled();
    }

    private void setupStatusBar() {
        boolean dark = net.fusionapp.g.j.a.c(this);
        Window window = getWindow();
        int background = getColor(R.color.windowBackground);
        window.setStatusBarColor(background);
        window.setNavigationBarColor(background);
        View decor = window.getDecorView();
        int flags = decor.getSystemUiVisibility();
        if (dark) {
            flags &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
        } else {
            flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
        }
        decor.setSystemUiVisibility(flags);
    }
}
