package com.icon.designer;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.widget.SearchView;
import androidx.appcompat.widget.Toolbar;
import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.StaggeredGridLayoutManager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import net.fusionapp.R;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * IDE icon warehouse: the original three-column card grid and AppCompat toolbar,
 * now split into local (bundled material-icons.zip) and online (iconfont.cn)
 * icons.  The online view follows the reference icon warehouse's search,
 * debounce and paging behavior.
 *
 * <p>The old IconsLibraryActivity class in the engine jar is kept and routed to
 * this activity by an activity-alias, so all existing callers (including the
 * choice-mode result contract and the current-icon-name key) keep working.</p>
 */
public class IconLibraryActivity extends net.fusionapp.a {

    public static final String EXTRA_CHOICE_MODE = "choice_mode_enabled";
    public static final String EXTRA_ICON_FILE = "icon_file_key";

    private static final int TAB_LOCAL = 0;
    private static final int TAB_NET = 1;
    private static final int NET_PAGE_SIZE = 60;
    private static final long SEARCH_DEBOUNCE_MS = 250L;
    private static final String[] MATERIAL_CATEGORY_KEYS = {
            "action", "alert", "av", "communication", "content", "device", "editor", "file",
            "hardware", "image", "maps", "navigation", "notification", "places", "social", "toggle"
    };
    private static final String[] NETWORK_CATEGORY = {"iconfont"};

    private final Handler ui = new Handler(Looper.getMainLooper());
    private final List<TextView> tabLabels = new ArrayList<>();
    private final List<View> tabIndicators = new ArrayList<>();

    private IconRepository repo;
    private IconfontApi api;
    private boolean choiceMode;
    private boolean returned;
    private int currentTab = TAB_LOCAL;
    private String currentCategory;
    private String query = "";

    private LinearLayout tabsRow;
    private TextView statusView;
    private View loadingView;
    private TextView emptyView;
    private RecyclerView grid;
    private IconGridAdapter adapter;
    private StaggeredGridLayoutManager gridManager;
    private MenuItem categoryMenuItem;
    private MenuItem searchMenuItem;
    private SearchView searchView;

    private int searchSeq;
    private Runnable pendingSearch;
    private boolean netLoading;
    private boolean netSearched;
    private String netQuery = "";
    private int netPage;
    private int netTotal;
    private boolean netHasMore;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        choiceMode = getIntent() != null
                && getIntent().getBooleanExtra(EXTRA_CHOICE_MODE, false);
        setContentView(R.layout.activity_icon_library);

        Toolbar toolbar = findViewById(R.id.icon_library_toolbar);
        toolbar.setTitle(R.string.title_icon_library);
        setSupportActionBar(toolbar);
        if (choiceMode) {
            toolbar.setSubtitle(R.string.select_icon);
        }

        tabsRow = findViewById(R.id.icon_library_tabs);
        statusView = findViewById(R.id.icon_library_status);
        loadingView = findViewById(R.id.icon_library_loading);
        emptyView = findViewById(R.id.icon_library_empty);
        grid = findViewById(R.id.icon_library_grid);

        buildTabs();
        buildGrid();
        api = new IconfontApi();
        showLoading();

        // Match the old warehouse: local data is parsed off the main thread.
        IconRepository.preload(this, new Runnable() {
            @Override
            public void run() {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                try {
                    repo = IconRepository.get(IconLibraryActivity.this);
                } catch (Throwable error) {
                    loadingView.setVisibility(View.GONE);
                    showEmpty("图标仓库初始化失败：" + error.getMessage());
                    return;
                }
                loadingView.setVisibility(View.GONE);
                grid.setVisibility(View.VISIBLE);
                styleTabs();
                refreshCurrentTab();
            }
        });
    }

    private void buildTabs() {
        tabsRow.removeAllViews();
        tabLabels.clear();
        tabIndicators.clear();
        int selectedColor = ContextCompat.getColor(this, R.color.colorAccent);
        int normalColor = ContextCompat.getColor(this, R.color.textColorSecondary);
        String[] labels = {"本地图标", "网络图标"};
        for (int i = 0; i < labels.length; i++) {
            final int tab = i;
            LinearLayout cell = new LinearLayout(this);
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.setGravity(Gravity.CENTER_HORIZONTAL);
            cell.setLayoutParams(new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            TextView label = new TextView(this);
            label.setText(labels[i]);
            label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
            label.setGravity(Gravity.CENTER);
            label.setPadding(0, dp(11), 0, dp(7));
            label.setTextColor(i == TAB_LOCAL ? selectedColor : normalColor);
            cell.addView(label, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

            View indicator = new View(this);
            indicator.setLayoutParams(new LinearLayout.LayoutParams(dp(28), dp(3)));
            indicator.setBackgroundColor(i == TAB_LOCAL ? selectedColor : Color.TRANSPARENT);
            cell.addView(indicator);

            cell.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    switchTab(tab);
                }
            });
            label.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    switchTab(tab);
                }
            });
            tabsRow.addView(cell);
            tabLabels.add(label);
            tabIndicators.add(indicator);
        }
    }

    private void styleTabs() {
        int selectedColor = ContextCompat.getColor(this, R.color.colorAccent);
        int normalColor = ContextCompat.getColor(this, R.color.textColorSecondary);
        for (int i = 0; i < tabLabels.size(); i++) {
            boolean selected = i == currentTab;
            tabLabels.get(i).setTextColor(selected ? selectedColor : normalColor);
            tabIndicators.get(i).setBackgroundColor(selected ? selectedColor : Color.TRANSPARENT);
        }
    }

    private void buildGrid() {
        adapter = new IconGridAdapter(this);
        gridManager = new StaggeredGridLayoutManager(3, StaggeredGridLayoutManager.VERTICAL);
        gridManager.setGapStrategy(StaggeredGridLayoutManager.GAP_HANDLING_NONE);
        grid.setLayoutManager(gridManager);
        grid.setAdapter(adapter);
        grid.setHasFixedSize(false);
        grid.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(RecyclerView recyclerView, int dx, int dy) {
                if (currentTab != TAB_NET || dy <= 0 || netLoading || !netHasMore) {
                    return;
                }
                int[] last = gridManager.findLastVisibleItemPositions(null);
                int max = 0;
                for (int p : last) {
                    if (p > max) {
                        max = p;
                    }
                }
                if (max >= adapter.getItemCount() - 6) {
                    requestNetPage(searchSeq, netQuery, netPage + 1, true);
                }
            }
        });
    }

    private void showLoading() {
        loadingView.setVisibility(View.VISIBLE);
        grid.setVisibility(View.GONE);
        emptyView.setVisibility(View.GONE);
        statusView.setVisibility(View.GONE);
    }

    private void refreshCurrentTab() {
        if (currentTab == TAB_LOCAL) {
            applyLocalFilter();
        } else {
            showNetworkStart();
            String q = query.trim();
            if (!q.isEmpty()) {
                onNetworkQueryChanged(q);
            }
        }
    }

    private void switchTab(int tab) {
        if (currentTab == tab) {
            return;
        }
        currentTab = tab;
        styleTabs();
        cancelPendingNetwork();
        searchSeq++;
        netLoading = false;
        netHasMore = false;
        updateMenuForTab();
        if (tab == TAB_LOCAL) {
            hideEmpty();
            if (repo != null) {
                applyLocalFilter();
            }
        } else {
            api.warmUp();
            adapter.setData(new ArrayList<IconEntry>());
            showNetworkStart();
            String q = query.trim();
            if (!q.isEmpty()) {
                onNetworkQueryChanged(q);
            } else if (searchView != null) {
                searchView.setQueryHint("搜索网络图标…");
            }
        }
    }

    private void updateMenuForTab() {
        if (categoryMenuItem != null) {
            categoryMenuItem.setVisible(currentTab == TAB_LOCAL);
            if (currentTab == TAB_LOCAL) {
                categoryMenuItem.setTitle(currentCategory == null
                        ? getString(R.string.all) : categoryLabel(currentCategory));
            }
        }
        if (searchView != null) {
            searchView.setQueryHint(currentTab == TAB_LOCAL
                    ? "搜索本地图标…" : "搜索网络图标…");
        }
    }

    private void showNetworkStart() {
        statusView.setVisibility(View.VISIBLE);
        statusView.setText(netSearched ? "输入关键词搜索网络图标" : "输入关键词开始搜索网络图标");
        hideEmpty();
    }

    private void applyLocalFilter() {
        if (repo == null) {
            return;
        }
        List<IconEntry> source = currentCategory == null
                ? repo.getAll() : repo.getIcons(currentCategory);
        String q = query.trim().toLowerCase(Locale.ROOT);
        List<IconEntry> result;
        if (q.isEmpty()) {
            result = source;
        } else {
            result = new ArrayList<>();
            for (IconEntry entry : source) {
                if (entry.name.toLowerCase(Locale.ROOT).contains(q)
                        || entry.category.toLowerCase(Locale.ROOT).contains(q)) {
                    result.add(entry);
                }
            }
        }
        adapter.setData(result);
        statusView.setVisibility(View.VISIBLE);
        statusView.setText(q.isEmpty()
                ? "本地 " + result.size() + " 个图标"
                : "本地找到 " + result.size() + " 个图标");
        updateEmpty(result.isEmpty(), "没有找到相关图标");
    }

    private void onNetworkQueryChanged(String text) {
        final String q = text == null ? "" : text.trim();
        cancelPendingNetwork();
        final int seq = ++searchSeq;
        netQuery = q;
        netPage = 0;
        netTotal = 0;
        netHasMore = false;
        netLoading = false;
        if (q.isEmpty()) {
            adapter.setData(new ArrayList<IconEntry>());
            statusView.setVisibility(View.VISIBLE);
            statusView.setText(netSearched ? "输入关键词搜索网络图标" : "输入关键词开始搜索网络图标");
            hideEmpty();
            return;
        }
        netSearched = true;
        statusView.setVisibility(View.VISIBLE);
        statusView.setText("正在搜索网络…");
        hideEmpty();
        pendingSearch = new Runnable() {
            @Override
            public void run() {
                pendingSearch = null;
                if (seq != searchSeq) {
                    return;
                }
                requestNetPage(seq, q, 1, false);
            }
        };
        ui.postDelayed(pendingSearch, SEARCH_DEBOUNCE_MS);
    }

    private void cancelPendingNetwork() {
        if (pendingSearch != null) {
            ui.removeCallbacks(pendingSearch);
            pendingSearch = null;
        }
    }

    private void requestNetPage(final int seq, final String q, final int page,
                                final boolean append) {
        if (q == null || q.isEmpty() || netLoading) {
            return;
        }
        netLoading = true;
        statusView.setVisibility(View.VISIBLE);
        statusView.setText(append ? "正在加载更多…" : "正在搜索网络…");
        api.search(q, page, NET_PAGE_SIZE, new IconfontApi.Callback<IconfontApi.SearchResult>() {
            @Override
            public void onSuccess(IconfontApi.SearchResult result) {
                if (seq != searchSeq || isFinishing() || isDestroyed()) {
                    return;
                }
                netLoading = false;
                if (result == null) {
                    netHasMore = false;
                    statusView.setText("没有找到相关图标");
                    return;
                }
                netPage = page;
                netTotal = result.total;
                int before = adapter.getItemCount();
                if (append) {
                    adapter.appendDistinct(result.icons);
                } else {
                    adapter.setData(result.icons);
                }
                int shown = adapter.getItemCount();
                if (shown == 0) {
                    netHasMore = false;
                    statusView.setText("没有找到相关图标");
                    updateEmpty(true, "没有找到相关图标");
                    return;
                }
                netHasMore = result.icons != null && !result.icons.isEmpty()
                        && (!append || shown > before) && shown < result.total;
                if (netHasMore) {
                    statusView.setText("已显示 " + shown + " / " + result.total
                            + " 个，继续上滑加载更多");
                } else {
                    statusView.setText("已全部加载，共 " + shown + " 个图标");
                }
                updateEmpty(false, null);
            }

            @Override
            public void onError(String message) {
                if (seq != searchSeq || isFinishing() || isDestroyed()) {
                    return;
                }
                netLoading = false;
                netHasMore = false;
                String text = append ? "加载更多失败：" + message : "搜索失败：" + message;
                statusView.setText(text);
                if (!append && adapter.getItemCount() == 0) {
                    updateEmpty(true, text);
                }
            }
        });
    }

    private void updateEmpty(boolean empty, String message) {
        if (empty) {
            emptyView.setText(message == null ? "没有找到相关图标" : message);
            emptyView.setVisibility(View.VISIBLE);
            grid.setVisibility(View.GONE);
        } else {
            hideEmpty();
        }
    }

    private void hideEmpty() {
        emptyView.setVisibility(View.GONE);
        grid.setVisibility(View.VISIBLE);
    }

    private void showEmpty(String message) {
        loadingView.setVisibility(View.GONE);
        grid.setVisibility(View.GONE);
        statusView.setVisibility(View.GONE);
        emptyView.setVisibility(View.VISIBLE);
        emptyView.setText(message);
    }

    private void onIconClicked(IconEntry icon) {
        if (icon == null) {
            return;
        }
        if (choiceMode) {
            if (returned || isFinishing()) {
                return;
            }
            File file = IconExporter.cacheSvgForProject(this, icon);
            if (file == null) {
                toast("无法写入 material-icons 目录，未回传");
                return;
            }
            returned = true;
            Intent data = new Intent();
            data.putExtra(EXTRA_ICON_FILE, file.getAbsolutePath());
            setResult(RESULT_OK, data);
            toast("已选择：" + icon.name);
            finish();
            return;
        }
        new MaterialAlertDialogBuilder(this)
                .setItems(R.array.icons_library_action_items,
                        (dialog, which) -> onBrowseAction(icon, which))
                .show();
    }

    private void onBrowseAction(IconEntry icon, int which) {
        if (which == 0) {
            String message = IconExporter.savePngToGallery(this, icon);
            toast(message != null ? message : "保存失败（可能需要存储权限）");
        } else if (which == 1) {
            File file = IconExporter.exportSvg(this, icon);
            toast(file != null ? "已保存：" + file.getAbsolutePath() : "保存失败");
        } else if (which == 2) {
            shareIcon(icon);
        } else if (which == 3) {
            editIcon(icon);
        }
    }

    private void shareIcon(IconEntry icon) {
        File file = IconExporter.exportSvg(this, icon);
        if (file == null) {
            toast("分享失败");
            return;
        }
        try {
            Uri uri = FileProvider.getUriForFile(this, "net.fusionapp.FileProvider", file);
            Intent share = new Intent(Intent.ACTION_SEND);
            share.setType("image/svg+xml");
            share.putExtra(Intent.EXTRA_STREAM, uri);
            share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(share, "分享图标"));
        } catch (Throwable error) {
            toast("分享失败：" + error.getMessage());
        }
    }

    private void editIcon(IconEntry icon) {
        File file = IconExporter.cacheSvg(this, icon);
        if (file == null) {
            toast("无法写入图标文件");
            return;
        }
        try {
            Uri uri = FileProvider.getUriForFile(this, "net.fusionapp.FileProvider", file);
            Intent edit = new Intent(this,
                    net.fusionapp.devutil.design.IconDesignerActivity.class);
            edit.setAction(Intent.ACTION_SEND);
            edit.setType("image/svg+xml");
            edit.putExtra(Intent.EXTRA_STREAM, uri);
            edit.setData(uri);
            edit.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(edit);
        } catch (Throwable error) {
            toast("打开图标设计器失败：" + error.getMessage());
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.icons_library_menu, menu);
        categoryMenuItem = menu.findItem(R.id.action_categories);
        searchMenuItem = menu.findItem(R.id.action_search);
        if (searchMenuItem != null) {
            View actionView = searchMenuItem.getActionView();
            if (actionView instanceof SearchView) {
                searchView = (SearchView) actionView;
                searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
                    @Override
                    public boolean onQueryTextSubmit(String text) {
                        query = text == null ? "" : text.trim();
                        if (currentTab == TAB_NET) {
                            onNetworkQueryChanged(query);
                        } else {
                            applyLocalFilter();
                        }
                        searchView.clearFocus();
                        return true;
                    }

                    @Override
                    public boolean onQueryTextChange(String text) {
                        query = text == null ? "" : text.trim();
                        if (currentTab == TAB_NET) {
                            onNetworkQueryChanged(query);
                        } else {
                            applyLocalFilter();
                        }
                        return true;
                    }
                });
            }
        }
        updateMenuForTab();
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.action_categories) {
            showCategoryDialog();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void showCategoryDialog() {
        if (repo == null || currentTab != TAB_LOCAL) {
            return;
        }
        List<String> cats = repo.getCategories();
        final String[] keys = cats.toArray(new String[0]);
        String[] labels = new String[keys.length + 1];
        labels[0] = getString(R.string.all);
        for (int i = 0; i < keys.length; i++) {
            labels[i + 1] = categoryLabel(keys[i]);
        }
        int checked = 0;
        if (currentCategory != null) {
            for (int i = 0; i < keys.length; i++) {
                if (currentCategory.equals(keys[i])) {
                    checked = i + 1;
                    break;
                }
            }
        }
        new MaterialAlertDialogBuilder(this)
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    currentCategory = which == 0 ? null : keys[which - 1];
                    dialog.dismiss();
                    if (categoryMenuItem != null) {
                        categoryMenuItem.setTitle(which == 0
                                ? getString(R.string.all) : labels[which]);
                    }
                    applyLocalFilter();
                })
                .show();
    }

    private String categoryLabel(String category) {
        for (int i = 0; i < MATERIAL_CATEGORY_KEYS.length; i++) {
            if (MATERIAL_CATEGORY_KEYS[i].equals(category)) {
                String[] names = getResources().getStringArray(
                        R.array.material_icons_library_dir_names);
                if (i < names.length) {
                    return names[i];
                }
            }
        }
        return category;
    }

    @Override
    protected void onDestroy() {
        cancelPendingNetwork();
        ui.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    // ------------------------------------------------------------------ grid

    private final class IconGridAdapter extends RecyclerView.Adapter<IconHolder> {
        private final Context context;
        private List<IconEntry> data = new ArrayList<>();
        private int iconTint;
        private int labelColor;

        IconGridAdapter(Context context) {
            this.context = context;
            iconTint = ContextCompat.getColor(context, R.color.textColorPrimary);
            labelColor = ContextCompat.getColor(context, R.color.textColorSecondary);
        }

        void setData(List<IconEntry> entries) {
            data = entries == null ? new ArrayList<IconEntry>() : new ArrayList<>(entries);
            notifyDataSetChanged();
        }

        void appendDistinct(List<IconEntry> more) {
            if (more == null || more.isEmpty()) {
                return;
            }
            List<IconEntry> merged = new ArrayList<>(data);
            Set<String> seen = new LinkedHashSet<>();
            for (IconEntry entry : data) {
                seen.add(signature(entry));
            }
            int before = merged.size();
            for (IconEntry entry : more) {
                if (seen.add(signature(entry))) {
                    merged.add(entry);
                }
            }
            if (merged.size() > before) {
                data = merged;
                notifyItemRangeInserted(before, merged.size() - before);
            }
        }

        private String signature(IconEntry entry) {
            return entry.category + "|" + entry.name + "|" + entry.getPaths().size()
                    + "|" + entry.viewWidth();
        }

        @Override
        public int getItemCount() {
            return data.size();
        }

        @Override
        public IconHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            CardView card = createCard();
            return (IconHolder) card.getTag();
        }

        @Override
        public void onBindViewHolder(IconHolder holder, int position) {
            final IconEntry entry = data.get(position);
            holder.icon.setIcon(entry);
            holder.icon.setIconColor(iconTint);
            holder.label.setText(entry.name);
            holder.label.setTextColor(labelColor);
            holder.card.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    onIconClicked(entry);
                }
            });
        }

        private CardView createCard() {
            CardView card = new CardView(context);
            StaggeredGridLayoutManager.LayoutParams params =
                    new StaggeredGridLayoutManager.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT);
            params.setMargins(dp(5), dp(5), dp(5), dp(5));
            card.setLayoutParams(params);
            card.setCardElevation(dp(0.5f));
            TypedValue ripple = new TypedValue();
            if (getTheme().resolveAttribute(android.R.attr.selectableItemBackground, ripple, true)) {
                card.setForeground(ContextCompat.getDrawable(IconLibraryActivity.this,
                        ripple.resourceId));
            }

            LinearLayout inner = new LinearLayout(context);
            inner.setOrientation(LinearLayout.VERTICAL);
            inner.setGravity(Gravity.CENTER_HORIZONTAL);
            int pad = getResources().getDimensionPixelSize(R.dimen.view_general_spacing);
            inner.setPadding(pad, pad, pad, pad);

            IconView icon = new IconView(context);
            icon.setLayoutParams(new LinearLayout.LayoutParams(dp(24), dp(24)));
            icon.setIconColor(iconTint);

            TextView label = new TextView(context);
            label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            label.setGravity(Gravity.START);
            label.setTextColor(labelColor);
            LinearLayout.LayoutParams labelLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            labelLp.topMargin = getResources().getDimensionPixelSize(
                    R.dimen.icon_name_padding_top);

            inner.addView(icon);
            inner.addView(label, labelLp);
            card.addView(inner);
            card.setTag(new IconHolder(card, icon, label));
            return card;
        }
    }

    private static final class IconHolder extends RecyclerView.ViewHolder {
        final CardView card;
        final IconView icon;
        final TextView label;

        IconHolder(CardView card, IconView icon, TextView label) {
            super(card);
            this.card = card;
            this.icon = icon;
            this.label = label;
        }
    }
}
