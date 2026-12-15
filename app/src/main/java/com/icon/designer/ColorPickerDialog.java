package com.icon.designer;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * 颜色选择弹窗：ColorPickerView + 预览 + HEX 输入 + 预设色板 + 取消/确定。
 * 纯代码构建，无 res 资源；配色与主界面统一（#009688）。
 */
public class ColorPickerDialog {

    public interface OnColorPicked { void onPicked(int color); }

    // 配色随系统深浅色变化（见 Theme）
    private final Theme theme;
    private int primary, text, textSecondary, border, surface, field, hint, swatchStroke;

    private final Dialog dialog;
    private final ColorPickerView picker;
    private final EditText hex;
    private final TextView preview;
    private final Context ctx;
    private OnColorPicked callback;
    private boolean updating = false;

    private static final int[] PRESETS = {
        0xFFFFFFFF, 0xFF000000, 0xFFF44336, 0xFFE91E63, 0xFF9C27B0, 0xFF673AB7,
        0xFF3F51B5, 0xFF2196F3, 0xFF03A9F4, 0xFF00BCD4, 0xFF009688, 0xFF4CAF50,
        0xFF8BC34A, 0xFFCDDC39, 0xFFFFEB3B, 0xFFFFC107, 0xFFFF9800, 0xFFFF5722,
        0xFF795548, 0xFF607D8B
    };

    public ColorPickerDialog(Context context, final int initialColor) {
        ctx = context;
        theme = Theme.of(context);
        primary = theme.primary;
        text = theme.text;
        textSecondary = theme.textSecondary;
        border = theme.divider;
        surface = theme.surface;
        field = theme.field;
        hint = theme.hint;
        swatchStroke = theme.night ? 0x40FFFFFF : 0x33000000;
        dialog = new Dialog(context);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(surface);
        root.setPadding(dp(18), dp(16), dp(18), dp(14));

        // 标题
        TextView title = new TextView(context);
        title.setText("选择颜色");
        title.setTextSize(17);
        title.setTextColor(text);
        title.setPadding(0, 0, 0, dp(10));
        root.addView(title);

        // 选择器
        picker = new ColorPickerView(context);
        picker.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(248)));
        root.addView(picker);

        // 预览 + HEX 输入
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(12), 0, dp(8));

        preview = new TextView(context);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(dp(44), dp(44));
        plp.setMargins(0, 0, dp(10), 0);
        preview.setLayoutParams(plp);
        row.addView(preview);

        hex = new EditText(context);
        hex.setLayoutParams(new LinearLayout.LayoutParams(0, dp(44), 1f));
        hex.setSingleLine(true);
        hex.setTextSize(14);
        hex.setTextColor(text);
        hex.setBackgroundDrawable(bordered(field, dp(6), border));
        hex.setPadding(dp(12), dp(8), dp(12), dp(8));
        hex.setHint("输入 HEX，如 #FF5722");
        hex.setHintTextColor(hint);
        row.addView(hex);
        root.addView(row);

        // 预设色板：每行 10 个，自动等分，共 2 行（20 色）
        root.addView(buildSwatches());

        // 底部按钮：取消 / 确定
        root.addView(buildButtons());

        dialog.setContentView(root);
        Window w = dialog.getWindow();
        if (w != null) {
            int screenW = ctx.getResources().getDisplayMetrics().widthPixels;
            int width = Math.min(dp(360), screenW - dp(40));
            w.setLayout(width, LinearLayout.LayoutParams.WRAP_CONTENT);
            w.setGravity(Gravity.CENTER);
            w.setBackgroundDrawable(roundRect(surface, dp(14), Color.TRANSPARENT));
        }

        // 选色器变化 → 同步 HEX 与预览；若用户正在输入 HEX 则不覆盖其光标
        picker.setOnColorChangeListener(new ColorPickerView.OnColorChangeListener() {
            @Override public void onColorChanged(int color) {
                updating = true;
                preview.setBackgroundDrawable(swatchDrawable(color));
                if (!hex.hasFocus()) {
                    hex.setText(hexOf(color));
                    hex.setSelection(hex.getText().length());
                }
                updating = false;
            }
        });

        // HEX 输入 → 实时应用
        hex.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {
                if (updating) return;
                int col = parse(s.toString());
                if (col != 0) {
                    updating = true;
                    picker.setColor(col);
                    preview.setBackgroundDrawable(swatchDrawable(col));
                    updating = false;
                }
            }
            @Override public void afterTextChanged(Editable e) {}
        });

        setColor(initialColor);
    }

    /** 预设色板：每行 10 个，用 weight 等分，永远不溢出 */
    private View buildSwatches() {
        LinearLayout wrap = new LinearLayout(ctx);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setPadding(0, dp(4), 0, dp(10));

        final int perRow = 10;
        LinearLayout current = null;
        for (int i = 0; i < PRESETS.length; i++) {
            if (i % perRow == 0) {
                current = new LinearLayout(ctx);
                current.setOrientation(LinearLayout.HORIZONTAL);
                LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                rlp.setMargins(0, dp(3), 0, dp(3));
                wrap.addView(current, rlp);
            }
            final int color = PRESETS[i];
            View sw = new View(ctx);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(30), 1f);
            lp.setMargins(dp(2), 0, dp(2), 0);
            sw.setLayoutParams(lp);
            GradientDrawable gd = roundRect(color, dp(5), swatchStroke);
            sw.setBackgroundDrawable(gd);
            sw.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { setColor(color); }
            });
            current.addView(sw);
        }
        return wrap;
    }

    /** 取消 / 确定，等宽并排 */
    private View buildButtons() {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, dp(2), 0, 0);

        TextView cancel = new TextView(ctx);
        cancel.setText("取消");
        cancel.setTextSize(14);
        cancel.setTextColor(textSecondary);
        cancel.setGravity(Gravity.CENTER);
        cancel.setPadding(0, dp(11), 0, dp(11));
        cancel.setBackgroundDrawable(bordered(field, dp(8), border));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        clp.setMargins(0, 0, dp(6), 0);
        cancel.setLayoutParams(clp);
        cancel.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { dialog.dismiss(); }
        });
        row.addView(cancel);

        TextView ok = new TextView(ctx);
        ok.setText("确定");
        ok.setTextSize(14);
        ok.setTextColor(Color.WHITE);
        ok.setGravity(Gravity.CENTER);
        ok.setPadding(0, dp(11), 0, dp(11));
        ok.setBackgroundDrawable(roundRect(primary, dp(8), 0));
        LinearLayout.LayoutParams olp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        olp.setMargins(dp(6), 0, 0, 0);
        ok.setLayoutParams(olp);
        ok.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (callback != null) callback.onPicked(getColor());
                dialog.dismiss();
            }
        });
        row.addView(ok);
        return row;
    }

    /** 应用一个颜色到选择器/预览/输入框（不回调） */
    private void setColor(int color) {
        updating = true;
        picker.setColor(color);
        hex.setText(hexOf(color));
        hex.setSelection(hex.getText().length());
        preview.setBackgroundDrawable(swatchDrawable(color));
        updating = false;
    }

    private int getColor() {
        int parsed = parse(hex.getText().toString());
        return parsed != 0 ? parsed : picker.getColor();
    }

    public void setOnColorPicked(OnColorPicked cb) { callback = cb; }
    public void show() { dialog.show(); }

    // ================= 工具 =================

    /** 预览/色块：纯色 + 细边框（白色块也能看清边界） */
    private GradientDrawable swatchDrawable(int color) {
        GradientDrawable d = roundRect(color, dp(8), swatchStroke);
        return d;
    }

    private GradientDrawable bordered(int fill, int radius, int stroke) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setColor(fill);
        d.setCornerRadius(radius);
        d.setStroke(dp(1), stroke);
        return d;
    }

    private GradientDrawable roundRect(int fill, int radius, int stroke) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setColor(fill);
        d.setCornerRadius(radius);
        if (stroke != 0) d.setStroke(dp(1), stroke);
        return d;
    }

    /** 解析 HEX：#RRGGBB / #AARRGGBB / RRGGBB 均可；失败返回 0 */
    private static int parse(String s) {
        if (s == null) return 0;
        String t = s.trim();
        if (t.isEmpty()) return 0;
        if (!t.startsWith("#")) t = "#" + t;
        try {
            int c = Color.parseColor(t);
            // 6 位输入默认不透明
            if (t.length() == 7) c |= 0xFF000000;
            return c;
        } catch (IllegalArgumentException e) {
            return 0;
        }
    }

    private static String hexOf(int color) {
        int a = Color.alpha(color);
        int rgb = color & 0xFFFFFF;
        return a == 255 ? String.format("#%06X", rgb) : String.format("#%08X", color);
    }

    private int dp(float v) {
        return (int) (v * ctx.getResources().getDisplayMetrics().density + 0.5f);
    }
}
