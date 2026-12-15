package com.icon.designer;

import android.content.Context;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.AbsListView;
import android.widget.AdapterView;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridView;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/**
 * 图标浏览面板
 *
 * <p>功能： 1. 本地图标和网络图标切换 2. 本地图标分类筛选 3. 本地及网络图标搜索 4. 网络搜索防抖处理 5. 网络图标分页加载 6. 图标选择回调
 *
 * <p>使用场景： - IconPickerSheet：底部弹窗中的图标选择面板 - IconLibraryActivity：独立图标仓库页面
 *
 * <p>面板不负责标题栏、关闭按钮及整体高度控制， 外部容器负责分配显示空间。
 *
 * <p>数据来源： - 本地：IconRepository - 网络：IconfontApi
 *
 * <p>兼容要求： - 最低 Android 版本：API 21 - 不依赖 Java 8 函数式接口
 */
public class IconBrowserPanel extends LinearLayout {

    // ==================== 接口与常量 ====================

    /** 图标点击回调 */
    public interface OnIconClicked {
        void onIconClicked(IconEntry icon);
    }

    /** 标签类型 */
    public static final int TAB_LOCAL = 0;

    public static final int TAB_NET = 1;

    private static final int TRANSPARENT = Color.TRANSPARENT;

    /** 网络搜索每页加载数量 */
    private static final int NET_PAGE_SIZE = 60;

    /** 搜索防抖时间 */
    private static final long SEARCH_DEBOUNCE_MS = 250;

    /** 分类标签圆角半径 */
    private static final int CHIP_RADIUS = 50;

    // ==================== 核心对象 ====================

    private final Context ctx;
    private final IconRepository repo;
    private final IconfontApi api;

    private final IconAdapter localAdapter;
    private final IconAdapter netAdapter;

    private final Handler ui = new Handler(Looper.getMainLooper());

    private Runnable pendingSearch;
    private OnIconClicked callback;

    // ==================== 主题颜色 ====================

    private final int primary;
    private final int chipBg;
    private final int textColor;
    private final int textSecondary;
    private final int surface;
    private final int field;
    private final int lineColor;
    private final int hint;
    private final int iconTint;

    // ==================== 当前状态 ====================

    /** 当前选中的标签 */
    private int currentTab = TAB_LOCAL;

    /** 当前选中的本地分类 */
    private String currentCategory;

    /** 搜索请求序号，用于过滤过期请求 */
    private int searchSeq = 0;

    /** 是否执行过网络搜索 */
    private boolean netSearched = false;

    /** 当前网络搜索关键词 */
    private String netQuery = "";

    /** 当前网络页码 */
    private int netPage = 0;

    /** 网络搜索结果总数 */
    private int netTotal = 0;

    /** 是否还有下一页 */
    private boolean netHasMore = false;

    /** 是否正在加载网络数据 */
    private boolean netLoading = false;

    // ==================== 控件引用 ====================

    private HorizontalScrollView catScroll;
    private LinearLayout catBar;

    private EditText search;
    private TextView statusView;
    private ProgressBar progressBar;

    private GridView localGrid;
    private GridView netGrid;

    /** 本地 / 网络标签 */
    private final List<TextView> tabButtons = new ArrayList<TextView>();

    /** 标签指示器 */
    private final List<View> tabIndicators = new ArrayList<View>();

    // ==================== 构造方法 ====================

    public IconBrowserPanel(Context context) {
        super(context);

        ctx = context;

        repo = IconRepository.get(context);
        api = new IconfontApi();

        // 获取当前主题配置
        Theme theme = Theme.of(context);

        primary = theme.primary;
        chipBg = theme.chip;
        textColor = theme.text;
        textSecondary = theme.textSecondary;
        surface = theme.surface;
        field = theme.field;
        lineColor = theme.divider;
        hint = theme.hint;
        iconTint = theme.iconTint;

        setOrientation(VERTICAL);
        setBackgroundColor(surface);
        setPadding(dp(16), 0, dp(16), 0);

        // ==================== 搜索框 ====================

        search = new EditText(context);
        search.setHint("搜索图标名称…");
        search.setSingleLine(true);
        search.setTextSize(14);
        search.setTextColor(textColor);
        search.setHintTextColor(hint);
        search.setBackgroundDrawable(fieldBox());
        search.setPadding(dp(12), dp(10), dp(12), dp(10));

        addView(search, lpMatchWrap());

        // ==================== 本地 / 网络标签 ====================

        LinearLayout tabRow = new LinearLayout(context);
        tabRow.setOrientation(HORIZONTAL);

        addResultTab(tabRow, "本地", TAB_LOCAL);
        addResultTab(tabRow, "网络", TAB_NET);

        addView(tabRow, lpMatchWrap());

        // ==================== 本地分类栏 ====================

        catScroll = new HorizontalScrollView(context);
        catScroll.setHorizontalScrollBarEnabled(false);

        catBar = new LinearLayout(context);
        catBar.setOrientation(HORIZONTAL);
        catBar.setPadding(0, dp(8), 0, dp(4));

        catScroll.addView(
                catBar,
                new HorizontalScrollView.LayoutParams(
                        LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT));

        addView(catScroll, lpMatchWrap());

        // ==================== 状态提示 ====================

        statusView = new TextView(context);
        statusView.setTextSize(12);
        statusView.setTextColor(textSecondary);
        statusView.setGravity(Gravity.CENTER);
        statusView.setPadding(0, dp(6), 0, dp(2));

        addView(statusView, lpMatchWrap());

        // ==================== 图标结果区域 ====================

        FrameLayout resultFrame = new FrameLayout(context);
        resultFrame.setPadding(0, dp(2), 0, 0);

        // 本地图标网格
        localAdapter = new IconAdapter(context, new ArrayList<IconEntry>());

        localAdapter.setTint(iconTint);
        localAdapter.setLabelColor(textSecondary);

        localGrid = buildGrid(localAdapter);

        resultFrame.addView(
                localGrid,
                new FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT));

        // 网络图标网格
        netAdapter = new IconAdapter(context, new ArrayList<IconEntry>());

        netAdapter.setTint(iconTint);
        netAdapter.setLabelColor(textSecondary);

        netGrid = buildGrid(netAdapter);
        netGrid.setVisibility(View.GONE);

        // 接近列表底部时自动加载下一页
        netGrid.setOnScrollListener(
                new AbsListView.OnScrollListener() {

                    @Override
                    public void onScrollStateChanged(AbsListView view, int state) {}

                    @Override
                    public void onScroll(
                            AbsListView view, int firstVisible, int visibleCount, int totalCount) {
                        if (totalCount == 0) return;

                        if (firstVisible + visibleCount >= totalCount - 6) {
                            loadMoreNet();
                        }
                    }
                });

        resultFrame.addView(
                netGrid,
                new FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT));

        // 加载进度条
        progressBar = new ProgressBar(context);
        progressBar.setIndeterminate(true);
        progressBar.setVisibility(View.GONE);

        if (progressBar.getIndeterminateDrawable() != null) {
            progressBar.getIndeterminateDrawable().setColorFilter(primary, PorterDuff.Mode.SRC_IN);
        }

        FrameLayout.LayoutParams pgLp =
                new FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.WRAP_CONTENT,
                        FrameLayout.LayoutParams.WRAP_CONTENT);

        pgLp.gravity = Gravity.CENTER;

        resultFrame.addView(progressBar, pgLp);

        // 结果区域占据剩余高度
        addView(resultFrame, new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f));

        // ==================== 搜索监听 ====================

        search.addTextChangedListener(
                new TextWatcher() {

                    @Override
                    public void beforeTextChanged(
                            CharSequence s, int start, int count, int after) {}

                    @Override
                    public void onTextChanged(CharSequence s, int start, int before, int count) {
                        applySearch(s.toString().trim());
                    }

                    @Override
                    public void afterTextChanged(Editable e) {}
                });

        // 默认显示本地图标
        switchTab(TAB_LOCAL);
    }

    // ==================== 对外接口 ====================

    /** 设置图标选择回调 */
    public void setOnIconClicked(OnIconClicked cb) {
        callback = cb;
    }

    /** 切换到网络图标 */
    public void switchToNet() {
        switchTab(TAB_NET);
    }

    /** 切换到本地图标 */
    public void switchToLocal() {
        switchTab(TAB_LOCAL);
    }

    /** 提前获取网络接口令牌 */
    public void warmUp() {
        api.warmUp();
    }

    // ==================== 结果标签 ====================

    /** 创建本地 / 网络切换标签 */
    private void addResultTab(LinearLayout row, String text, final int tab) {
        LinearLayout cell = new LinearLayout(ctx);
        cell.setOrientation(VERTICAL);
        cell.setGravity(Gravity.CENTER_HORIZONTAL);
        cell.setLayoutParams(weight());

        View.OnClickListener click =
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        switchTab(tab);
                    }
                };

        cell.setOnClickListener(click);

        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextSize(14);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(0, dp(10), 0, dp(8));
        tv.setOnClickListener(click);

        cell.addView(tv, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));

        tabButtons.add(tv);

        // 标签底部指示器
        View indicator = new View(ctx);
        indicator.setLayoutParams(new LayoutParams(dp(22), dp(3)));

        cell.addView(indicator);
        tabIndicators.add(indicator);

        row.addView(cell);
    }

    /** 更新标签选中状态 */
    private void styleTabs() {
        for (int i = 0; i < tabButtons.size(); i++) {

            boolean selected = i == currentTab;

            tabButtons.get(i).setTextColor(selected ? primary : textSecondary);

            tabIndicators.get(i).setBackgroundColor(selected ? primary : TRANSPARENT);
        }
    }

    /** 切换本地 / 网络标签 */
    private void switchTab(int tab) {

        currentTab = tab;

        styleTabs();

        if (tab == TAB_LOCAL) {

            // 使之前的网络请求失效
            searchSeq++;

            if (pendingSearch != null) {
                ui.removeCallbacks(pendingSearch);
                pendingSearch = null;
            }

            progressBar.setVisibility(View.GONE);

            localGrid.setVisibility(View.VISIBLE);
            netGrid.setVisibility(View.GONE);

            catScroll.setVisibility(View.VISIBLE);

            search.setHint("搜索图标名称…");

            buildLocalCategories();

            applySearch(search.getText().toString().trim());

        } else {

            api.warmUp();

            localGrid.setVisibility(View.GONE);
            netGrid.setVisibility(View.VISIBLE);

            catScroll.setVisibility(View.GONE);

            search.setHint("搜索网络图标…");

            String query = search.getText().toString().trim();

            if (!query.isEmpty()) {

                searchOnline(query);

            } else {

                progressBar.setVisibility(View.GONE);

                statusView.setText(netSearched ? "输入关键词搜索网络图标" : "输入关键词开始搜索网络图标");
            }
        }
    }

    // ==================== 搜索功能 ====================

    /** 根据当前标签执行对应搜索 */
    private void applySearch(String query) {

        if (currentTab == TAB_LOCAL) {

            searchSeq++;

            localAdapter.setData(
                    query.isEmpty()
                            ? (currentCategory == null
                                    ? repo.getAll()
                                    : repo.getIcons(currentCategory))
                            : repo.search(query));

            statusView.setText(
                    query.isEmpty()
                            ? "本地 " + repo.getAll().size() + " 个图标"
                            : "本地找到 " + localAdapter.getCount() + " 个图标");

        } else {

            searchOnline(query);
        }
    }

    /**
     * 网络图标搜索
     *
     * <p>使用防抖机制，避免输入过程中频繁发送请求。
     */
    private void searchOnline(final String query) {

        final int seq = ++searchSeq;

        // 取消上一次等待执行的搜索
        if (pendingSearch != null) {
            ui.removeCallbacks(pendingSearch);
            pendingSearch = null;
        }

        netQuery = query;
        netPage = 0;
        netTotal = 0;
        netHasMore = false;
        netLoading = false;

        if (query.isEmpty()) {

            progressBar.setVisibility(View.GONE);

            netAdapter.setData(new ArrayList<IconEntry>());

            statusView.setText(netSearched ? "输入关键词搜索网络图标" : "输入关键词开始搜索网络图标");

            return;
        }

        netSearched = true;

        progressBar.setVisibility(View.VISIBLE);
        statusView.setText("正在搜索网络…");

        pendingSearch =
                new Runnable() {

                    @Override
                    public void run() {

                        if (seq != searchSeq) return;

                        requestNetPage(seq, query, 1, false);
                    }
                };

        ui.postDelayed(pendingSearch, SEARCH_DEBOUNCE_MS);
    }

    /** 加载网络搜索结果的下一页 */
    private void loadMoreNet() {

        if (currentTab != TAB_NET) return;
        if (netLoading || !netHasMore) return;
        if (netQuery == null || netQuery.isEmpty()) return;

        requestNetPage(searchSeq, netQuery, netPage + 1, true);
    }

    /**
     * 请求网络图标
     *
     * @param seq 当前搜索请求序号
     * @param query 搜索关键词
     * @param page 请求页码
     * @param append 是否追加到现有列表
     */
    private void requestNetPage(
            final int seq, final String query, final int page, final boolean append) {

        netLoading = true;

        if (append) {

            statusView.setText("正在加载更多…");

        } else {

            progressBar.setVisibility(View.VISIBLE);
        }

        api.search(
                query,
                page,
                NET_PAGE_SIZE,
                new IconfontApi.Callback<IconfontApi.SearchResult>() {

                    @Override
                    public void onSuccess(IconfontApi.SearchResult result) {

                        // 忽略已经过期的搜索结果
                        if (seq != searchSeq) return;

                        netLoading = false;

                        progressBar.setVisibility(View.GONE);

                        netPage = page;
                        netTotal = result.total;

                        int before = append ? netAdapter.getCount() : 0;

                        if (append) {

                            netAdapter.appendDataDistinct(result.icons);

                        } else {

                            netAdapter.setData(result.icons);
                        }

                        int shown = netAdapter.getCount();

                        if (shown == 0) {

                            netHasMore = false;
                            statusView.setText("没有找到相关图标");

                            return;
                        }

                        netHasMore =
                                !result.icons.isEmpty()
                                        && (!append || shown > before)
                                        && shown < result.total;

                        if (netHasMore) {

                            statusView.setText(
                                    "已显示 " + shown + " / " + result.total + " 个，继续上滑加载更多");

                        } else {

                            statusView.setText("已全部加载，共 " + shown + " 个图标");
                        }
                    }

                    @Override
                    public void onError(String message) {

                        if (seq != searchSeq) return;

                        netLoading = false;

                        progressBar.setVisibility(View.GONE);
                        netHasMore = false;

                        statusView.setText(append ? "加载更多失败：" + message : "搜索失败：" + message);
                    }
                });
    }

    // ==================== 本地分类 ====================

    /** 重建本地分类标签 */
    private void buildLocalCategories() {

        catBar.removeAllViews();

        addChip("全部", null);

        for (String category : repo.getCategories()) {
            addChip(category, category);
        }
    }

    /**
     * 创建圆角胶囊分类标签
     *
     * <p>选中状态： - 背景使用主题主色 - 文字使用白色
     *
     * <p>未选中状态： - 背景使用主题分类色 - 文字使用次级文字颜色
     */
    private void addChip(final String label, final String category) {

        TextView chip = new TextView(ctx);

        chip.setText(label);
        chip.setTextSize(12);
        chip.setGravity(Gravity.CENTER);

        // 调整标签内部间距
        chip.setPadding(dp(14), dp(7), dp(14), dp(7));

        boolean selected =
                category == null ? currentCategory == null : category.equals(currentCategory);

        // 使用 GradientDrawable 实现圆角背景
        GradientDrawable background = new GradientDrawable();

        background.setShape(GradientDrawable.RECTANGLE);

        background.setCornerRadius(dp(CHIP_RADIUS));

        background.setColor(selected ? primary : chipBg);

        chip.setBackground(background);

        chip.setTextColor(selected ? Color.WHITE : textSecondary);

        // 点击分类后更新筛选条件
        chip.setOnClickListener(
                new View.OnClickListener() {

                    @Override
                    public void onClick(View v) {

                        currentCategory = category;

                        search.setText("");

                        applySearch("");

                        buildLocalCategories();
                    }
                });

        // 分类之间增加间距
        LayoutParams lp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);

        lp.setMargins(0, 0, dp(8), 0);

        catBar.addView(chip, lp);
    }

    // ==================== 图标网格 ====================

    /** 创建统一配置的图标网格 */
    private GridView buildGrid(IconAdapter adapter) {

        GridView grid = new GridView(ctx);

        grid.setNumColumns(5);

        grid.setVerticalSpacing(dp(4));
        grid.setHorizontalSpacing(dp(4));

        grid.setNestedScrollingEnabled(true);

        grid.setAdapter(adapter);

        // 图标点击回调
        grid.setOnItemClickListener(
                new AdapterView.OnItemClickListener() {

                    @Override
                    public void onItemClick(
                            AdapterView<?> parent, View view, int position, long id) {

                        IconAdapter currentAdapter = (IconAdapter) parent.getAdapter();

                        if (callback != null) {

                            callback.onIconClicked((IconEntry) currentAdapter.getItem(position));
                        }
                    }
                });

        return grid;
    }

    // ==================== 布局辅助方法 ====================

    /** 创建水平方向等权重布局参数 */
    private LayoutParams weight() {

        return new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f);
    }

    /** 创建宽度填满、高度自适应的布局参数 */
    private LayoutParams lpMatchWrap() {

        return new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
    }

    /** dp 转 px */
    private int dp(float value) {

        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    // ==================== 背景样式 ====================

    /**
     * 创建搜索框背景
     *
     * <p>支持主题颜色、圆角和边框。
     */
    private GradientDrawable fieldBox() {

        GradientDrawable drawable = new GradientDrawable();

        drawable.setShape(GradientDrawable.RECTANGLE);

        drawable.setColor(field);

        drawable.setCornerRadius(dp(8));

        drawable.setStroke(dp(1), lineColor);

        return drawable;
    }
}
