package net.fusionapp.debug;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Floating debug console rendered on top of the IDE preview activity.
 *
 * <p>A draggable pill ("调试" / "调试N") toggles a bottom sheet with the Lua log and a system
 * log. The whole view is plain Java: no XML resources, no new dependencies.</p>
 */
final class ConsoleOverlay {

    private static final int COLOR_PILL_OK = 0xFF2E7D32;
    private static final int COLOR_PILL_ERROR = 0xFFD84315;
    private static final int COLOR_PANEL = 0xF21C1C1C;
    private static final int COLOR_TEXT = 0xFFE0E0E0;
    private static final int COLOR_DIM = 0xFF9E9E9E;
    private static final int COLOR_ACCENT = 0xFF4FC3F7;
    private static final int COLOR_ERROR = 0xFFFF7043;
    private static final int COLOR_TIME = 0xFF78909C;

    private final Activity activity;
    private final FrameLayout root;
    private final TextView pill;
    private final TextView pillText;
    private final FrameLayout panel;
    private final LinearLayout content;
    private final LinearLayout listContainer;
    private final ScrollView scroll;
    private final TextView summary;
    private final TextView tabLog;
    private final TextView tabSys;
    private final EditText search;
    private final TextView onlyErrorChip;
    private final TextView scrollChip;
    private final TextView fullscreenButton;

    private final List<LogEntry> entries = new ArrayList<>();
    private final SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm:ss", Locale.US);

    private int tab;
    private boolean onlyErrors;
    private boolean autoScroll = true;
    private boolean fullscreen;
    private String query = "";
    private int collapsedHeight;
    private int screenHeight;

    ConsoleOverlay(Activity activity) {
        this.activity = activity;
        this.screenHeight = activity.getResources().getDisplayMetrics().heightPixels;
        this.collapsedHeight = Math.max(dp(220), (int) (screenHeight * 0.46f));

        root = new FrameLayout(activity);
        root.setClickable(false);
        root.setFocusable(false);

        pillText = new TextView(activity);
        pillText.setTextColor(Color.WHITE);
        pillText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        pillText.setTypeface(pillText.getTypeface(), android.graphics.Typeface.BOLD);
        pillText.setGravity(Gravity.CENTER);
        pill = pillText;
        pill.setPadding(dp(16), dp(8), dp(16), dp(8));
        pill.setElevation(dp(8));
        pill.setClickable(true);
        buildPillBackground(false, 0);
        FrameLayout.LayoutParams pillLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM | Gravity.END);
        pillLp.rightMargin = dp(16);
        pillLp.bottomMargin = dp(92);
        root.addView(pill, pillLp);

        panel = new FrameLayout(activity);
        GradientDrawable panelBg = new GradientDrawable();
        panelBg.setColor(COLOR_PANEL);
        float radius = dp(18);
        panelBg.setCornerRadii(new float[]{radius, radius, radius, radius, 0, 0, 0, 0});
        panel.setBackground(panelBg);
        panel.setElevation(dp(14));
        panel.setClickable(true);
        panel.setVisibility(View.GONE);
        FrameLayout.LayoutParams panelLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, collapsedHeight, Gravity.BOTTOM);
        root.addView(panel, panelLp);

        content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(14), dp(6), dp(14), dp(8));
        panel.addView(content, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        FrameLayout handleBox = new FrameLayout(activity);
        View handle = new View(activity);
        handle.setBackground(rounded(0x66FFFFFF, dp(2)));
        FrameLayout.LayoutParams handleLp = new FrameLayout.LayoutParams(dp(44), dp(4), Gravity.CENTER);
        handleBox.addView(handle, handleLp);
        content.addView(handleBox, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(24)));
        handleBox.setOnTouchListener(panelDragListener);

        LinearLayout header = new LinearLayout(activity);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = new TextView(activity);
        title.setText("调试控制台");
        title.setTextColor(Color.WHITE);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        title.setTypeface(title.getTypeface(), android.graphics.Typeface.BOLD);
        header.addView(title);
        summary = new TextView(activity);
        summary.setTextColor(COLOR_DIM);
        summary.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        LinearLayout.LayoutParams summaryLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        summaryLp.leftMargin = dp(10);
        header.addView(summary, summaryLp);
        fullscreenButton = headerButton("全屏");
        header.addView(fullscreenButton);
        TextView clearButton = headerButton("清空");
        header.addView(clearButton);
        TextView closeButton = headerButton("关闭");
        header.addView(closeButton);
        content.addView(header, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout tabs = new LinearLayout(activity);
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams tabsLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tabsLp.topMargin = dp(8);
        tabLog = tabView("日志");
        tabSys = tabView("系统");
        tabs.addView(tabLog);
        LinearLayout.LayoutParams tabGap = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tabGap.leftMargin = dp(8);
        tabs.addView(tabSys, tabGap);
        content.addView(tabs, tabsLp);

        LinearLayout bar = new LinearLayout(activity);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        barLp.topMargin = dp(8);
        search = new EditText(activity);
        search.setSingleLine(true);
        search.setHint("搜索日志...");
        search.setHintTextColor(0xFF757575);
        search.setTextColor(COLOR_TEXT);
        search.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        search.setBackground(rounded(0xFF2A2A2A, dp(8)));
        search.setPadding(dp(10), dp(6), dp(10), dp(6));
        search.setInputType(InputType.TYPE_CLASS_TEXT);
        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                query = s == null ? "" : s.toString().trim().toLowerCase(Locale.US);
                render();
            }
        });
        LinearLayout.LayoutParams searchLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        bar.addView(search, searchLp);
        onlyErrorChip = chip("仅错误");
        LinearLayout.LayoutParams chipLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        chipLp.leftMargin = dp(8);
        bar.addView(onlyErrorChip, chipLp);
        scrollChip = chip("滚动:开");
        LinearLayout.LayoutParams chip2Lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        chip2Lp.leftMargin = dp(6);
        bar.addView(scrollChip, chip2Lp);
        content.addView(bar, barLp);

        scroll = new ScrollView(activity);
        scroll.setFillViewport(true);
        listContainer = new LinearLayout(activity);
        listContainer.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(listContainer, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams scrollLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        scrollLp.topMargin = dp(4);
        content.addView(scroll, scrollLp);

        LinearLayout footer = new LinearLayout(activity);
        footer.setOrientation(LinearLayout.HORIZONTAL);
        footer.setGravity(Gravity.CENTER_VERTICAL);
        TextView copyButton = footerButton("复制全部");
        footer.addView(copyButton);
        View spacer = new View(activity);
        footer.addView(spacer, new LinearLayout.LayoutParams(0, 1, 1f));
        TextView exportButton = footerButton("导出");
        footer.addView(exportButton);
        LinearLayout.LayoutParams footerLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        footerLp.topMargin = dp(6);
        content.addView(footer, footerLp);

        pill.setOnTouchListener(pillTouchListener);
        tabLog.setOnClickListener(v -> {
            tab = 0;
            render();
        });
        tabSys.setOnClickListener(v -> {
            tab = 1;
            render();
        });
        onlyErrorChip.setOnClickListener(v -> {
            onlyErrors = !onlyErrors;
            render();
        });
        scrollChip.setOnClickListener(v -> {
            autoScroll = !autoScroll;
            render();
        });
        fullscreenButton.setOnClickListener(v -> toggleFullscreen());
        clearButton.setOnClickListener(v -> {
            int cleared = 0;
            for (int i = entries.size() - 1; i >= 0; i--) {
                LogEntry e = entries.get(i);
                if (e.source.equals(tab == 0 ? LogEntry.SOURCE_LUA : LogEntry.SOURCE_SYSTEM)) {
                    entries.remove(i);
                    cleared++;
                }
            }
            if (cleared > 0) {
                render();
            }
        });
        closeButton.setOnClickListener(v -> panel.setVisibility(View.GONE));
        copyButton.setOnClickListener(v -> copyVisible());
        exportButton.setOnClickListener(v -> exportVisible());
    }

    Activity activity() {
        return activity;
    }

    void attachToWindow() {
        ViewGroup decor = (ViewGroup) activity.getWindow().getDecorView();
        if (root.getParent() == null) {
            decor.addView(root, new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        }
    }

    void detachFromWindow() {
        ViewGroup parent = (ViewGroup) root.getParent();
        if (parent != null) {
            parent.removeView(root);
        }
    }

    void addFirstSystem(String message) {
        entries.add(0, new LogEntry(System.currentTimeMillis(),
                LogEntry.SOURCE_SYSTEM, false, message, DebugConsole.getCurrentRunId()));
    }

    void add(LogEntry entry, boolean refresh) {
        entries.add(entry);
        if (entries.size() > 5000) {
            entries.remove(0);
        }
        if (entry.error) {
            updatePill();
        }
        if (refresh && panel.getVisibility() == View.VISIBLE) {
            render();
        }
    }

    void render() {
        int tabTotal = 0;
        int tabErrors = 0;
        List<LogEntry> visible = new ArrayList<>();
        String want = tab == 0 ? LogEntry.SOURCE_LUA : LogEntry.SOURCE_SYSTEM;
        for (LogEntry e : entries) {
            if (!e.source.equals(want)) {
                continue;
            }
            tabTotal++;
            if (e.error) {
                tabErrors++;
            }
            if (onlyErrors && !e.error) {
                continue;
            }
            if (!query.isEmpty() && !e.message.toLowerCase(Locale.US).contains(query)) {
                continue;
            }
            visible.add(e);
        }
        summary.setText("共 " + tabTotal + " 条 · 错误 " + tabErrors);
        tabLog.setBackground(rounded(tab == 0 ? 0xFF3A3A3A : Color.TRANSPARENT, dp(14)));
        tabLog.setTextColor(tab == 0 ? Color.WHITE : COLOR_DIM);
        tabSys.setBackground(rounded(tab == 1 ? 0xFF3A3A3A : Color.TRANSPARENT, dp(14)));
        tabSys.setTextColor(tab == 1 ? Color.WHITE : COLOR_DIM);
        styleChip(onlyErrorChip, onlyErrors, "仅错误");
        styleChip(scrollChip, autoScroll, autoScroll ? "滚动:开" : "滚动:关");
        updatePill();

        listContainer.removeAllViews();
        int from = Math.max(0, visible.size() - 500);
        for (int i = from; i < visible.size(); i++) {
            LogEntry e = visible.get(i);
            if (i > from) {
                View divider = new View(activity);
                divider.setBackgroundColor(0x26FFFFFF);
                LinearLayout.LayoutParams dividerLp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, dp(1));
                dividerLp.topMargin = dp(6);
                dividerLp.bottomMargin = dp(6);
                listContainer.addView(divider, dividerLp);
            }
            TextView row = new TextView(activity);
            String level = e.error ? "E" : "I";
            row.setText(timeFormat.format(new Date(e.time)) + "  " + level + "  " + e.message);
            row.setTextColor(e.error ? COLOR_ERROR : COLOR_TEXT);
            row.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            row.setTypeface(android.graphics.Typeface.MONOSPACE);
            row.setPadding(0, dp(2), 0, dp(2));
            row.setTextIsSelectable(true);
            listContainer.addView(row, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
        if (autoScroll) {
            scroll.post(() -> scroll.fullScroll(View.FOCUS_DOWN));
        }
    }

    private void updatePill() {
        int errors = 0;
        for (LogEntry e : entries) {
            if (e.error) {
                errors++;
            }
        }
        pillText.setText(errors > 0 ? "调试" + errors : "调试");
        buildPillBackground(errors > 0, errors);
    }

    private void openPanel() {
        panel.setVisibility(View.VISIBLE);
        updatePill();
        render();
    }

    private void toggleFullscreen() {
        fullscreen = !fullscreen;
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) panel.getLayoutParams();
        if (fullscreen) {
            lp.height = ViewGroup.LayoutParams.MATCH_PARENT;
            panel.setPadding(0, statusBarHeight(), 0, dp(8));
            fullscreenButton.setText("还原");
        } else {
            lp.height = collapsedHeight;
            panel.setPadding(0, 0, 0, 0);
            fullscreenButton.setText("全屏");
        }
        panel.setLayoutParams(lp);
    }

    private void copyVisible() {
        String text = visibleText();
        ClipboardManager clipboard =
                (ClipboardManager) activity.getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard != null) {
            clipboard.setPrimaryClip(ClipData.newPlainText("fa2-debug", text));
            Toast.makeText(activity, "已复制 " + visibleCount() + " 条日志", Toast.LENGTH_SHORT).show();
        }
    }

    private void exportVisible() {
        try {
            File dir = activity.getExternalFilesDir("debug-logs");
            if (dir == null) {
                dir = new File(activity.getFilesDir(), "debug-logs");
            }
            if (!dir.exists()) {
                dir.mkdirs();
            }
            File file = new File(dir,
                    "console_" + new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US)
                            .format(new Date()) + ".txt");
            FileOutputStream out = new FileOutputStream(file);
            OutputStreamWriter writer = new OutputStreamWriter(out, "UTF-8");
            try {
                writer.write(visibleText());
            } finally {
                writer.close();
            }
            Toast.makeText(activity, "已导出: " + file.getAbsolutePath(), Toast.LENGTH_LONG).show();
        } catch (Throwable t) {
            Toast.makeText(activity, "导出失败: " + t, Toast.LENGTH_LONG).show();
        }
    }

    private String visibleText() {
        String want = tab == 0 ? LogEntry.SOURCE_LUA : LogEntry.SOURCE_SYSTEM;
        StringBuilder sb = new StringBuilder();
        for (LogEntry e : entries) {
            if (!e.source.equals(want) || (onlyErrors && !e.error)) {
                continue;
            }
            if (!query.isEmpty() && !e.message.toLowerCase(Locale.US).contains(query)) {
                continue;
            }
            sb.append(timeFormat.format(new Date(e.time))).append(' ')
                    .append(e.error ? 'E' : 'I').append(' ').append(e.message).append('\n');
        }
        return sb.toString();
    }

    private int visibleCount() {
        String want = tab == 0 ? LogEntry.SOURCE_LUA : LogEntry.SOURCE_SYSTEM;
        int n = 0;
        for (LogEntry e : entries) {
            if (e.source.equals(want) && (!onlyErrors || e.error)) {
                n++;
            }
        }
        return n;
    }

    private final View.OnTouchListener panelDragListener = new View.OnTouchListener() {
        private float startY;
        private int startHeight;

        @Override
        public boolean onTouch(View v, MotionEvent event) {
            if (fullscreen) {
                return false;
            }
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    startY = event.getRawY();
                    startHeight = panel.getLayoutParams().height;
                    return true;
                case MotionEvent.ACTION_MOVE: {
                    int delta = (int) (startY - event.getRawY());
                    int maxHeight = screenHeight - statusBarHeight();
                    int newHeight = Math.max(dp(220), Math.min(startHeight + delta, maxHeight));
                    FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) panel.getLayoutParams();
                    lp.height = newHeight;
                    panel.setLayoutParams(lp);
                    return true;
                }
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL: {
                    int height = panel.getLayoutParams().height;
                    if (height > dp(220)) {
                        collapsedHeight = height;
                    }
                    return true;
                }
                default:
                    return false;
            }
        }
    };

    private final View.OnTouchListener pillTouchListener = new View.OnTouchListener() {
        private float downX;
        private float downY;
        private float baseTx;
        private float baseTy;
        private boolean dragging;

        @Override
        public boolean onTouch(View v, MotionEvent event) {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    downX = event.getRawX();
                    downY = event.getRawY();
                    baseTx = pill.getTranslationX();
                    baseTy = pill.getTranslationY();
                    dragging = false;
                    return true;
                case MotionEvent.ACTION_MOVE: {
                    float dx = event.getRawX() - downX;
                    float dy = event.getRawY() - downY;
                    if (!dragging && Math.hypot(dx, dy) > dp(8)) {
                        dragging = true;
                    }
                    if (dragging) {
                        float tx = baseTx + dx;
                        float ty = baseTy + dy;
                        int left = (int) (pill.getLeft() + tx);
                        int right = (int) (pill.getRight() + tx);
                        int top = (int) (pill.getTop() + ty);
                        int bottom = (int) (pill.getBottom() + ty);
                        if (left < 0) {
                            tx -= left;
                        }
                        if (right > root.getWidth()) {
                            tx -= right - root.getWidth();
                        }
                        if (top < statusBarHeight()) {
                            ty += statusBarHeight() - top;
                        }
                        if (bottom > root.getHeight()) {
                            ty -= bottom - root.getHeight();
                        }
                        pill.setTranslationX(tx);
                        pill.setTranslationY(ty);
                    }
                    return true;
                }
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    if (!dragging) {
                        if (panel.getVisibility() == View.VISIBLE) {
                            panel.setVisibility(View.GONE);
                        } else {
                            openPanel();
                        }
                    }
                    return true;
                default:
                    return false;
            }
        }
    };

    private void buildPillBackground(boolean error, int count) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(error ? COLOR_PILL_ERROR : COLOR_PILL_OK);
        bg.setCornerRadius(dp(22));
        bg.setStroke(dp(1), 0x33FFFFFF);
        pill.setBackground(bg);
    }

    private TextView headerButton(String text) {
        TextView view = new TextView(activity);
        view.setText(text);
        view.setTextColor(COLOR_ACCENT);
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        view.setPadding(dp(7), dp(6), dp(7), dp(6));
        view.setClickable(true);
        return view;
    }

    private TextView footerButton(String text) {
        TextView view = new TextView(activity);
        view.setText(text);
        view.setTextColor(COLOR_ACCENT);
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        view.setPadding(dp(4), dp(6), dp(4), dp(6));
        view.setClickable(true);
        return view;
    }

    private TextView tabView(String text) {
        TextView view = new TextView(activity);
        view.setText(text);
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        view.setGravity(Gravity.CENTER);
        view.setPadding(dp(16), dp(6), dp(16), dp(6));
        view.setClickable(true);
        return view;
    }

    private TextView chip(String text) {
        TextView view = new TextView(activity);
        view.setText(text);
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        view.setGravity(Gravity.CENTER);
        view.setPadding(dp(10), dp(5), dp(10), dp(5));
        view.setClickable(true);
        return view;
    }

    private void styleChip(TextView view, boolean active, String text) {
        view.setText(text);
        view.setTextColor(active ? 0xFF7FE3D3 : COLOR_DIM);
        view.setBackground(rounded(active ? 0xFF243A38 : 0xFF2A2A2A, dp(12)));
    }

    private int statusBarHeight() {
        int id = activity.getResources().getIdentifier("status_bar_height", "dimen", "android");
        if (id > 0) {
            return activity.getResources().getDimensionPixelSize(id);
        }
        return dp(24);
    }

    private GradientDrawable rounded(int color, int radius) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(radius);
        return bg;
    }

    private int dp(float value) {
        return (int) (TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value,
                activity.getResources().getDisplayMetrics()) + 0.5f);
    }
}
