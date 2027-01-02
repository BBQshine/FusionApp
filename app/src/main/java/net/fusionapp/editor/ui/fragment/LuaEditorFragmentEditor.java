package net.fusionapp.editor.ui.fragment;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.ClipData;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.text.TextUtils;
import android.util.Log;
import android.view.KeyEvent;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.SubMenu;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Toast;
import androidx.annotation.Keep;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.view.ContextThemeWrapper;
import androidx.appcompat.view.menu.MenuBuilder;
import androidx.appcompat.view.menu.MenuPopupHelper;
import androidx.appcompat.widget.PopupMenu;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModelProvider;
import androidx.preference.PreferenceManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager.widget.ViewPager;
import com.androlua.LuaDexLoader;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import java.io.File;
import java.io.IOException;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fusionapp.R;
import net.fusionapp.core.g;
import net.fusionapp.core.loader.Loader;
import net.fusionapp.core.ui.indicator.IndicatorController;
import net.fusionapp.core.util.AppUtil;
import net.fusionapp.d.b.n;
import net.fusionapp.devutil.apireader.ClassDetailsActivity;
import net.fusionapp.editor.bean.FileBean;
import net.fusionapp.editor.bean.ModuleConfigBean;
import net.fusionapp.editor.ui.activity.EditorColorActivity;
import net.fusionapp.editor.ui.activity.EditorTabs;
import net.fusionapp.editor.ui.activity.QuickFunctionBarStore;
import net.fusionapp.editor.ui.fragment.LuaEditorFragmentEditor;
import net.fusionapp.g.v;
import net.fusionapp.ui.GeneralActivity;
import net.fusionapp.ui.view.JsonTreeDialog;
import net.fusionapp.ui.view.luaeditor.CodeFormatter;
import net.fusionapp.ui.view.luaeditor.LuaEditor;

/* loaded from: classes2.dex */
public class LuaEditorFragmentEditor extends s {
    private LuaEditor d;

    /* renamed from: e, reason: collision with root package name */
    private net.fusionapp.core.h f2432e;

    /* renamed from: f, reason: collision with root package name */
    private File f2433f;

    /* renamed from: g, reason: collision with root package name */
    private boolean f2434g = true;

    /* renamed from: h, reason: collision with root package name */
    private boolean f2435h = false;

    /* renamed from: i, reason: collision with root package name */
    private final String[] f2436i = {"lua", "json", "aly", "txt", "text", "xml", "log", "js", "html", "php"};

    /* renamed from: j, reason: collision with root package name */
    private List<FileBean> f2437j = new ArrayList();

    /* renamed from: k, reason: collision with root package name */
    private FileBean f2438k;

    private final android.os.Handler mAutoSaveHandler = new android.os.Handler(android.os.Looper.getMainLooper());
    private DrawerLayout mFileTreeDrawer;
    private ProjectFileTreeController mLeftFileTree;
    private ProjectFileTreeController mRightFileTree;
    private ProjectFileTreeDialog mFileTreeDialog;
    private static final int REQUEST_IMPORT_PROJECT_FILES = 0x494D;
    private File mPendingImportFolder;
    private final Runnable mAutoSaveTick = new Runnable() { // from class: net.fusionapp.editor.ui.fragment.LuaEditorFragmentEditor.1
        @Override // java.lang.Runnable
        public void run() {
            autoSaveTick();
        }
    };
    private String mLastSavedText;
    // Leaving the code tab fires onPause/onStop/onDestroy/onDestroyView in a
    // row. The first call persists text, cursor and local history; doing the
    // same work three more times only blocks the UI thread.
    private String mLastPersistedPath;
    private String mLastPersistedText;
    private int mLastPersistedCursor = -1;
    // 文件内容通过 LiveData 异步回到编辑器；光标位置必须等 text 真正
    // 设置完成后再恢复，否则会落在旧内容上并被随后的 setText 重置。
    private int mPendingCursor = -1;
    private net.fusionapp.e.c.a l;
    private net.fusionapp.e.c.b m;
    private net.fusionapp.e.b.b.c n;
    List<Class<?>> o;
    private Map<String, List<String>> importIndex;
    private MenuBuilder p;
    private List<String> q;
    private Map<String, QuickFunctionBarStore.Item> mQuickBarConfigured;
    private final java.util.WeakHashMap<RecyclerView, Integer> mQuickBarBasePadding =
            new java.util.WeakHashMap<>();
    private int mQuickBarGeneration = -1;
    private RecyclerView r;
    private net.lucode.hackware.magicindicator.a s;
    private IndicatorController t;
    private static final int SYMBOL_LOOKUP_MAX_CHARS = 160;

    class a implements net.fusionapp.ui.view.luaeditor.a.a.a.g {
        private List<String> a;
        private int pendingStart;
        private int pendingEnd;
        private boolean pending;

        a() {
        }

        private final Runnable lookup = new Runnable() {
            @Override
            public void run() {
                if (!pending) {
                    return;
                }
                pending = false;
                int start = pendingStart;
                int end = pendingEnd;
                if (end <= start || end - start > SYMBOL_LOOKUP_MAX_CHARS) {
                    clearSymbolLookup();
                    return;
                }
                String selected = LuaEditorFragmentEditor.this.d.getTextRange(start, end);
                if (selected.indexOf('\n') >= 0 || selected.indexOf('\r') >= 0) {
                    clearSymbolLookup();
                    return;
                }
                List<String> c = net.fusionapp.g.n.h().c(selected);
                if (c == null) {
                    clearSymbolLookup();
                    return;
                }
                if (a != null && a.equals(c)) {
                    return;
                }
                boolean changed = removeCurrentSymbolItems();
                a = c;
                if (!c.isEmpty()) {
                    LuaEditorFragmentEditor.this.q.addAll(0, c);
                    changed = true;
                }
                if (changed && LuaEditorFragmentEditor.this.r != null
                        && LuaEditorFragmentEditor.this.r.getAdapter() != null) {
                    LuaEditorFragmentEditor.this.r.getAdapter().notifyDataSetChanged();
                }
            }
        };

        @Override // net.fusionapp.ui.view.luaeditor.a.a.a.g
        public void a(boolean z, int i2, int i3) {
            View view = getView();
            if (view != null) {
                view.removeCallbacks(lookup);
            }
            int start = Math.min(i2, i3);
            int end = Math.max(i2, i3);
            // Long multi-line selections are not importable class names. Scanning a
            // 900-line string in the symbol index creates a huge allocation per lookup
            // and blocks the main thread.
            if (z && end - start <= SYMBOL_LOOKUP_MAX_CHARS) {
                // 拖选择手柄时 SelectionChangeEvent 每帧都会来，查符号/刷新列表放到安静 150ms 后做一次
                pendingStart = start;
                pendingEnd = end;
                pending = true;
                if (view != null) {
                    view.postDelayed(lookup, 150L);
                }
                return;
            }
            pending = false;
            clearSymbolLookup();
        }

        private void clearSymbolLookup() {
            if (removeCurrentSymbolItems()) {
                if (LuaEditorFragmentEditor.this.r != null
                        && LuaEditorFragmentEditor.this.r.getAdapter() != null) {
                    LuaEditorFragmentEditor.this.r.getAdapter().notifyDataSetChanged();
                }
            }
        }

        private boolean removeCurrentSymbolItems() {
            List<String> old = a;
            a = null;
            if (old == null || old.isEmpty()) {
                return false;
            }
            for (String item : old) {
                LuaEditorFragmentEditor.this.q.remove(item);
            }
            return true;
        }
    }

    class b implements MenuItem.OnMenuItemClickListener {
        final /* synthetic */ String d;

        b(String str) {
            this.d = str;
        }

        @Override // android.view.MenuItem.OnMenuItemClickListener
        public boolean onMenuItemClick(MenuItem menuItem) {
            LuaEditorFragmentEditor.this.d.J0(false);
            try {
                AppUtil.copyText(LuaEditorFragmentEditor.this.requireActivity(), "local " + Class.forName(this.d).getSimpleName() + " = luajava.bindClass \"" + this.d + "\"");
                net.fusionapp.g.p.c(LuaEditorFragmentEditor.this.requireActivity(), R.string.prompt_copy_classpath_success);
                return true;
            } catch (ClassNotFoundException e2) {
                e2.printStackTrace();
                return true;
            }
        }
    }

    class c implements MenuItem.OnMenuItemClickListener {
        final /* synthetic */ String d;

        c(String str) {
            this.d = str;
        }

        @Override // android.view.MenuItem.OnMenuItemClickListener
        public boolean onMenuItemClick(MenuItem menuItem) {
            LuaEditorFragmentEditor.this.d.J0(false);
            android.content.Intent intent = new android.content.Intent();
            intent.putExtra("arg_class_path", this.d);
            intent.setClass(LuaEditorFragmentEditor.this.requireActivity(), ClassDetailsActivity.class);
            LuaEditorFragmentEditor.this.requireActivity().startActivity(intent);
            return true;
        }
    }

    class d implements n.d {
        final /* synthetic */ net.fusionapp.d.b.n a;

        class a implements Runnable {
            a() {
            }

            @Override // java.lang.Runnable
            public void run() {
                d.this.a.getDialog().dismiss();
            }
        }

        d(net.fusionapp.d.b.n nVar) {
            this.a = nVar;
        }

        @Override // net.fusionapp.d.b.n.d
        public void a(File file, File file2) {
            if (LuaEditorFragmentEditor.this.f2433f.getAbsolutePath().equals(file.getAbsolutePath())) {
                LuaEditorFragmentEditor.this.f2433f = file2;
            }
            FileBean C = LuaEditorFragmentEditor.this.C(file);
            if (C != null) {
                C.file = file2.getAbsolutePath();
                C.name = LuaEditorFragmentEditor.this.E(file2);
            }
            LuaEditorFragmentEditor.this.l0();
        }

        @Override // net.fusionapp.d.b.n.d
        public void b(List<File> list) {
            int size = LuaEditorFragmentEditor.this.f2437j.size();
            Iterator it2 = LuaEditorFragmentEditor.this.f2437j.iterator();
            while (it2.hasNext()) {
                if (!new File(((FileBean) it2.next()).file).exists()) {
                    it2.remove();
                }
            }
            if (size != LuaEditorFragmentEditor.this.f2437j.size()) {
                LuaEditorFragmentEditor.this.o0();
            }
            LuaEditorFragmentEditor.this.l0();
            Iterator<File> it3 = list.iterator();
            while (it3.hasNext()) {
                it3.next().delete();
            }
        }

        @Override // net.fusionapp.d.b.n.d
        public void c(File file) {
            LuaEditorFragmentEditor.this.q0(file);
            if (this.a.isAdded()) {
                LuaEditorFragmentEditor.this.requireView().postDelayed(new a(), 100L);
            }
            if (LuaEditorFragmentEditor.this.m.a().getValue() != null) {
                LuaEditorFragmentEditor.this.d.setSelection(LuaEditorFragmentEditor.this.m.a().getValue().length() - 3);
            }
        }
    }

    class e implements IndicatorController.OnClickListener {
        e() {
        }

        /* JADX INFO: Access modifiers changed from: private */
        /* renamed from: a, reason: merged with bridge method [inline-methods] */
        public /* synthetic */ void b(FileBean fileBean, DialogInterface dialogInterface, int i2) {
            LuaEditorFragmentEditor.this.p0();
            if (LuaEditorFragmentEditor.this.f2438k == fileBean) {
                LuaEditorFragmentEditor luaEditorFragmentEditor = LuaEditorFragmentEditor.this;
                luaEditorFragmentEditor.f2438k = (FileBean) luaEditorFragmentEditor.f2437j.get(0);
                LuaEditorFragmentEditor.this.q0(new File(LuaEditorFragmentEditor.this.f2438k.file));
            }
            LuaEditorFragmentEditor.this.f2437j.remove(fileBean);
            LuaEditorFragmentEditor.this.l0();
            ((AppCompatActivity) LuaEditorFragmentEditor.this.requireActivity()).getSupportActionBar().setSubtitle(LuaEditorFragmentEditor.this.f2438k.name);
        }

        @Override // net.fusionapp.core.ui.indicator.IndicatorController.OnClickListener
        public void onClick(View view, int i2) {
            if (new File(((FileBean) LuaEditorFragmentEditor.this.f2437j.get(i2)).file).exists()) {
                LuaEditorFragmentEditor.this.u0(i2);
            } else {
                net.fusionapp.g.p.c(LuaEditorFragmentEditor.this.requireActivity(), R.string.message_open_failed);
            }
        }

        @Override // net.fusionapp.core.ui.indicator.IndicatorController.OnClickListener
        public boolean onLongClick(View view, int i2) {
            if (LuaEditorFragmentEditor.this.f2437j.size() == 1) {
                return false;
            }
            final FileBean fileBean = (FileBean) LuaEditorFragmentEditor.this.f2437j.get(i2);
            new MaterialAlertDialogBuilder(LuaEditorFragmentEditor.this.requireActivity()).setTitle((CharSequence) (LuaEditorFragmentEditor.this.requireActivity().getString(R.string.title_close_tab) + " " + fileBean.name)).setPositiveButton(android.R.string.ok, new DialogInterface.OnClickListener() { // from class: net.fusionapp.editor.ui.fragment.d
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i3) {
                    LuaEditorFragmentEditor.e.this.b(fileBean, dialogInterface, i3);
                }
            }).setNegativeButton(net.fusionapp.R.string.cancel, (DialogInterface.OnClickListener) null).show();
            return true;
        }
    }

    private String B(net.fusionapp.ui.e.s sVar) {
        StringBuilder sb = new StringBuilder();
        List d0 = sVar.N().d0();
        int i2 = 0;
        while (i2 < d0.size()) {
            sb.append(String.format("import \"%s\"", (String) d0.get(i2)));
            i2++;
            sb.append(i2 != d0.size() ? "\n" : "");
        }
        return sb.toString();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public FileBean C(File file) {
        FileBean fileBean = null;
        for (FileBean fileBean2 : this.f2437j) {
            if (fileBean2.file.equals(file.getAbsolutePath())) {
                fileBean = fileBean2;
            }
        }
        return fileBean;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public String E(File file) {
        Iterator<FileBean> it2 = this.f2437j.iterator();
        boolean z = false;
        while (it2.hasNext()) {
            if (it2.next().name.equals(file.getName())) {
                z = true;
            }
        }
        if (!z) {
            return file.getName();
        }
        return file.getParentFile().getName() + File.separatorChar + file.getName();
    }

    private void G(File file) {
        FileBean C = C(file);
        if (C != null) {
            if (this.s == null) {
                l0();
            }
            this.f2438k = C;
            this.s.i(this.f2437j.indexOf(C), true);
            Log.d("fa2", "handlePageSelected:" + this.f2437j.indexOf(this.f2438k));
            return;
        }
        FileBean fileBean = new FileBean();
        fileBean.file = this.f2433f.getAbsolutePath();
        fileBean.name = E(this.f2433f);
        this.f2437j.add(fileBean);
        this.f2438k = fileBean;
        if (this.s == null) {
            l0();
            return;
        }
        this.t.k(fileBean.name);
        if (this.f2437j.size() > 1) {
            f().j(true);
        }
        this.s.i(this.f2437j.indexOf(this.f2438k), true);
    }

    private boolean H(String str) {
        try {
            return Class.forName(str) != null;
        } catch (Exception unused) {
            return false;
        }
    }

    private boolean I(File file) {
        return hange.litefileloader.g.a.a(this.f2436i, hange.litefileloader.g.c.b(file.getName()));
    }

    /**
     * The activity-scoped tab list survives recreation but this fragment's
     * selected FileBean field does not. Restore it from the previously selected
     * path / this fragment's initial content path / first valid tab. All callers
     * that need the current tab must use this instead of assuming f2438k != null.
     */
    @Nullable
    private FileBean restoreSelectedFileBean() {
        if (this.f2437j == null || this.f2437j.isEmpty()) {
            this.f2438k = null;
            return null;
        }
        if (this.f2438k != null && this.f2437j.contains(this.f2438k)) {
            return this.f2438k;
        }
        String preferred = null;
        try {
            if (this.l != null && this.l.d() != null) {
                preferred = this.l.d().getValue();
            }
        } catch (Throwable ignored) {
        }
        if ((preferred == null || preferred.isEmpty()) && this.f2433f != null) {
            preferred = this.f2433f.getAbsolutePath();
        }
        if (preferred != null) {
            for (FileBean bean : this.f2437j) {
                if (bean != null && preferred.equals(bean.file)) {
                    this.f2438k = bean;
                    return bean;
                }
            }
        }
        FileBean firstExisting = null;
        FileBean first = null;
        for (FileBean bean : this.f2437j) {
            if (bean == null || bean.file == null || bean.file.isEmpty()) {
                continue;
            }
            if (first == null) {
                first = bean;
            }
            if (firstExisting == null && new File(bean.file).exists()) {
                firstExisting = bean;
            }
        }
        this.f2438k = firstExisting != null ? firstExisting : first;
        return this.f2438k;
    }

    static /* synthetic */ boolean J(Class cls) {
        return (cls.getName().endsWith(".R") || cls.getName().contains("R$")) ? false : true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: K, reason: merged with bridge method [inline-methods] */
    public /* synthetic */ void L(String str, com.chad.library.a.a.b bVar, View view, int i2) {
        String str2 = this.q.get(i2);
        QuickFunctionBarStore.Item configured = this.mQuickBarConfigured == null
                ? null : this.mQuickBarConfigured.get(str2);
        if (configured != null) {
            net.fusionapp.ui.view.luaeditor.QuickFunctionActions.perform(
                    this.d, configured.shortAction, configured.title);
            return;
        }
        if (str2.equals(str)) {
            new MenuPopupHelper(requireActivity(), this.p, view).show();
            return;
        }
        if (!H(str2)) {
            this.d.B0(str2);
            return;
        }
        PopupMenu popupMenu = new PopupMenu(requireActivity(), view);
        popupMenu.getMenu().add(R.string.copy_class_import_code).setOnMenuItemClickListener(new b(str2));
        popupMenu.getMenu().add(R.string.view_api).setOnMenuItemClickListener(new c(str2));
        popupMenu.show();
    }

    /** Long-press listener for the configured group items (not dynamic symbol suggestions). */
    private boolean performQuickBarLongPress(int position) {
        if (this.q == null || position < 0 || position >= this.q.size()
                || this.mQuickBarConfigured == null || this.d == null) {
            return false;
        }
        QuickFunctionBarStore.Item item = this.mQuickBarConfigured.get(this.q.get(position));
        if (item == null) {
            return false;
        }
        net.fusionapp.ui.view.luaeditor.QuickFunctionActions.perform(
                this.d, item.longAction, item.title);
        return true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: M, reason: merged with bridge method [inline-methods] */
    public /* synthetic */ boolean N(ModuleConfigBean.ExampleListBean exampleListBean, MenuItem menuItem) {
        this.d.B0(exampleListBean.content);
        return true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: O, reason: merged with bridge method [inline-methods] */
    public /* synthetic */ void P(net.fusionapp.d.b.n nVar, RecyclerView.Adapter adapter, View view, hange.litefileloader.d dVar, int i2) {
        File b2 = dVar.b();
        if (b2.equals(this.f2433f)) {
            return;
        }
        if (b2.getName().equals(Loader.VIEW_CONFIG_NAME) || b2.getName().equals(Loader.WEB_CONTROL)) {
            net.fusionapp.g.p.g(requireActivity(), R.string.message_file_cannot_be_edited);
        } else {
            if (!I(b2)) {
                net.fusionapp.g.p.c(requireActivity(), R.string.message_file_type_cannot_be_edited);
                return;
            }
            q0(b2);
            net.fusionapp.g.p.d(requireActivity(), requireActivity().getString(R.string.message_luaeditor_file_switch, new Object[]{b2.getName()}));
            nVar.dismiss();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: Q, reason: merged with bridge method [inline-methods] */
    public /* synthetic */ void R(Object obj, net.fusionapp.ui.e.s sVar, ProgressBar progressBar) {
        String[] strArr = (String[]) obj;
        if (strArr.length == 0) {
            sVar.dismiss();
            net.fusionapp.g.p.c(requireActivity(), R.string.message_no_result);
        } else {
            progressBar.setVisibility(8);
            // 分析完成：移除加载进度条外层的自定义卡片，否则会残留一条空白横条占位。
            sVar.clearCustomView();
            sVar.H(R.string.title_analysis_result);
            java.util.Arrays.sort(strArr);
            r0(sVar, strArr);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: S, reason: merged with bridge method [inline-methods] */
    public /* synthetic */ void T(final net.fusionapp.ui.e.s sVar, final ProgressBar progressBar) {
        Object runFunction = null;
        Throwable failure = null;
        try {
            long start = SystemClock.uptimeMillis();
            List<Class<?>> classes = D();
            long loaded = SystemClock.uptimeMillis();
            Map<String, List<String>> index = getImportIndex();
            long indexed = SystemClock.uptimeMillis();
            runFunction = this.f2432e.runFunction("fiximport", this.f2433f.getAbsolutePath(), classes, index);
            long finished = SystemClock.uptimeMillis();
            Log.d("fa2", "import analysis: load=" + (loaded - start) + "ms index=" + (indexed - loaded)
                    + "ms scan=" + (finished - indexed) + "ms classes=" + classes.size());
        } catch (Throwable t) {
            failure = t;
            Log.e("fa2", "import analysis failed", t);
        }
        final Object result = runFunction;
        final Throwable error = failure;
        new Handler(Looper.getMainLooper()).post(new Runnable() { // from class: net.fusionapp.editor.ui.fragment.o
            @Override // java.lang.Runnable
            public final void run() {
                if (!isAdded()) {
                    sVar.dismiss();
                    return;
                }
                if (error != null) {
                    sVar.dismiss();
                    net.fusionapp.g.p.d(requireActivity(), error.getMessage() != null ? error.getMessage() : getString(R.string.prompt_error_result));
                    return;
                }
                if (result instanceof String[]) {
                    LuaEditorFragmentEditor.this.R(result, sVar, progressBar);
                } else {
                    sVar.dismiss();
                    net.fusionapp.g.p.c(requireActivity(), R.string.prompt_error_result);
                }
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: U, reason: merged with bridge method [inline-methods] */
    public /* synthetic */ void V(final net.fusionapp.ui.e.s sVar, final ProgressBar progressBar) {
        T(sVar, progressBar);
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: W, reason: merged with bridge method [inline-methods] */
    public /* synthetic */ void X(ArrayList arrayList, net.fusionapp.ui.e.s sVar, com.chad.library.a.a.b bVar, View view, int i2) {
        F().setSelection(Integer.parseInt(String.valueOf(arrayList.get(i2))));
        sVar.dismiss();
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: Y, reason: merged with bridge method [inline-methods] */
    public /* synthetic */ void Z(String str) {
        if (this.d == null) {
            return;
        }
        if (str != null && !str.equals(this.d.getText().toString())) {
            this.d.setText(str);
        }
        applyPendingCursor();
    }

    private void applyPendingCursor() {
        int pending = this.mPendingCursor;
        if (pending < 0 || this.d == null) {
            return;
        }
        this.mPendingCursor = -1;
        int length = this.d.getText().toString().length();
        final int position = Math.min(pending, length);
        // 立即设置一次，保证即使用户马上退出也能保存正确位置；滚动可靠
        // 性再交给布局刷新后的第二次 setSelection()。
        this.d.setSelection(position);
        final File target = this.f2433f;
        this.d.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (LuaEditorFragmentEditor.this.d == null
                        || LuaEditorFragmentEditor.this.f2433f != target
                        || LuaEditorFragmentEditor.this.d.getSelectionStart() != position) {
                    return;
                }
                // setText() 之后布局可能还没刷新；等布局完成后再定位一次，
                // 否则光标虽然设了，滚动位置不会跟着到上次编辑的区域。
                LuaEditorFragmentEditor.this.d.setSelection(position);
            }
        }, 150L);
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: a0, reason: merged with bridge method [inline-methods] */
    public /* synthetic */ void b0(net.fusionapp.ui.e.s sVar, DialogInterface dialogInterface, int i2) {
        F().insertImportBlock(B(sVar));
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: c0, reason: merged with bridge method [inline-methods] */
    public /* synthetic */ void d0(net.fusionapp.ui.e.s sVar, DialogInterface dialogInterface, int i2) {
        AppUtil.copyText(requireActivity(), B(sVar));
        net.fusionapp.g.p.c(requireActivity(), R.string.message_copy_success);
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: e0, reason: merged with bridge method [inline-methods] */
    public /* synthetic */ void f0(final net.fusionapp.d.b.n nVar) {
        nVar.q().s(new hange.litefileloader.f.g.e() { // from class: net.fusionapp.editor.ui.fragment.i
            @Override // hange.litefileloader.f.g.e
            public final void a(RecyclerView.Adapter adapter, View view, hange.litefileloader.d dVar, int i2) {
                LuaEditorFragmentEditor.this.P(nVar, adapter, view, dVar, i2);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: g0, reason: merged with bridge method [inline-methods] */
    public /* synthetic */ void h0(EditText editText, TextInputEditText textInputEditText, net.fusionapp.ui.e.m mVar, View view) {
        try {
            String replaceAll = F().getText().toString().replaceAll(editText.getText().toString(), textInputEditText.getText().toString());
            int selectionEnd = F().getSelectionEnd();
            F().setText(replaceAll);
            F().setSelection(selectionEnd);
            mVar.dismiss();
            net.fusionapp.g.p.c(requireActivity(), R.string.message_replace_success);
        } catch (Exception e2) {
            ((TextInputLayout) editText.getParent()).setError(e2.toString());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: i0, reason: merged with bridge method [inline-methods] */
    public /* synthetic */ void j0(net.fusionapp.ui.e.m mVar, EditText editText) {
        v.f(requireContext(), mVar.getWindow(), editText);
    }

    @SuppressLint({"RestrictedApi"})
    private void k0() {
        final String string = requireActivity().getString(R.string.title_action);
        this.r = (RecyclerView) requireView().findViewById(R.id.recycler_view);
        LinearLayoutManager linearLayoutManager = new LinearLayoutManager(requireActivity());
        linearLayoutManager.setOrientation(0);
        this.r.setLayoutManager(linearLayoutManager);
        installQuickBarGestureInset(this.r);
        QuickFunctionBarStore.Config quickConfig =
                QuickFunctionBarStore.loadConfig(requireContext());
        QuickFunctionBarStore.Group activeGroup =
                QuickFunctionBarStore.activeGroup(quickConfig);
        this.mQuickBarConfigured = new LinkedHashMap<>();
        this.q = new ArrayList<>();
        if (activeGroup != null) {
            for (QuickFunctionBarStore.Item item : activeGroup.items) {
                if (!this.mQuickBarConfigured.containsKey(item.title)) {
                    this.mQuickBarConfigured.put(item.title, item);
                }
                this.q.add(item.title);
            }
        }
        this.mQuickBarGeneration = QuickFunctionBarStore.generation();
        net.fusionapp.e.b.a.c cVar = new net.fusionapp.e.b.a.c(R.layout.list_item_code_symbol, this.q);
        this.r.setAdapter(cVar);
        cVar.V(new com.chad.library.a.a.f.d() { // from class: net.fusionapp.editor.ui.fragment.n
            @Override // com.chad.library.a.a.f.d
            public final void h(com.chad.library.a.a.b bVar, View view, int i2) {
                LuaEditorFragmentEditor.this.L(string, bVar, view, i2);
            }
        });
        cVar.X(new com.chad.library.a.a.f.f() {
            @Override
            public boolean a(com.chad.library.a.a.b bVar, View view, int i2) {
                return LuaEditorFragmentEditor.this.performQuickBarLongPress(i2);
            }
        });
        net.fusionapp.e.c.a aVar = this.l;
        if (aVar == null || aVar.c() == null || this.l.c().getValue() == null) {
            return;
        }
        LinkedHashMap<String, List<ModuleConfigBean.ExampleListBean>> a2 = net.fusionapp.e.b.b.g.a(requireActivity(), this.l.c().getValue().b().getModules());
        if (a2.size() > 0) {
            this.p = new MenuBuilder(requireActivity());
            for (Map.Entry<String, List<ModuleConfigBean.ExampleListBean>> entry : a2.entrySet()) {
                String key = entry.getKey();
                List<ModuleConfigBean.ExampleListBean> value = entry.getValue();
                SubMenu addSubMenu = this.p.addSubMenu(key);
                for (final ModuleConfigBean.ExampleListBean exampleListBean : value) {
                    addSubMenu.add(exampleListBean.name).setOnMenuItemClickListener(new MenuItem.OnMenuItemClickListener() { // from class: net.fusionapp.editor.ui.fragment.f
                        @Override // android.view.MenuItem.OnMenuItemClickListener
                        public final boolean onMenuItemClick(MenuItem menuItem) {
                            return LuaEditorFragmentEditor.this.N(exampleListBean, menuItem);
                        }
                    });
                }
            }
            cVar.e(0, string);
        }
    }

    /**
     * The code page's bottom background now reaches the physical screen edge.
     * Keep its icons above the gesture handle by giving only this horizontal
     * quick-function strip the bottom navigation inset; its own background
     * still fills the extra padding area below the icons.
     */
    private void installQuickBarGestureInset(final RecyclerView strip) {
        if (strip == null || mQuickBarBasePadding.containsKey(strip)) {
            return;
        }
        final int basePaddingBottom = strip.getPaddingBottom();
        mQuickBarBasePadding.put(strip, basePaddingBottom);
        strip.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override
            public android.view.WindowInsets onApplyWindowInsets(
                    View view, android.view.WindowInsets insets) {
                int bottom = insets.getSystemWindowInsetBottom();
                view.setPadding(view.getPaddingLeft(), view.getPaddingTop(),
                        view.getPaddingRight(), basePaddingBottom + bottom);
                return insets;
            }
        });
        strip.requestApplyInsets();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void l0() {
        String[] strArr = new String[this.f2437j.size()];
        for (int i2 = 0; i2 < this.f2437j.size(); i2++) {
            Log.d("fa2", this.f2437j.get(i2).name);
            strArr[i2] = this.f2437j.get(i2).name;
        }
        this.l.e(strArr);
        net.lucode.hackware.magicindicator.a aVar = new net.lucode.hackware.magicindicator.a(this.t.m);
        this.s = aVar;
        aVar.h(this.f2437j.indexOf(this.f2438k));
        // 文件标签条始终保持展开：即使只有一个文件也显示，且每次进入都恢复完整高度
        if (this.t.m != null) {
            int indicatorHeight = getResources().getDimensionPixelOffset(R.dimen.indicator_height);
            ViewGroup.LayoutParams lp = this.t.m.getLayoutParams();
            if (lp != null && lp.height != indicatorHeight) {
                lp.height = indicatorHeight;
                this.t.m.requestLayout();
            }
        }
    }

    public static LuaEditorFragmentEditor m0(String str, boolean z) {
        return n0(str, z, false);
    }

    public static LuaEditorFragmentEditor n0(String str, boolean z, boolean z2) {
        LuaEditorFragmentEditor luaEditorFragmentEditor = new LuaEditorFragmentEditor();
        if (str == null) {
            return luaEditorFragmentEditor;
        }
        Bundle bundle = new Bundle();
        bundle.putString("content", str);
        bundle.putBoolean("lua_mode", z);
        bundle.putBoolean("lua_debug_mode", z2);
        luaEditorFragmentEditor.setArguments(bundle);
        return luaEditorFragmentEditor;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void o0() {
        FileBean selected = restoreSelectedFileBean();
        if (selected == null || selected.file == null) {
            return;
        }
        if (new File(selected.file).exists()) {
            return;
        }
        u0(0);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void p0() {
        if (this.f2433f != null && Loader.CONFIG_APP.equals(this.f2433f.getName())) {
            // app.json is protected project metadata; never persist editor changes to it.
            return;
        }
        String text = null;
        if (this.d != null) {
            text = this.d.getText().toString();
        }
        String persistedPath = this.f2433f == null ? null : this.f2433f.getAbsolutePath();
        int cursor = this.d == null ? -1 : this.d.getSelectionStart();
        if (persistedPath != null && text != null
                && persistedPath.equals(this.mLastPersistedPath)
                && cursor == this.mLastPersistedCursor
                && text.equals(this.mLastPersistedText)) {
            return;
        }
        if (this.f2434g && text != null && this.f2433f != null && this.n != null && this.m != null) {
            this.n.a(this.f2433f.getAbsolutePath(), this.d.getSelectionStart());
            this.m.a().setValue(text);
            boolean z = this.f2433f.getAbsolutePath().endsWith(".lua") || this.f2433f.getAbsolutePath().endsWith(".aly");
            boolean z2 = PreferenceManager.getDefaultSharedPreferences(requireActivity()).getBoolean("code_auto_cache", false);
            if (z && z2) {
                net.fusionapp.data.b bVar = new net.fusionapp.data.b();
                if (bVar.f(this.f2433f)) {
                    bVar.h(this.f2433f, text);
                    bVar.a();
                }
            }
        }
        if (this.f2433f != null && text != null) {
            writeToFile(this.f2433f, text);
            this.mLastSavedText = text;
            this.mLastPersistedPath = persistedPath;
            this.mLastPersistedText = text;
            this.mLastPersistedCursor = cursor;
        }
    }

    private void r0(final net.fusionapp.ui.e.s sVar, String[] strArr) {
        List<String> b2 = net.fusionapp.data.a.b(strArr);
        sVar.V(-1);
        sVar.Q(b2);
        addImportAnalysisActions(sVar);
        sVar.E(R.string.action_import, new DialogInterface.OnClickListener() { // from class: net.fusionapp.editor.ui.fragment.a
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i2) {
                LuaEditorFragmentEditor.this.b0(sVar, dialogInterface, i2);
            }
        });
        // 使用应用内中文文案，避免系统语言为英文时显示系统自带的 “COPY”。
        sVar.B(R.string.analysis_copy, new DialogInterface.OnClickListener() { // from class: net.fusionapp.editor.ui.fragment.c
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i2) {
                LuaEditorFragmentEditor.this.d0(sVar, dialogInterface, i2);
            }
        });
        sVar.show();
    }

    /** 待导入类列表上方的“全选 / 取消全选”操作行，与列表勾选状态实时同步。 */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private void addImportAnalysisActions(final net.fusionapp.ui.e.s dialog) {
        final net.fusionapp.ui.adapter.b adapter = dialog.N();
        RecyclerView list = dialog.i();
        if (adapter == null || list == null || !(list.getParent() instanceof LinearLayout)) {
            return;
        }
        Context context = requireContext();
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);

        final MaterialButton selectAll = new MaterialButton(new ContextThemeWrapper(
                context, R.style.FusionOverlay_TextButton));
        selectAll.setText(R.string.analysis_select_all);
        selectAll.setAllCaps(false);
        selectAll.setTextSize(14f);
        selectAll.setInsetTop(0);
        selectAll.setInsetBottom(0);
        selectAll.setMinWidth(0);
        selectAll.setMinimumWidth(0);

        final MaterialButton clearAll = new MaterialButton(new ContextThemeWrapper(
                context, R.style.FusionOverlay_TextButton));
        clearAll.setText(R.string.analysis_clear_all);
        clearAll.setAllCaps(false);
        clearAll.setTextSize(14f);
        clearAll.setInsetTop(0);
        clearAll.setInsetBottom(0);
        clearAll.setMinWidth(0);
        clearAll.setMinimumWidth(0);

        LinearLayout.LayoutParams buttonLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        row.addView(selectAll, buttonLp);
        row.addView(clearAll, new LinearLayout.LayoutParams(buttonLp));

        LinearLayout content = (LinearLayout) list.getParent();
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rowLp.bottomMargin = Math.round(4f * context.getResources().getDisplayMetrics().density);
        content.addView(row, content.indexOfChild(list), rowLp);

        final Runnable updateStates = new Runnable() {
            @Override
            public void run() {
                int total = adapter.getItemCount();
                int selected = adapter.d0() == null ? 0 : adapter.d0().size();
                selectAll.setEnabled(selected < total);
                clearAll.setEnabled(selected > 0);
            }
        };
        selectAll.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                List<String> all = new ArrayList<>(adapter.u());
                adapter.m0(all);
                updateStates.run();
            }
        });
        clearAll.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                List<String> remain = new ArrayList<>();
                for (Object item : new ArrayList(adapter.u())) {
                    if (adapter.f0(item)) {
                        remain.add((String) item);
                    }
                }
                adapter.m0(remain);
                updateStates.run();
            }
        });
        // 单项点击由适配器内部直接改勾选集合，不触发数据通知；
        // 在每次绘制前对比选中数量，保证按钮可用态与列表勾选实时一致。
        final ViewTreeObserver.OnPreDrawListener selectionSync =
                new ViewTreeObserver.OnPreDrawListener() {
                    private int lastSelected = -2;

                    @Override
                    public boolean onPreDraw() {
                        int selected = adapter.d0() == null ? 0 : adapter.d0().size();
                        if (selected != lastSelected) {
                            lastSelected = selected;
                            updateStates.run();
                        }
                        return true;
                    }
                };
        list.getViewTreeObserver().addOnPreDrawListener(selectionSync);
        list.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override
            public void onViewAttachedToWindow(View v) {
            }

            @Override
            public void onViewDetachedFromWindow(View v) {
                if (v.getViewTreeObserver().isAlive()) {
                    v.getViewTreeObserver().removeOnPreDrawListener(selectionSync);
                }
            }
        });
        updateStates.run();
    }

    private void s0() {
        if (this.f2433f == null) {
            return;
        }
        String treeMode = PreferenceManager.getDefaultSharedPreferences(requireContext())
                .getString("file_tree_mode", "original");
        if ("left".equals(treeMode)) {
            openFileTreeDrawer(true);
            return;
        }
        if ("right".equals(treeMode)) {
            openFileTreeDrawer(false);
            return;
        }
        File root = projectRootFor(this.f2433f);
        if (root == null) {
            net.fusionapp.g.p.c(requireContext(), R.string.message_open_failed);
            return;
        }
        this.mFileTreeDialog = ProjectFileTreeDialog.newInstance(root, this.f2433f);
        this.mFileTreeDialog.setListener(createProjectTreeListener(0, false));
        this.mFileTreeDialog.show(getParentFragmentManager(), "filelist");
    }

    private File projectRootFor(File file) {
        if (file == null) {
            return null;
        }
        File dir = file.isDirectory() ? file : file.getParentFile();
        File fallback = dir;
        while (dir != null) {
            if (new File(dir, "app.json").isFile()) {
                return dir;
            }
            fallback = dir;
            dir = dir.getParentFile();
        }
        return fallback;
    }

    private void initSideFileTrees(View view) {
        this.mFileTreeDrawer = (DrawerLayout) view.findViewById(R.id.file_tree_drawer);
        if (this.mFileTreeDrawer == null || !this.f2434g) {
            return;
        }
        // Hidden drawers are built lazily on first open. Scanning the project
        // and inflating both tree controllers on every code-tab entry is wasted
        // main-thread work, especially in the default bottom-sheet mode.
    }

    private void openFileTreeDrawer(boolean left) {
        if (this.mFileTreeDrawer == null) {
            return;
        }
        int id = left ? R.id.left_file_tree_panel : R.id.right_file_tree_panel;
        View drawerView = this.mFileTreeDrawer.findViewById(id);
        if (drawerView == null) {
            return;
        }
        if (this.mFileTreeDrawer.isDrawerOpen(drawerView)) {
            this.mFileTreeDrawer.closeDrawer(drawerView);
            return;
        }
        ProjectFileTreeController controller = left ? this.mLeftFileTree : this.mRightFileTree;
        if (controller == null) {
            controller = new ProjectFileTreeController(drawerView,
                    createProjectTreeListener(id, true));
            if (left) {
                this.mLeftFileTree = controller;
            } else {
                this.mRightFileTree = controller;
            }
        }
        File root = projectRootFor(this.f2433f);
        if (root != null && !controller.hasProject()) {
            controller.setProject(root, this.f2433f);
        } else {
            controller.setCurrentFile(this.f2433f);
        }
        this.mFileTreeDrawer.openDrawer(drawerView);
    }

    private void closeProjectTreeSurface(int panelId) {
        if (panelId == 0) {
            if (this.mFileTreeDialog != null) {
                this.mFileTreeDialog.dismissAllowingStateLoss();
                this.mFileTreeDialog = null;
            }
        } else if (this.mFileTreeDrawer != null) {
            View drawerView = this.mFileTreeDrawer.findViewById(panelId);
            if (drawerView != null) {
                this.mFileTreeDrawer.closeDrawer(drawerView);
            }
        }
    }

    private void refreshProjectTreeControllers() {
        if (this.mLeftFileTree != null) {
            this.mLeftFileTree.setCurrentFile(this.f2433f);
        }
        if (this.mRightFileTree != null) {
            this.mRightFileTree.setCurrentFile(this.f2433f);
        }
    }

    private ProjectFileTreeController.Listener createProjectTreeListener(
            final int panelId, final boolean sideDrawer) {
        return new ProjectFileTreeController.Listener() {
            @Override
            public void onFilePicked(File file) {
                if (net.fusionapp.permission.PermissionXml.FILE_NAME.equals(file.getName())) {
                    File manifestRoot = LuaEditorFragmentEditor.this.projectRootFor(file);
                    if (manifestRoot != null && manifestRoot.equals(file.getParentFile())) {
                        closeProjectTreeSurface(panelId);
                        net.fusionapp.editor.ui.activity.PermissionEditorActivity
                                .open(requireActivity(), manifestRoot);
                        return;
                    }
                }
                if (net.fusionapp.editor.ui.activity.ImageViewerActivity.isImageFile(file)) {
                    closeProjectTreeSurface(panelId);
                    net.fusionapp.editor.ui.activity.ImageViewerActivity
                            .open(requireActivity(), file);
                    return;
                }
                if (file.equals(LuaEditorFragmentEditor.this.f2433f)) {
                    closeProjectTreeSurface(panelId);
                    return;
                }
                if (file.getName().equals(Loader.VIEW_CONFIG_NAME)
                        || file.getName().equals(Loader.WEB_CONTROL)
                        || file.getName().equals(Loader.CONFIG_APP)) {
                    net.fusionapp.g.p.g(requireActivity(), R.string.message_file_cannot_be_edited);
                    return;
                }
                if (!I(file)) {
                    net.fusionapp.g.p.c(requireActivity(), R.string.message_file_type_cannot_be_edited);
                    return;
                }
                LuaEditorFragmentEditor.this.q0(file);
                net.fusionapp.g.p.d(requireActivity(), requireActivity().getString(
                        R.string.message_luaeditor_file_switch, new Object[]{file.getName()}));
                refreshProjectTreeControllers();
                closeProjectTreeSurface(panelId);
            }

            @Override
            public void onFileCreated(File file) {
                if (!file.isDirectory()) {
                    LuaEditorFragmentEditor.this.q0(file);
                    closeProjectTreeSurface(panelId);
                }
                refreshProjectTreeControllers();
            }

            @Override
            public void onFileRenamed(File oldFile, File newFile) {
                LuaEditorFragmentEditor.this.onTreeFileRenamed(oldFile, newFile);
                refreshProjectTreeControllers();
                if (LuaEditorFragmentEditor.this.mFileTreeDialog != null) {
                    LuaEditorFragmentEditor.this.mFileTreeDialog
                            .updateCurrentFile(LuaEditorFragmentEditor.this.f2433f);
                }
            }

            @Override
            public void onFilesDeleted(java.util.List<File> files) {
                LuaEditorFragmentEditor.this.onTreeFilesDeleted(files);
                refreshProjectTreeControllers();
                if (LuaEditorFragmentEditor.this.mFileTreeDialog != null) {
                    LuaEditorFragmentEditor.this.mFileTreeDialog
                            .updateCurrentFile(LuaEditorFragmentEditor.this.f2433f);
                }
            }

            @Override
            public void onImportFilesRequested(File directory) {
                LuaEditorFragmentEditor.this.requestImportProjectFiles(directory);
            }

            @Override
            public void onCloseRequested() {
                if (sideDrawer) {
                    closeProjectTreeSurface(panelId);
                }
            }
        };
    }

    /**
     * Folder long press (or ⋮ → 导入文件) opens the system document picker.
     * EXTRA_ALLOW_MULTIPLE keeps single selection possible while also allowing
     * several documents to be imported into the same tree folder at once.
     */
    private void requestImportProjectFiles(File directory) {
        if (directory == null || !directory.isDirectory()) {
            Toast.makeText(requireContext(), "目标文件夹不可用", Toast.LENGTH_SHORT).show();
            return;
        }
        Intent picker = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        picker.addCategory(Intent.CATEGORY_OPENABLE);
        picker.setType("*/*");
        picker.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        picker.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        mPendingImportFolder = directory;
        try {
            startActivityForResult(picker, REQUEST_IMPORT_PROJECT_FILES);
        } catch (Throwable error) {
            mPendingImportFolder = null;
            Toast.makeText(requireContext(), "无法打开文件选择器：" + error.getMessage(),
                    Toast.LENGTH_LONG).show();
        }
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQUEST_IMPORT_PROJECT_FILES) {
            return;
        }
        final File folder = mPendingImportFolder;
        mPendingImportFolder = null;
        if (resultCode != Activity.RESULT_OK || data == null || folder == null
                || !folder.isDirectory()) {
            return;
        }
        LinkedHashSet<Uri> unique = new LinkedHashSet<>();
        ClipData clip = data.getClipData();
        if (clip != null) {
            for (int i = 0; i < clip.getItemCount(); i++) {
                Uri uri = clip.getItemAt(i).getUri();
                if (uri != null) {
                    unique.add(uri);
                }
            }
        }
        Uri single = data.getData();
        if (single != null) {
            unique.add(single);
        }
        if (unique.isEmpty()) {
            Toast.makeText(requireContext(), "未选择文件", Toast.LENGTH_SHORT).show();
            return;
        }
        final ArrayList<Uri> uris = new ArrayList<>(unique);
        final Context appContext = requireContext().getApplicationContext();
        new Thread(new Runnable() {
            @Override
            public void run() {
                final ProjectFileImporter.Result result =
                        ProjectFileImporter.importUris(appContext, folder, uris);
                new Handler(Looper.getMainLooper()).post(new Runnable() {
                    @Override
                    public void run() {
                        if (getContext() == null) {
                            return;
                        }
                        if (!result.imported.isEmpty()) {
                            if (mLeftFileTree != null) {
                                mLeftFileTree.onFilesImported(folder);
                            }
                            if (mRightFileTree != null) {
                                mRightFileTree.onFilesImported(folder);
                            }
                            if (mFileTreeDialog != null) {
                                mFileTreeDialog.onFilesImported(folder);
                            }
                        }
                        String message;
                        if (result.imported.isEmpty()) {
                            message = "导入失败";
                            if (!result.failed.isEmpty()) {
                                message += "：" + TextUtils.join("、", result.failed);
                            }
                        } else {
                            message = "已导入 " + result.imported.size() + " 个文件到 "
                                    + folder.getName();
                            if (result.renamed > 0) {
                                message += "（" + result.renamed + " 个同名文件已自动改名）";
                            }
                            if (!result.failed.isEmpty()) {
                                message += "；" + result.failed.size() + " 个文件导入失败";
                            }
                        }
                        Toast.makeText(getContext(), message,
                                result.failed.isEmpty() ? Toast.LENGTH_SHORT : Toast.LENGTH_LONG)
                                .show();
                    }
                });
            }
        }, "fa-import-files").start();
    }

    private void onTreeFileRenamed(File oldFile, File newFile) {
        String oldPath = oldFile.getAbsolutePath();
        String newPath = newFile.getAbsolutePath();
        if (this.f2433f != null) {
            String current = this.f2433f.getAbsolutePath();
            if (current.equals(oldPath)) {
                this.f2433f = newFile;
                if (this.d != null) {
                    this.d.setFilePath(newPath);
                }
            } else if (current.startsWith(oldPath + File.separator)) {
                this.f2433f = new File(newPath + current.substring(oldPath.length()));
                if (this.d != null) {
                    this.d.setFilePath(this.f2433f.getAbsolutePath());
                }
            }
        }
        for (FileBean bean : this.f2437j) {
            if (bean == null || bean.file == null) {
                continue;
            }
            String path = bean.file;
            if (path.equals(oldPath)) {
                bean.file = newPath;
                bean.name = E(newFile);
            } else if (path.startsWith(oldPath + File.separator)) {
                bean.file = newPath + path.substring(oldPath.length());
                bean.name = E(new File(bean.file));
            }
        }
        l0();
    }

    private void onTreeFilesDeleted(java.util.List<File> files) {
        int oldSize = this.f2437j.size();
        Iterator<FileBean> iterator = this.f2437j.iterator();
        while (iterator.hasNext()) {
            FileBean bean = iterator.next();
            if (bean == null || bean.file == null || !new File(bean.file).exists()) {
                iterator.remove();
            }
        }
        boolean currentMissing = this.f2433f != null && !this.f2433f.exists();
        if (currentMissing) {
            // Never let the next q0()/auto-save write the deleted current file
            // back to disk just before switching to another tab.
            this.f2433f = null;
            this.f2438k = null;
            FileBean next = restoreSelectedFileBean();
            if (next != null && next.file != null) {
                q0(new File(next.file));
            } else if (this.d != null) {
                this.d.setFilePath("");
                this.d.setText("");
            }
        } else if (oldSize != this.f2437j.size()) {
            o0();
        }
        l0();
    }

    private void t0() {
        final net.fusionapp.ui.e.m mVar = new net.fusionapp.ui.e.m(requireActivity());
        mVar.x(R.drawable.ic_baseline_repeat_24);
        mVar.setTitle(R.string.replace_text);
        mVar.I(R.layout.dialog_replace_text);
        mVar.E(android.R.string.ok, null);
        mVar.B(net.fusionapp.R.string.cancel, null);
        mVar.show();
        final EditText editText = (EditText) mVar.findViewById(R.id.original_edit_text);
        final TextInputEditText textInputEditText = (TextInputEditText) mVar.findViewById(R.id.edit_text);
        mVar.h().setOnClickListener(new View.OnClickListener() { // from class: net.fusionapp.editor.ui.fragment.e
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                LuaEditorFragmentEditor.this.h0(editText, textInputEditText, mVar, view);
            }
        });
        editText.post(new Runnable() { // from class: net.fusionapp.editor.ui.fragment.b
            @Override // java.lang.Runnable
            public final void run() {
                LuaEditorFragmentEditor.this.j0(mVar, editText);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void u0(int i2) {
        this.f2438k = this.f2437j.get(i2);
        q0(new File(this.f2438k.file));
    }

    public List<Class<?>> D() {
        if (this.o == null) {
            this.o = net.fusionapp.g.n.h().d(new net.fusionapp.devutil.apireader.d() { // from class: net.fusionapp.editor.ui.fragment.k
                @Override // net.fusionapp.devutil.apireader.d
                public final boolean a(Class cls) {
                    return LuaEditorFragmentEditor.J(cls);
                }
            });
        }
        return this.o;
    }

    private Map<String, List<String>> getImportIndex() {
        Map<String, List<String>> result = this.importIndex;
        if (result != null) {
            return result;
        }
        result = new LinkedHashMap<>();
        for (Class<?> clazz : D()) {
            String name = clazz.getName();
            int sep = Math.max(name.lastIndexOf('.'), name.lastIndexOf('$'));
            if (sep < 0 || sep + 1 >= name.length()) {
                continue;
            }
            String simple = name.substring(sep + 1);
            List<String> list = result.get(simple);
            if (list == null) {
                list = new ArrayList<>();
                result.put(simple, list);
            }
            list.add(name);
        }
        this.importIndex = result;
        return result;
    }

    public LuaEditor F() {
        return this.d;
    }

    @Override // net.fusionapp.editor.ui.fragment.s
    public void g(IndicatorController indicatorController, String[] strArr) {
        this.t = indicatorController;
        indicatorController.setOnClickListener(new e());
        indicatorController.w().onPageSelected(this.f2437j.indexOf(this.f2438k));
    }

    /**
     * File labels currently shown by the top MagicIndicator for the code editor.
     * Used when a cached code tab is shown again: its view is not recreated, so
     * the activity-scoped indicator has to be rebuilt from the live tab list.
     */
    public String[] indicatorTabs() {
        List<FileBean> files = this.f2437j;
        if (files == null || files.isEmpty()) {
            return new String[0];
        }
        String[] titles = new String[files.size()];
        for (int i = 0; i < files.size(); i++) {
            titles[i] = files.get(i).name;
        }
        return titles;
    }

    @Keep
    public LuaDexLoader getLuaDexLoader() {
        return this.f2432e.getLuaDexLoader();
    }

    @Keep
    public net.fusionapp.core.h getLuaSupport() {
        return this.f2432e;
    }

    @Override // net.fusionapp.editor.ui.fragment.s
    public ViewPager getViewPager() {
        return null;
    }

    @Override // net.fusionapp.editor.ui.fragment.s
    public boolean i(int i2, KeyEvent keyEvent) {
        return false;
    }

    @Override // androidx.fragment.app.Fragment
    public void onActivityCreated(@Nullable Bundle bundle) {
        super.onActivityCreated(bundle);
        if (bundle == null || this.d == null || !bundle.containsKey("data_key")) {
            return;
        }
        this.d.setText(bundle.getString("data_key"));
    }

    @Override // androidx.fragment.app.Fragment
    public void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        if (this.f2434g) {
            this.l = (net.fusionapp.e.c.a) new ViewModelProvider(requireActivity()).get(net.fusionapp.e.c.a.class);
        }
        this.n = new net.fusionapp.e.b.b.c(requireActivity());
        setRetainInstance(true);
        setHasOptionsMenu(true);
        if (getArguments() != null) {
            String string = getArguments().getString("content");
            if (string != null) {
                File file = new File(string);
                if (file.exists()) {
                    this.f2433f = file;
                }
            }
            this.f2434g = getArguments().getBoolean("lua_mode", true);
            this.f2435h = getArguments().getBoolean("lua_debug_mode", false);
        }
        if (!this.f2434g || this.f2435h) {
            return;
        }
        if (requireActivity() instanceof net.fusionapp.e.a.a) {
            this.f2432e = ((net.fusionapp.e.a.a) requireActivity()).getLuaSupport();
        }
        if (this.f2432e == null) {
            net.fusionapp.core.h hVar = new net.fusionapp.core.h((AppCompatActivity) requireActivity());
            this.f2432e = hVar;
            hVar.i();
        }
        this.f2432e.d("lua/editor.lua", new Object[0]);
    }

    @Override // androidx.fragment.app.Fragment
    public void onCreateOptionsMenu(@NonNull Menu menu, @NonNull MenuInflater menuInflater) {
        super.onCreateOptionsMenu(menu, menuInflater);
        menuInflater.inflate(R.menu.lua_editor_menu, menu);
        if (!this.f2434g || this.f2435h) {
            for (int i2 = 0; i2 < menu.size(); i2++) {
                MenuItem item = menu.getItem(i2);
                if (item.getItemId() != R.id.edit_group_go && item.getItemId() != R.id.action_done && item.getItemId() != R.id.edit_undo && item.getItemId() != R.id.edit_redo) {
                    item.setVisible(false);
                } else if (item.getItemId() == R.id.edit_group_go) {
                    item.getSubMenu().removeItem(R.id.edit_function);
                }
            }
        }
        MenuItem wordWrapItem = menu.findItem(R.id.action_editor_word_wrap);
        if (wordWrapItem != null) {
            wordWrapItem.setChecked(LuaEditor.isWordWrapEnabled(requireContext()));
        }
        MenuItem jsonItem = menu.findItem(R.id.action_json_visualize);
        if (jsonItem != null) {
            jsonItem.setVisible(this.f2434g && !this.f2435h && isJsonEditorFile());
        }
    }

    @Override
    public void onPrepareOptionsMenu(@NonNull Menu menu) {
        super.onPrepareOptionsMenu(menu);
        MenuItem jsonItem = menu.findItem(R.id.action_json_visualize);
        if (jsonItem != null) {
            jsonItem.setVisible(this.f2434g && !this.f2435h && isJsonEditorFile());
        }
    }

    private boolean isJsonEditorFile() {
        return this.f2433f != null
                && CodeFormatter.isJsonFile(this.f2433f.getAbsolutePath());
    }

    private void showJsonVisualizer() {
        if (!isJsonEditorFile()) {
            Toast.makeText(requireContext(), "当前文件不是 JSON 文件", Toast.LENGTH_SHORT).show();
            return;
        }
        String text = this.d == null ? "" : this.d.getText().toString();
        try {
            new JsonTreeDialog(requireActivity(), this.f2433f.getName(), text).show();
        } catch (Throwable error) {
            String message = error.getMessage();
            Toast.makeText(requireContext(), "JSON 解析失败"
                    + (message == null || message.isEmpty() ? "" : "：" + message),
                    Toast.LENGTH_LONG).show();
        }
    }

    @Override // androidx.fragment.app.Fragment
    public View onCreateView(LayoutInflater layoutInflater, ViewGroup viewGroup, Bundle bundle) {
        return layoutInflater.inflate(R.layout.fragment_lua_editor, viewGroup, false);
    }

    @Override // androidx.fragment.app.Fragment
    public void onDestroy() {
        this.mAutoSaveHandler.removeCallbacks(this.mAutoSaveTick);
        p0();
        super.onDestroy();
    }

    @Override // androidx.fragment.app.Fragment
    public void onDestroyView() {
        this.mAutoSaveHandler.removeCallbacks(this.mAutoSaveTick);
        p0();
        this.mLeftFileTree = null;
        this.mRightFileTree = null;
        this.mFileTreeDrawer = null;
        this.mFileTreeDialog = null;
        super.onDestroyView();
    }

    @Override // androidx.fragment.app.Fragment
    public void onDetach() {
        Log.d("fa2", "onDetach save");
        this.mAutoSaveHandler.removeCallbacks(this.mAutoSaveTick);
        p0();
        super.onDetach();
    }

    @Override // androidx.fragment.app.Fragment
    public boolean onOptionsItemSelected(@NonNull MenuItem menuItem) {
        int itemId = menuItem.getItemId();
        if (itemId == R.id.action_code_cache) {
            Bundle bundle = new Bundle();
            bundle.putString("local_history_name_key", net.fusionapp.data.a.g(this.f2433f.getAbsolutePath()));
            GeneralActivity.u(requireActivity(), 7, bundle);
        } else if (itemId == R.id.action_run) {
            p0();
            FileBean selected = restoreSelectedFileBean();
            if (f() != null && selected != null && selected.file != null) {
                f().i(selected.file);
            }
        } else if (itemId == R.id.edit_undo) {
            F().h1();
        } else if (itemId == R.id.action_replace) {
            t0();
        } else if (itemId == R.id.edit_redo) {
            F().b1();
        } else if (itemId == R.id.edit_format) {
            F().P();
        } else if (itemId == R.id.action_json_visualize) {
            showJsonVisualizer();
        } else if (itemId == R.id.edit_grammar_check) {
            String error;
            try {
                Object result = this.f2432e == null ? null : this.f2432e.runFunction("checkSyntax", F().getText().toString());
                if (result == null) {
                    error = getString(R.string.prompt_error_result);
                } else {
                    error = String.valueOf(result);
                }
            } catch (Throwable t) {
                error = t.getMessage() != null ? t.getMessage() : t.toString();
            }
            if (error == null || error.trim().isEmpty()) {
                net.fusionapp.g.p.c(requireActivity(), R.string.prompt_no_grammatical_errors);
            } else {
                new MaterialAlertDialogBuilder(requireActivity())
                        .setTitle(R.string.edit_grammar_check)
                        .setMessage(error)
                        .setPositiveButton(android.R.string.ok, null)
                        .show();
            }
        } else if (itemId == R.id.edit_import_analysis) {
            p0();
            final net.fusionapp.ui.e.s sVar = new net.fusionapp.ui.e.s(requireActivity());
            final ProgressBar progressBar = new ProgressBar(requireActivity());
            sVar.setView(progressBar);
            sVar.H(R.string.edit_analysis);
            int dimensionPixelOffset = requireActivity().getResources().getDimensionPixelOffset(R.dimen.small_padding);
            LinearLayout.LayoutParams layoutParams = (LinearLayout.LayoutParams) progressBar.getLayoutParams();
            layoutParams.gravity = 1;
            layoutParams.bottomMargin = dimensionPixelOffset * 3;
            layoutParams.topMargin = dimensionPixelOffset;
            sVar.show();
            new Thread(new Runnable() { // from class: net.fusionapp.editor.ui.fragment.j
                @Override // java.lang.Runnable
                public final void run() {
                    LuaEditorFragmentEditor.this.V(sVar, progressBar);
                }
            }).start();
        } else if (itemId == R.id.edit_search) {
            this.d.e1();
        } else if (itemId == R.id.edit_function) {
            Object runFunction = getLuaSupport().runFunction("getStructureList", F().getText().toString());
            if (runFunction instanceof ArrayList) {
                ArrayList arrayList = (ArrayList) runFunction;
                ArrayList arrayList2 = (ArrayList) arrayList.get(0);
                final ArrayList arrayList3 = (ArrayList) arrayList.get(1);
                final net.fusionapp.ui.e.s sVar2 = new net.fusionapp.ui.e.s(requireActivity());
                sVar2.H(R.string.edit_function);
                sVar2.Q(arrayList2);
                sVar2.U(new com.chad.library.a.a.f.d() { // from class: net.fusionapp.editor.ui.fragment.h
                    @Override // com.chad.library.a.a.f.d
                    public final void h(com.chad.library.a.a.b bVar, View view, int i2) {
                        LuaEditorFragmentEditor.this.X(arrayList3, sVar2, bVar, view, i2);
                    }
                });
                sVar2.a();
                sVar2.show();
            }
        } else if (itemId == R.id.edit_jump) {
            F().g1();
        } else if (itemId == R.id.menu_editor_file) {
            s0();
        } else if (itemId == R.id.action_go_apireader) {
            GeneralActivity.t(requireActivity(), 9);
        } else if (itemId == R.id.edit_manual) {
            net.fusionapp.project.e.b(requireActivity(), net.fusionapp.c.e.a.c(requireActivity()).getAbsolutePath(), "luadoc");
        } else if (itemId == R.id.item_logcat) {
            net.fusionapp.project.e.b(requireActivity(), net.fusionapp.c.e.a.c(requireActivity()).getAbsolutePath(), "logcat");
        } else if (itemId == R.id.item_create_module) {
            if (this.f2433f.getAbsolutePath().endsWith(".lua")) {
                GeneralActivity.u(requireContext(), 8, net.fusionapp.editor.ui.fragment.v.b.h.a(this.f2433f.getAbsolutePath()));
            } else {
                net.fusionapp.g.p.c(requireContext(), R.string.message_only_lua_file);
            }
        } else if (itemId == R.id.action_editor_colors) {
            startActivity(new Intent(requireActivity(), EditorColorActivity.class));
        } else if (itemId == R.id.action_editor_word_wrap) {
            if (this.d != null) {
                boolean enabled = !this.d.isWordWrap();
                this.d.setWordWrap(enabled);
                menuItem.setChecked(enabled);
            }
        }
        return super.onOptionsItemSelected(menuItem);
    }

    @Override // androidx.fragment.app.Fragment, net.fusionapp.core.ui.fragment.IFusionPage
    public void onPause() {
        this.mAutoSaveHandler.removeCallbacks(this.mAutoSaveTick);
        p0();
        super.onPause();
    }

    @Override // androidx.fragment.app.Fragment, net.fusionapp.core.ui.fragment.IFusionPage
    public void onResume() {
        super.onResume();
        if (this.r != null
                && this.mQuickBarGeneration != QuickFunctionBarStore.generation()) {
            // Returning from "编辑快捷功能栏": rebuild the strip from the saved
            // content/order while leaving the open editor document untouched.
            k0();
        }
        LuaEditor editor = this.d;
        if (editor != null) {
            editor.refreshColorScheme();
            editor.refreshTypographyFromPreferences();
            // Entering the project code page must focus the editor so its blinking
            // caret is visible (sora hides the caret while unfocused). Post the
            // request instead of stealing focus inside onResume: the document is
            // still being restored/layout is not settled there and synchronous
            // focus+animation could block the editor on some projects.
            editor.requestEditorFocusWhenReady();
        }
        this.mAutoSaveHandler.removeCallbacks(this.mAutoSaveTick);
        this.mAutoSaveHandler.postDelayed(this.mAutoSaveTick, 1500L);
        ArrayList<g.a> b2 = net.fusionapp.core.g.c().b();
        if (b2.isEmpty()) {
            return;
        }
        ArrayList arrayList = new ArrayList();
        Iterator<g.a> it2 = b2.iterator();
        while (it2.hasNext()) {
            g.a next = it2.next();
            if (next.b == 1 && new kotlin.e0.f("attempt to index a nil value \\(global '(.*)'\\)").a(next.a.toString())) {
                Matcher matcher = Pattern.compile("attempt to index a nil value \\(global '(.*)'\\)").matcher(next.a.toString());
                while (matcher.find()) {
                    try {
                        String trim = matcher.group(1).trim();
                        if (!net.fusionapp.g.n.h().c(trim).isEmpty()) {
                            arrayList.addAll(net.fusionapp.g.n.h().c(trim));
                        }
                    } catch (Exception unused) {
                    }
                }
            }
        }
        if (!arrayList.isEmpty()) {
            net.fusionapp.ui.e.s sVar = new net.fusionapp.ui.e.s(requireActivity());
            sVar.setTitle(R.string.title_import_tips);
            r0(sVar, (String[]) arrayList.toArray(new String[0]));
        }
        net.fusionapp.core.g.c().a();
    }

    @Override // androidx.fragment.app.Fragment
    public void onSaveInstanceState(@NonNull Bundle bundle) {
        super.onSaveInstanceState(bundle);
        LuaEditor luaEditor = this.d;
        if (luaEditor == null || TextUtils.isEmpty(luaEditor.getText().toString())) {
            return;
        }
        bundle.putString("data_key", this.d.getText().toString());
    }

    @Override // androidx.fragment.app.Fragment
    public void onStop() {
        FileBean selected = restoreSelectedFileBean();
        if (this.l != null && f() != null && this.f2437j.size() > 1) {
            this.l.a().setValue(this.f2437j);
            if (selected != null && selected.file != null) {
                this.l.f(selected.file);
            }
        }
        Log.d("fa2", "onStop save");
        p0();
        super.onStop();
    }

    @Override // androidx.fragment.app.Fragment
    public void onViewCreated(@NonNull View view, @Nullable Bundle bundle) {
        super.onViewCreated(view, bundle);
        if (this.f2434g) {
            this.m = (net.fusionapp.e.c.b) new ViewModelProvider(this).get(net.fusionapp.e.c.b.class);
        }
        LuaEditor luaEditor = (LuaEditor) view.findViewById(R.id.editor);
        this.d = luaEditor;
        if (this.f2433f != null) {
            this.d.setFilePath(this.f2433f.getAbsolutePath());
        }
        if (this.f2434g && !this.f2435h) {
            luaEditor.setLanguage(net.fusionapp.ui.view.luaeditor.myopicmobile.textwarrior.common.i.E());
        } else if (this.f2435h) {
            luaEditor.setLanguage(net.fusionapp.ui.view.luaeditor.myopicmobile.textwarrior.common.i.E());
        }
        if (f() != null) {
            this.d.W0(f().f());
        }
        k0();
        if (bundle != null && bundle.containsKey("data_key")) {
            this.d.setText(bundle.getString("data_key"));
        }
        if (this.f2434g) {
            List<FileBean> value = this.l.a().getValue();
            if (value != null && value.size() > 1) {
                this.f2437j = value;
            }
            restoreSelectedFileBean();
            this.m.a().observe(getViewLifecycleOwner(), new Observer() { // from class: net.fusionapp.editor.ui.fragment.m
                @Override // androidx.lifecycle.Observer
                public final void onChanged(Object obj) {
                    LuaEditorFragmentEditor.this.Z((String) obj);
                }
            });
        } else {
            File file = this.f2433f;
            if (file != null) {
                q0(file);
            }
        }
        this.d.v(new a());
        this.mLastSavedText = this.d.getText().toString();
        initSideFileTrees(view);
    }

    private void autoSaveTick() {
        try {
            if (isAdded() && this.d != null && this.f2433f != null
                    && !Loader.CONFIG_APP.equals(this.f2433f.getName())) {
                String cur = this.d.getText().toString();
                if (!cur.equals(this.mLastSavedText)) {
                    writeToFile(this.f2433f, cur);
                    this.mLastSavedText = cur;
                    // The periodic save persisted newer text without cursor/
                    // history state; the next lifecycle p0 must still run.
                    this.mLastPersistedText = null;
                }
            }
        } catch (Throwable th) {
            android.util.Log.e("fa2", "autosave tick failed", th);
        }
        this.mAutoSaveHandler.removeCallbacks(this.mAutoSaveTick);
        this.mAutoSaveHandler.postDelayed(this.mAutoSaveTick, 1500L);
    }

    private void writeToFile(File file, String text) {
        try {
            org.apache.commons.io.b.s(file, text);
        } catch (Throwable th) {
            android.util.Log.e("fa2", "autosave write failed: " + file, th);
        }
    }

    public void q0(File file) {
        LuaEditorFragmentEditor live = EditorTabs.resolveCodeTarget(this);
        if (live != null && live != this) {
            // Cached tabs: EditorActivity's nav_code branch still posts q0 on
            // the freshly allocated candidate it passed to u(). show() kept
            // the existing instance alive, so forward the file switch there.
            live.q0(file);
            return;
        }
        if (file != null && Loader.CONFIG_APP.equals(file.getName())) {
            if (getContext() != null) {
                Toast.makeText(requireContext(), R.string.message_file_cannot_be_edited,
                        Toast.LENGTH_SHORT).show();
            }
            return;
        }
        File file2 = this.f2433f;
        if (file2 != null && !file.equals(file2)) {
            p0();
        }
        this.f2433f = file;
        if (this.d != null) {
            this.d.setFilePath(file.getAbsolutePath());
        }
        if (getActivity() != null) {
            getActivity().invalidateOptionsMenu();
        }
        try {
            String q = org.apache.commons.io.b.q(file, Charset.defaultCharset());
            if (this.f2434g) {
                this.mPendingCursor = this.n.b(file.getAbsolutePath());
                this.m.a().setValue(q);
                // 如果观察者已经激活，setValue() 会同步触发 Z() 并应用光标；
                // 如果还在等待 Fragment 进入 STARTED，Z() 会在收到内容后再应用。
                if (this.d != null && q.equals(this.d.getText().toString())) {
                    applyPendingCursor();
                }
            } else {
                this.d.setText(q);
            }
            this.mLastSavedText = q;
            if (f() != null) {
                G(this.f2433f);
                if (this.f2438k != null) {
                    ((AppCompatActivity) requireActivity()).getSupportActionBar().setSubtitle(this.f2438k.name);
                }
            }
        } catch (Exception e2) {
            Log.d("fa2", e2.toString());
            e2.printStackTrace();
            net.fusionapp.g.p.c(requireActivity(), R.string.message_open_failed);
        }
    }
}
