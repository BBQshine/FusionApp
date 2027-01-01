package net.fusionapp.ui.view;

import android.content.Context;
import android.content.res.Resources;
import android.content.res.TypedArray;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.cardview.widget.CardView;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.core.content.ContextCompat;

import net.fusionapp.R;

/**
 * Small colored notice card used inside IDE dialogs. Restored as source so its
 * colors follow the Material 3 theme (the old bytecode hardcoded a white card
 * with theme-colored text, which was unreadable in dark mode).
 */
public class AlertMessageView extends CardView {

    private static final String[] ATTR_NAMES = {
            "action", "icon", "icon_gravity", "message", "message_type",
            "never_show_again_mark", "title"
    };

    private ImageView icon;
    private TextView title;
    private TextView message;
    private TextView action;

    public AlertMessageView(Context context) {
        super(context);
        inflateContent(context, null);
    }

    public AlertMessageView(Context context, AttributeSet attrs) {
        super(context, attrs);
        inflateContent(context, attrs);
    }

    private void inflateContent(Context context, AttributeSet attrs) {
        LayoutInflater.from(context).inflate(R.layout.alert_card_view, this, true);
        icon = findViewById(R.id.icon);
        title = findViewById(R.id.title);
        message = findViewById(R.id.message);
        action = findViewById(R.id.action_positive);
        if (attrs == null) {
            return;
        }
        Resources resources = context.getResources();
        int[] ids = new int[ATTR_NAMES.length];
        for (int i = 0; i < ATTR_NAMES.length; i++) {
            ids[i] = resources.getIdentifier(ATTR_NAMES[i], "attr", context.getPackageName());
        }
        TypedArray values = context.obtainStyledAttributes(attrs, ids);
        try {
            int type = values.getInt(4, 0);
            String messageText = values.getString(3);
            Drawable iconDrawable = values.getDrawable(1);
            String titleText = values.getString(6);
            int iconGravity = values.getInt(2, 1);
            String actionText = values.getString(0);
            if (actionText != null) {
                setAction(actionText);
            }
            if (messageText != null) {
                message.setText(messageText);
            } else {
                message.setVisibility(GONE);
            }
            if (titleText != null) {
                title.setText(titleText);
            }
            setMessageType(type);
            setIconGravity(iconGravity == 0);
            if (iconDrawable != null) {
                icon.setImageDrawable(iconDrawable);
            } else if (type == 0) {
                title.setPadding(0, 0, 0, 0);
            }
        } finally {
            values.recycle();
        }
    }

    private void setIconGravity(boolean centered) {
        ViewGroup.LayoutParams params = icon.getLayoutParams();
        if (params instanceof ConstraintLayout.LayoutParams) {
            ((ConstraintLayout.LayoutParams) params).bottomToBottom = centered ? 0 : -1;
        }
    }

    public TextView getAction() {
        return action;
    }

    public TextView getMessageView() {
        return message;
    }

    public void setAction(int textRes) {
        setAction(getContext().getResources().getString(textRes));
    }

    public void setAction(String text) {
        action.setText(text);
        if (action.getVisibility() == GONE) {
            action.setVisibility(VISIBLE);
        }
    }

    public void setActionClick(View.OnClickListener listener) {
        action.setOnClickListener(v -> {
            if (listener != null) {
                listener.onClick(v);
            }
            detachFromParent();
        });
    }

    /**
     * The old bytecode's obfuscated listener bridge calls this directly.
     */
    public void d(View.OnClickListener listener, View view) {
        if (listener != null) {
            listener.onClick(view);
        }
        detachFromParent();
    }

    /**
     * The "never show again" bridge calls this directly.
     */
    public void f(String mark, View view) {
        com.androlua.LuaApplication.getInstance().setSharedData(mark, Boolean.TRUE);
        setVisibility(GONE);
    }

    private void detachFromParent() {
        ViewParent parent = getParent();
        if (parent instanceof ViewGroup) {
            ((ViewGroup) parent).removeView(this);
        }
    }

    public void setMessageType(int type) {
        int cardColor;
        int titleColor;
        int messageColor;
        int actionColor;
        int iconRes = 0;
        int titleRes;
        int fallbackCard = ContextCompat.getColor(getContext(),
                R.color.windowLightBackground);
        if (type == 2) { // error
            cardColor = themeColor("colorErrorContainer", fallbackCard);
            titleColor = messageColor = actionColor =
                    themeColor("colorOnErrorContainer",
                            ContextCompat.getColor(getContext(), R.color.white));
            iconRes = R.drawable.ic_error_white_28dp;
            titleRes = R.string.error;
        } else if (type == 1) { // warning
            cardColor = themeColor("colorSurfaceContainerHigh", fallbackCard);
            titleColor = themeColor("colorOnSurface",
                    ContextCompat.getColor(getContext(), R.color.textColorPrimary));
            messageColor = themeColor("colorOnSurfaceVariant",
                    ContextCompat.getColor(getContext(), R.color.textColorPrimary));
            actionColor = themeColor("colorPrimary",
                    ContextCompat.getColor(getContext(), R.color.warringYellow));
            iconRes = R.drawable.ic_baseline_new_releases_yellow_28;
            titleRes = R.string.warning;
        } else { // neutral notice
            cardColor = themeColor("colorSurfaceContainerLow", fallbackCard);
            titleColor = messageColor = actionColor =
                    themeColor("colorOnSurface",
                            ContextCompat.getColor(getContext(), R.color.textColorPrimary));
            titleRes = R.string.tips;
        }
        if (iconRes != 0) {
            icon.setImageResource(iconRes);
        }
        title.setTextColor(titleColor);
        message.setTextColor(messageColor);
        setCardBackgroundColor(cardColor);
        if (action != null) {
            action.setTextColor(actionColor);
        }
        if (title.getText().length() == 0) {
            title.setText(titleRes);
        }
    }

    private int themeColor(String attrName, int fallback) {
        Context context = getContext();
        try {
            Resources resources = context.getResources();
            int id = resources.getIdentifier(attrName, "attr", context.getPackageName());
            if (id == 0) {
                id = resources.getIdentifier(attrName, "attr", null);
            }
            if (id != 0) {
                TypedValue value = new TypedValue();
                if (context.getTheme().resolveAttribute(id, value, true)) {
                    if (value.resourceId != 0) {
                        return ContextCompat.getColor(context, value.resourceId);
                    }
                    if (value.type >= TypedValue.TYPE_FIRST_COLOR_INT
                            && value.type <= TypedValue.TYPE_LAST_COLOR_INT) {
                        return value.data;
                    }
                }
            }
        } catch (Throwable ignored) {
            // fall through to the legacy color
        }
        return fallback;
    }

    public void setNeverShowAgain(String mark) {
        Object hidden = com.androlua.LuaApplication.getInstance()
                .getSharedData(mark, Boolean.FALSE);
        if (Boolean.TRUE.equals(hidden)) {
            setVisibility(GONE);
            return;
        }
        setAction(R.string.never_show_again);
        setActionClick(v -> {
            com.androlua.LuaApplication.getInstance().setSharedData(mark, Boolean.TRUE);
            setVisibility(GONE);
        });
    }
}
