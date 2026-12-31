import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.ActionBar;
import androidx.lifecycle.ViewModelProvider;
import androidx.viewpager.widget.ViewPager;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.google.gson.e;

import net.fusionapp.R;
import net.fusionapp.core.config.AppConfig;
import net.fusionapp.core.util.FileUtil;
import net.fusionapp.devutil.design.IconDesignerActivity;
import net.fusionapp.editor.ui.activity.EditorActivity;
import net.fusionapp.editor.ui.activity.PermissionEditorActivity;
import net.fusionapp.editor.ui.fragment.s;
import net.fusionapp.permission.ProjectManifestSync;
import net.fusionapp.project.SigningKeyEntryBinder;
import net.fusionapp.ui.adapter.viewholder.GeneralCheckViewHolder;
import net.fusionapp.ui.f.e.ProjectListRefresh;

import java.io.File;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * Project manifest / app-config tab, restored from the default-package d.class
 * in fusionapp-libs.jar.
 *
 * <p>The previous permission/theme-picker hooks are now direct source: z() opens
 * PermissionEditorActivity, onViewCreated binds SigningKeyEntryBinder, u() syncs
 * AndroidManifest.xml after saving the in-memory config, and v() writes app.json
 * and refreshes the home list when the fragment is destroyed.</p>
 *
 * <p>The original private permission-name catalogue r()/d$e (an unused list of
 * PackageManager permissions) had no callers in the final jar and is omitted.
 * The two listener inner classes d$b..d$d/d$f/d$h and the theme FilenameFilter
 * d$g are anonymous/lambda expressions in this source.</p>
 */
public final class d extends s {

    public static final a r = new a();

    private net.fusionapp.project.g d;
    private EditText e;
    private EditText f;
    private EditText g;
    private EditText h;
    private View i;
    private TextView j;
    private String k;
    private AppConfig l;
    private File m;
    private File n;
    private ImageView p;

    private EditorActivity q() {
        return (EditorActivity) requireActivity();
    }

    private void s() {
        View view = requireView();
        this.e = view.findViewById(R.id.app_name);
        this.f = view.findViewById(R.id.app_package_name);
        this.h = view.findViewById(R.id.app_version_code);
        this.g = view.findViewById(R.id.app_version_name);
        this.i = view.findViewById(R.id.theme_select);
        this.j = view.findViewById(R.id.theme_tvw);
        if (this.i != null) {
            this.i.setOnClickListener(this::A);
        }
        this.y();
        view.findViewById(R.id.permission).setOnClickListener(clicked -> {
            try {
                this.z();
            } catch (Exception error) {
                net.fusionapp.g.p.e(requireContext(), error.toString(), 0);
            }
        });
        this.p = (ImageView) view.findViewById(R.id.icon);
        view.findViewById(R.id.icon_parent).setOnClickListener(clicked -> showIconSourceDialog());
        this.t();
    }

    private void showIconSourceDialog() {
        final net.fusionapp.ui.e.s dialog = new net.fusionapp.ui.e.s(requireActivity());
        dialog.H(R.string.title_from_where);
        dialog.Q(Arrays.asList(
                getString(R.string.title_icon_designer),
                getString(R.string.gallery)));
        dialog.U((adapter, clicked, position) -> {
            dialog.dismiss();
            if (position == 1) {
                net.fusionapp.g.m.b(this, 2, 1);
            } else {
                Intent intent = new Intent();
                intent.setClass(requireContext(), IconDesignerActivity.class);
                startActivityForResult(intent, 3);
            }
        });
        dialog.show();
    }

    private void t() {
        File icon = this.d != null ? this.d.d() : null;
        if (icon != null && icon.exists()) {
            Glide.with(requireActivity())
                    .load(icon)
                    .diskCacheStrategy(DiskCacheStrategy.NONE)
                    .skipMemoryCache(true)
                    .into(Objects.requireNonNull(this.p, "iconImageView"));
            net.fusionapp.g.f.a(requireContext());
        } else {
            Objects.requireNonNull(this.p, "iconImageView")
                    .setImageResource(R.drawable.icon);
        }
    }

    private void u() {
        AppConfig config = Objects.requireNonNull(this.l);
        config.setName(Objects.requireNonNull(this.e).getText().toString());
        config.setPackageName(Objects.requireNonNull(this.f).getText().toString());
        config.setVersionName(Objects.requireNonNull(this.g).getText().toString());
        config.setVersionCode(Integer.parseInt(
                Objects.requireNonNull(this.h).getText().toString()));
        ProjectManifestSync.sync(Objects.requireNonNull(this.d).j(), this.l);
    }

    private void v() {
        if (this.m != null) {
            String json = new e().r(this.l);
            if (json != null) {
                FileUtil.write(this.m, json);
            }
        }
        ProjectListRefresh.refreshHome();
    }

    private void y() {
        Objects.requireNonNull(this.e).setText(Objects.requireNonNull(this.l).getName());
        Objects.requireNonNull(this.f).setText(Objects.requireNonNull(this.l).getPackageName());
        Objects.requireNonNull(this.g).setText(Objects.requireNonNull(this.l).getVersionName());
        Objects.requireNonNull(this.h).setText(
                String.valueOf(Objects.requireNonNull(this.l).getVersionCode()));
        this.k = Objects.requireNonNull(this.l).getTheme();
        Objects.requireNonNull(this.j).setText(removeSuffix(
                this.k, net.fusionapp.e.b.b.d.b));
    }

    private void z() {
        PermissionEditorActivity.openFromProject(requireActivity(), this.d);
    }

    public final void A(View view) {
        File themeDir = Objects.requireNonNull(this.n);
        String extension = net.fusionapp.e.b.b.d.b;
        String[] names = themeDir.list((dir, name) -> name.endsWith(extension));
        String current = Objects.requireNonNull(this.l).getTheme();
        Objects.requireNonNull(names, "names");
        int selected = -1;
        for (int index = 0; index < names.length; index++) {
            if (Objects.equals(names[index], current)) {
                selected = index;
                break;
            }
        }
        final String[] themeNames = names;
        final net.fusionapp.ui.e.s dialog = new net.fusionapp.ui.e.s(requireActivity()) {
            @Override
            public void L(GeneralCheckViewHolder holder, String name) {
                super.L(holder, removeSuffix(name, extension));
            }
        };
        dialog.H(R.string.select_theme);
        dialog.R(net.fusionapp.data.a.b(themeNames), selected);
        dialog.U((adapter, clicked, position) -> {
            String theme = themeNames[position];
            Objects.requireNonNull(this.l).setTheme(theme);
            Objects.requireNonNull(this.j).setText(removeSuffix(theme, extension));
            dialog.dismiss();
        });
        dialog.show();
    }

    @Override
    public ViewPager getViewPager() {
        return null;
    }

    @Override
    public boolean i(int keyCode, KeyEvent event) {
        Objects.requireNonNull(event, "event");
        return false;
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != android.app.Activity.RESULT_OK) {
            return;
        }
        if (data == null) {
            return;
        }
        File source;
        if (requestCode == 2) {
            List<String> selected = net.fusionapp.g.m.d(data);
            String path = Objects.requireNonNull(selected.get(0), "list[0]");
            source = net.fusionapp.c.f.e.h(path);
        } else if (requestCode == 3) {
            String path = IconDesignerActivity.m.a(data);
            if (path == null) {
                return;
            }
            source = net.fusionapp.c.f.e.h(path);
        } else {
            return;
        }
        if (source == null || !source.exists()) {
            return;
        }
        File icon = this.d != null ? this.d.d() : null;
        org.apache.commons.io.b.g(source, icon);
        this.t();
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        net.fusionapp.e.a.a editorContext = this.f();
        Objects.requireNonNull(editorContext).j(false);
        net.fusionapp.e.c.a editorModel = new ViewModelProvider(requireActivity())
                .get(net.fusionapp.e.c.a.class);
        this.d = editorModel.c().getValue();
        setHasOptionsMenu(true);
        this.l = Objects.requireNonNull(this.d).b();
        ActionBar actionBar = q().getSupportActionBar();
        Objects.requireNonNull(actionBar).setSubtitle(R.string.manifest);
    }

    @Override
    public void onCreateOptionsMenu(Menu menu, MenuInflater inflater) {
        Objects.requireNonNull(menu, "menu");
        Objects.requireNonNull(inflater, "inflater");
        super.onCreateOptionsMenu(menu, inflater);
        inflater.inflate(R.menu.editor_manifest_menu, menu);
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        Objects.requireNonNull(inflater, "inflater");
        return inflater.inflate(R.layout.fragment_app_config_editor, container, false);
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        this.v();
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        Objects.requireNonNull(item, "item");
        if (item.getItemId() == R.id.save) {
            this.u();
            net.fusionapp.g.p.c(requireActivity(), R.string.save_success);
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    public void onViewCreated(View view, Bundle savedInstanceState) {
        SigningKeyEntryBinder.bind(this, view, this.d);
        Objects.requireNonNull(view, "view");
        super.onViewCreated(view, savedInstanceState);
        this.s();
    }

    public final void w(File file) {
        if (file != null) {
            this.m = file;
        }
    }

    public final void x(File file) {
        if (file != null) {
            this.n = file;
        }
    }

    /** Kotlin's removeSuffix for the theme-extension display. */
    private static String removeSuffix(String value, String suffix) {
        if (value == null || suffix == null || !value.endsWith(suffix)) {
            return value;
        }
        return value.substring(0, value.length() - suffix.length());
    }

    public static final class a {
        private a() {
        }

        public final d a() {
            return new d();
        }
    }
}
