package net.fusionapp.project;

import android.app.Dialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.google.android.material.button.MaterialButton;

import net.fusionapp.R;

/**
 * Shared confirmation dialog with a centered title/message and two pill-shaped
 * buttons. Used for project pin/unpin, delete and permanent delete so all four
 * confirmations have the same appearance.
 */
public final class ConfirmDialog {

    private ConfirmDialog() {
    }

    /**
     * @param positiveColorRes color resource for the positive button (blue for
     *                         pin actions, red for destructive actions).
     * @return the shown dialog.
     */
    public static Dialog show(Context context, CharSequence title, CharSequence message,
                              CharSequence positiveText, int positiveColorRes,
                              Runnable onConfirm) {
        if (context == null) {
            return null;
        }
        final Dialog dialog = new Dialog(context);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        View content = LayoutInflater.from(context)
                .inflate(R.layout.dialog_confirm, null, false);
        dialog.setContentView(content);

        TextView titleView = content.findViewById(R.id.confirm_title);
        TextView messageView = content.findViewById(R.id.confirm_message);
        MaterialButton cancelView = content.findViewById(R.id.confirm_cancel);
        MaterialButton positiveView = content.findViewById(R.id.confirm_positive);
        titleView.setText(title);
        messageView.setText(message);
        positiveView.setText(positiveText);
        positiveView.setBackgroundTintList(ColorStateList.valueOf(
                ContextCompat.getColor(context, positiveColorRes)));
        positiveView.setTextColor(ContextCompat.getColor(context,
                positiveColorRes == R.color.confirm_dialog_positive_red
                        ? R.color.md3_on_error : R.color.md3_on_primary));

        cancelView.setOnClickListener(view -> dialog.dismiss());
        positiveView.setOnClickListener(view -> {
            dialog.dismiss();
            if (onConfirm != null) {
                onConfirm.run();
            }
        });
        dialog.setCancelable(true);
        dialog.setCanceledOnTouchOutside(true);

        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.setGravity(Gravity.CENTER);
        }
        dialog.show();
        if (window != null) {
            DisplayMetrics metrics = context.getResources().getDisplayMetrics();
            int horizontalMargin = Math.round(32f * metrics.density);
            int maxWidth = Math.round(380f * metrics.density);
            int width = Math.min(metrics.widthPixels - horizontalMargin * 2, maxWidth);
            if (width > 0) {
                window.setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
            }
        }
        return dialog;
    }
}
