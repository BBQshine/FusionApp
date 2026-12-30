package net.fusionapp.editor.ui.activity;

import android.content.Context;
import android.content.DialogInterface;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.annotation.Keep;
import androidx.preference.Preference;
import androidx.preference.PreferenceManager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import net.fusionapp.R;
import net.fusionapp.ui.view.luaeditor.EditorTypographyStore;

/**
 * Settings row for editor typography: either a font-size slider or a line-height
 * multiplier slider, selected by its preference key. Values are persisted in
 * the app default SharedPreferences and reloaded by LuaEditor on resume.
 */
@Keep
public final class EditorTypographyPreference extends Preference {

    public EditorTypographyPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public EditorTypographyPreference(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        setPersistent(false);
        setOnPreferenceClickListener(new OnPreferenceClickListener() {
            @Override
            public boolean onPreferenceClick(Preference preference) {
                showDialog();
                return true;
            }
        });
    }

    @Override
    protected void onAttachedToHierarchy(PreferenceManager preferenceManager) {
        super.onAttachedToHierarchy(preferenceManager);
        refreshSummary();
    }

    private void refreshSummary() {
        setSummary(isFontSize()
                ? String.valueOf(EditorTypographyStore.getFontSize(getContext()))
                : EditorTypographyStore.formatLineSpacing(
                        EditorTypographyStore.getLineSpacing(getContext())));
    }

    private boolean isFontSize() {
        return EditorTypographyStore.PREF_FONT_SIZE.equals(getKey());
    }

    private void showDialog() {
        final Context context = getContext();
        final boolean fontSize = isFontSize();
        final View content = LayoutInflater.from(context)
                .inflate(R.layout.dialog_editor_typography_slider, null, false);
        final TextView value = (TextView)
                content.findViewById(R.id.editor_typography_value);
        final SeekBar seek = (SeekBar)
                content.findViewById(R.id.editor_typography_seekbar);
        final TextView minimum = (TextView)
                content.findViewById(R.id.editor_typography_min);
        final TextView maximum = (TextView)
                content.findViewById(R.id.editor_typography_max);
        final int progress;
        if (fontSize) {
            seek.setMax(EditorTypographyStore.MAX_FONT_SIZE
                    - EditorTypographyStore.MIN_FONT_SIZE);
            progress = EditorTypographyStore.getFontSize(context)
                    - EditorTypographyStore.MIN_FONT_SIZE;
            minimum.setText(EditorTypographyStore.MIN_FONT_SIZE + " sp");
            maximum.setText(EditorTypographyStore.MAX_FONT_SIZE + " sp");
        } else {
            seek.setMax(EditorTypographyStore.lineSpacingSteps());
            progress = EditorTypographyStore.lineSpacingProgress(
                    EditorTypographyStore.getLineSpacing(context));
            minimum.setText(EditorTypographyStore.formatLineSpacing(
                    EditorTypographyStore.MIN_LINE_SPACING));
            maximum.setText(EditorTypographyStore.formatLineSpacing(
                    EditorTypographyStore.MAX_LINE_SPACING));
        }
        seek.setProgress(progress);
        updateValue(fontSize, value, progress);
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                updateValue(fontSize, value, progress);
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });
        new MaterialAlertDialogBuilder(context)
                .setTitle(getTitle())
                .setView(content)
                .setNegativeButton(net.fusionapp.R.string.cancel, null)
                .setPositiveButton("保存", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        int current = seek.getProgress();
                        if (fontSize) {
                            EditorTypographyStore.setFontSize(context,
                                    EditorTypographyStore.MIN_FONT_SIZE + current);
                        } else {
                            EditorTypographyStore.setLineSpacing(context,
                                    EditorTypographyStore.lineSpacingFromProgress(current));
                        }
                        refreshSummary();
                    }
                })
                .show();
    }

    private static void updateValue(boolean fontSize, TextView view, int progress) {
        if (fontSize) {
            view.setText((EditorTypographyStore.MIN_FONT_SIZE + progress) + " sp");
        } else {
            view.setText(EditorTypographyStore.formatLineSpacing(
                    EditorTypographyStore.lineSpacingFromProgress(progress)));
        }
    }
}
