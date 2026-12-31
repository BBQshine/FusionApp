package net.fusionapp.ui;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import androidx.appcompat.widget.Toolbar;
import androidx.fragment.app.Fragment;
import kotlin.z.c.f;
import kotlin.z.c.i;
import net.fusionapp.R;
import net.fusionapp.settings.SettingsToolbarCompat;

/* compiled from: GeneralActivity.kt */
/* loaded from: classes2.dex */
public final class GeneralActivity extends net.fusionapp.a {

    /* renamed from: e, reason: collision with root package name */
    public static final a e = new a(null);
    public ProgressBar d;

    /* compiled from: GeneralActivity.kt */
    public static final class a {
        private a() {
        }

        public final void a(Context context, int i2) {
            i.e(context, "context");
            b(context, i2, null);
        }

        public final void b(Context context, int i2, Bundle bundle) {
            i.e(context, "context");
            Intent intent = new Intent();
            intent.putExtra(b.a(), i2);
            intent.setClass(context, GeneralActivity.class);
            if (bundle != null) {
                intent.putExtras(bundle);
            }
            context.startActivity(intent);
        }

        public /* synthetic */ a(f fVar) {
            this();
        }
    }

    public static final void t(Context context, int i2) {
        e.a(context, i2);
    }

    public static final void u(Context context, int i2, Bundle bundle) {
        e.b(context, i2, bundle);
    }

    @Override // net.fusionapp.a, androidx.appcompat.app.AppCompatActivity, androidx.fragment.app.FragmentActivity, androidx.activity.ComponentActivity, androidx.core.app.ComponentActivity, android.app.Activity
    protected void onCreate(Bundle bundle) {
        int fragmentId = getIntent().getIntExtra(b.a(), -1);
        super.onCreate(bundle);
        setContentView(R.layout.activity_general);
        View findViewById = findViewById(R.id.progressbar);
        i.d(findViewById, "findViewById(R.id.progressbar)");
        this.d = (ProgressBar) findViewById;
        // On recreation the jar's settings fragment (PatchSettingsToolbar) is restored
        // during super.onCreate() before this layout exists, so its toolbar setup is
        // skipped inside SettingsToolbarCompat. Apply it here once the toolbar exists;
        // the restored fragment keeps its saved RecyclerView scroll state.
        if (bundle != null && fragmentId == 4) {
            SettingsToolbarCompat.apply(this,
                    (Toolbar) findViewById(R.id.toolbar), R.string.title_settings);
        }
        Fragment a2 = net.fusionapp.ui.a.a.a(getIntent().getIntExtra(b.a(), -1));
        Intent intent = getIntent();
        i.d(intent, "intent");
        Bundle extras = intent.getExtras();
        if (extras != null && a2 != null) {
            a2.setArguments(extras);
        }
        // On configuration changes (for example switching the theme mode, which is
        // now available from this settings page) FragmentManager already restored
        // the old fragment into the container. Adding a fresh instance on top would
        // leave two overlapping settings lists, so only add when the container is
        // still empty.
        if (a2 != null && getSupportFragmentManager()
                .findFragmentById(R.id.fragment_container_view) == null) {
            getSupportFragmentManager().beginTransaction().add(R.id.fragment_container_view, a2).commit();
        }
    }

    public final ProgressBar s() {
        ProgressBar progressBar = this.d;
        if (progressBar != null) {
            return progressBar;
        }
        i.t("progressBar");
        throw null;
    }
}
