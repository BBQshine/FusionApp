package net.fusionapp.core.ui;

import android.R;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import androidx.annotation.Keep;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.SwitchCompat;
import androidx.core.graphics.drawable.DrawableCompat;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

@Keep
/* loaded from: classes2.dex */
public class ViewShader {
    private int mColorAccent;
    private int mColorPrimary;

    public ViewShader(int i2, int i3) {
        this.mColorPrimary = i2;
        this.mColorAccent = i3;
    }

    public ColorStateList getDefaultColorStateList(int i2) {
        return new ColorStateList(new int[][]{new int[]{R.attr.state_enabled}, new int[]{-16842910}, new int[]{-16842912}, new int[]{R.attr.state_pressed}}, new int[]{i2, i2, i2, i2});
    }

    public void tint(View view) {
        if (view instanceof ViewGroup) {
            return;
        }
        if (view instanceof SwitchCompat) {
            tintSwitch((SwitchCompat) view);
        } else if (view instanceof FloatingActionButton) {
            tintFloatingActionButton((FloatingActionButton) view);
        } else if (view instanceof MaterialButton) {
            tintMaterialButton((MaterialButton) view);
        }
    }

    public void tintByGroup(ViewGroup viewGroup) {
        if (viewGroup == null) {
            return;
        }
        for (int i2 = 0; i2 < viewGroup.getChildCount(); i2++) {
            View childAt = viewGroup.getChildAt(i2);
            if (childAt != null) {
                if (childAt instanceof ViewGroup) {
                    tintByGroup((ViewGroup) childAt);
                } else {
                    tint(childAt);
                }
            }
        }
    }

    public void tintDialogButton(AlertDialog alertDialog) {
        Button button = alertDialog.getButton(-3);
        Button button2 = alertDialog.getButton(-2);
        Button button3 = alertDialog.getButton(-1);
        if (button != null) {
            tintMaterialButton(button);
        }
        if (button2 != null) {
            tintMaterialButton(button2);
        }
        if (button3 != null) {
            tintMaterialButton(button3);
        }
    }

    public void tintFloatingActionButton(FloatingActionButton floatingActionButton) {
        floatingActionButton.setSupportBackgroundTintList(getDefaultColorStateList(this.mColorAccent));
        floatingActionButton.setBackgroundTintMode(PorterDuff.Mode.SRC_ATOP);
        // The preview tints the FAB with the project's accent instead of the
        // IDE primaryContainer, so choose a light/dark glyph that contrasts
        // with that accent (the default dark-theme primary is a light tone).
        double luminance = (0.299 * Color.red(this.mColorAccent)
                + 0.587 * Color.green(this.mColorAccent)
                + 0.114 * Color.blue(this.mColorAccent)) / 255.0;
        floatingActionButton.setImageTintList(ColorStateList.valueOf(
                luminance > 0.6 ? Color.BLACK : Color.WHITE));
    }

    public void tintMaterialButton(Button button) {
        button.getBackground().setTint(this.mColorAccent);
    }

    public void tintSwitch(SwitchCompat switchCompat) {
        int i2 = this.mColorAccent;
        int argb = Color.argb(77, Color.red(i2), Color.green(i2), Color.blue(i2));
        DrawableCompat.setTintList(switchCompat.getThumbDrawable(), new ColorStateList(new int[][]{new int[]{R.attr.state_checked}, new int[0]}, new int[]{i2, -1}));
        DrawableCompat.setTintList(switchCompat.getTrackDrawable(), new ColorStateList(new int[][]{new int[]{R.attr.state_checked}, new int[0]}, new int[]{argb, Color.parseColor("#4D000000")}));
    }
}
