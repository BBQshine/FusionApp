package net.fusionapp.editor.ui.activity;

import android.app.Activity;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.View;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;

import net.fusionapp.R;
import net.fusionapp.ui.view.luaeditor.EditorColorPreview;
import net.fusionapp.ui.view.luaeditor.EditorColorStore;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * Full-screen editor palette editor, opened from the Lua code editor's overflow menu.
 * Light and dark palettes are stored independently; the color editor always works on the
 * tab currently selected in this screen.
 */
public final class EditorColorActivity extends AppCompatActivity {

    private static final int REQUEST_IMPORT = 48101;
    private static final int REQUEST_EXPORT = 48102;
    private static final int MAX_IMPORT_BYTES = 1024 * 1024;

    private boolean mDark;
    private EditorColorPreview mPreview;
    private LinearLayout mSections;
    private TextView mLightText;
    private TextView mDarkText;
    private View mLightLine;
    private View mDarkLine;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        net.fusionapp.c.d.b().d(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_editor_colors);
        setupStatusBar();

        mPreview = findViewById(R.id.editor_colors_preview);
        mSections = findViewById(R.id.editor_colors_sections);
        mLightText = findViewById(R.id.editor_colors_tab_light_text);
        mDarkText = findViewById(R.id.editor_colors_tab_dark_text);
        mLightLine = findViewById(R.id.editor_colors_tab_light_line);
        mDarkLine = findViewById(R.id.editor_colors_tab_dark_line);

        mDark = savedInstanceState != null
                ? savedInstanceState.getBoolean("dark", detectDarkMode())
                : detectDarkMode();

        findViewById(R.id.editor_colors_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        findViewById(R.id.editor_colors_reset).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmReset();
            }
        });
        findViewById(R.id.editor_colors_tab_light).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                setDarkTab(false);
            }
        });
        findViewById(R.id.editor_colors_tab_dark).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                setDarkTab(true);
            }
        });
        findViewById(R.id.editor_colors_import).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                chooseImportFile();
            }
        });
        findViewById(R.id.editor_colors_export).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                chooseExportFile();
            }
        });

        refreshUi();
    }

    private boolean detectDarkMode() {
        try {
            return net.fusionapp.g.j.a.c(this);
        } catch (Throwable ignored) {
            int mode = getResources().getConfiguration().uiMode
                    & android.content.res.Configuration.UI_MODE_NIGHT_MASK;
            return mode == android.content.res.Configuration.UI_MODE_NIGHT_YES;
        }
    }

    private void setDarkTab(boolean dark) {
        if (mDark == dark) {
            return;
        }
        mDark = dark;
        refreshUi();
    }

    private void refreshUi() {
        int accent = getColor(R.color.colorAccent);
        int secondary = getColor(R.color.textColorSecondary);
        mLightText.setTextColor(mDark ? secondary : accent);
        mDarkText.setTextColor(mDark ? accent : secondary);
        mLightLine.setVisibility(mDark ? View.INVISIBLE : View.VISIBLE);
        mDarkLine.setVisibility(mDark ? View.VISIBLE : View.INVISIBLE);
        mPreview.setDarkMode(mDark);
        rebuildSections();
    }

    private void rebuildSections() {
        mSections.removeAllViews();
        boolean first = true;
        for (final EditorColorStore.Group group : EditorColorStore.groups()) {
            TextView heading = new TextView(this);
            heading.setText(group.title);
            heading.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
            heading.setTextColor(getColor(R.color.textColorSecondary));
            LinearLayout.LayoutParams headingParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            headingParams.topMargin = dp(first ? 20 : 24);
            headingParams.bottomMargin = dp(2);
            mSections.addView(heading, headingParams);
            first = false;

            if (EditorColorStore.INDENT_GUIDE_GROUP_TITLE.equals(group.title)) {
                View toggleRow = getLayoutInflater().inflate(
                        R.layout.item_editor_color_switch, mSections, false);
                final MaterialSwitch toggle =
                        toggleRow.findViewById(R.id.editor_color_switch);
                toggle.setChecked(EditorColorStore.isIndentGuideColored(this, mDark));
                toggle.setOnCheckedChangeListener((buttonView, isChecked) -> {
                    EditorColorStore.setIndentGuideColored(
                            EditorColorActivity.this, mDark, isChecked);
                    refreshUi();
                });
                toggleRow.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        toggle.toggle();
                    }
                });
                mSections.addView(toggleRow);
                if (!toggle.isChecked()) {
                    // Preserve the original gray indent lines by default and
                    // reveal the eight per-level color rows only after opting in.
                    continue;
                }
            }

            for (final EditorColorStore.Item item : group.items) {
                View row = getLayoutInflater().inflate(
                        R.layout.item_editor_color, mSections, false);
                bindRow(row, item);
                row.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        showColorPicker(item);
                    }
                });
                mSections.addView(row);
            }
        }
    }

    private void bindRow(View row, EditorColorStore.Item item) {
        int color = EditorColorStore.getColor(this, mDark, item.slot);
        View swatch = row.findViewById(R.id.editor_color_swatch);
        GradientDrawable background = new GradientDrawable();
        background.setShape(GradientDrawable.RECTANGLE);
        background.setCornerRadius(dp(8));
        background.setColor(color);
        background.setStroke(Math.max(1, dp(1)), getColor(R.color.divider_color));
        swatch.setBackground(background);

        ((TextView) row.findViewById(R.id.editor_color_name)).setText(item.name);
        ((TextView) row.findViewById(R.id.editor_color_summary)).setText(
                String.format(Locale.US, "槽 %d · %s", item.slot,
                        EditorColorStore.toHex(color)));
    }

    private void showColorPicker(final EditorColorStore.Item item) {
        final net.fusionapp.ui.view.c.g.b builder =
                net.fusionapp.ui.view.c.g.b.p(this);
        builder.m(R.string.choose_color);
        builder.g(EditorColorStore.getColor(this, mDark, item.slot));
        builder.n(true);
        builder.i(getColor(R.color.textColorSecondary));
        builder.l(android.R.string.ok, new net.fusionapp.ui.view.c.g.a() {
            @Override
            public void a(net.fusionapp.ui.view.c.g.b b, int color, Integer[] colors) {
                EditorColorStore.setColor(EditorColorActivity.this,
                        mDark, item.slot, color);
                refreshUi();
            }
        });
        builder.k(R.string.custom, null);
        builder.j(net.fusionapp.R.string.cancel, null);
        final AlertDialog dialog = builder.b();
        dialog.setTitle(item.name + " · 槽 " + item.slot);
        dialog.show();
        final EditText colorEdit = builder.c();
        if (colorEdit != null) {
            colorEdit.setVisibility(View.GONE);
            dialog.getButton(DialogInterface.BUTTON_NEUTRAL).setOnClickListener(
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            colorEdit.setVisibility(colorEdit.isShown()
                                    ? View.GONE : View.VISIBLE);
                        }
                    });
        }
    }

    private void confirmReset() {
        final String mode = getString(mDark
                ? R.string.editor_colors_dark : R.string.editor_colors_light);
        new MaterialAlertDialogBuilder(this)
                .setTitle(getString(R.string.editor_colors_reset_title, mode))
                .setMessage(getString(R.string.editor_colors_reset_message, mode))
                .setPositiveButton(R.string.editor_colors_reset,
                        new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int which) {
                                EditorColorStore.resetMode(EditorColorActivity.this, mDark);
                                refreshUi();
                            }
                        })
                .setNegativeButton(net.fusionapp.R.string.cancel, null)
                .show();
    }

    private void chooseImportFile() {
        try {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("*/*");
            startActivityForResult(intent, REQUEST_IMPORT);
        } catch (Throwable error) {
            toast(getString(R.string.editor_colors_import_failed));
        }
    }

    private void chooseExportFile() {
        try {
            Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("application/json");
            intent.putExtra(Intent.EXTRA_TITLE, "editor_colors.json");
            startActivityForResult(intent, REQUEST_EXPORT);
        } catch (Throwable error) {
            toast(getString(R.string.editor_colors_export_failed));
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != Activity.RESULT_OK || data == null || data.getData() == null) {
            return;
        }
        Uri uri = data.getData();
        if (requestCode == REQUEST_IMPORT) {
            try {
                String json = readText(uri);
                if (EditorColorStore.importJson(this, json)) {
                    refreshUi();
                    toast(getString(R.string.editor_colors_import_success));
                } else {
                    toast(getString(R.string.editor_colors_import_failed));
                }
            } catch (Throwable error) {
                toast(getString(R.string.editor_colors_import_failed));
            }
        } else if (requestCode == REQUEST_EXPORT) {
            try {
                OutputStream out = getContentResolver().openOutputStream(uri, "wt");
                if (out == null) {
                    throw new IllegalStateException("output stream is null");
                }
                try {
                    out.write(EditorColorStore.exportJson(this)
                            .getBytes(StandardCharsets.UTF_8));
                    out.flush();
                } finally {
                    out.close();
                }
                toast(getString(R.string.editor_colors_export_success));
            } catch (Throwable error) {
                toast(getString(R.string.editor_colors_export_failed));
            }
        }
    }

    private String readText(Uri uri) throws Exception {
        InputStream in = getContentResolver().openInputStream(uri);
        if (in == null) {
            throw new IllegalStateException("input stream is null");
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        BufferedInputStream buffered = new BufferedInputStream(in);
        byte[] buffer = new byte[8192];
        int total = 0;
        int read;
        try {
            while ((read = buffered.read(buffer)) != -1) {
                total += read;
                if (total > MAX_IMPORT_BYTES) {
                    throw new IllegalStateException("import file too large");
                }
                out.write(buffer, 0, read);
            }
        } finally {
            buffered.close();
        }
        return out.toString(StandardCharsets.UTF_8.name());
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean("dark", mDark);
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
