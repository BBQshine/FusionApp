package net.fusionapp.core.webcore;

import android.app.Activity;
import android.app.ProgressDialog;
import android.content.DialogInterface;
import android.content.res.Resources;
import android.os.Build;
import android.os.Handler;
import android.os.Message;
import android.text.TextUtils;
import android.view.View;
import android.webkit.JsPromptResult;
import android.webkit.JsResult;
import android.webkit.WebView;
import android.widget.EditText;
import androidx.appcompat.app.AlertDialog;
import androidx.coordinatorlayout.widget.CoordinatorLayout;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import net.fusionapp.core.R;

/* compiled from: DefaultUIController.java */
/* loaded from: classes2.dex */
public class r extends net.fusionapp.core.webcore.e {

    /* renamed from: e, reason: collision with root package name */
    private AlertDialog f2303e;

    /* renamed from: f, reason: collision with root package name */
    protected AlertDialog f2304f;

    /* renamed from: j, reason: collision with root package name */
    private Activity f2308j;

    /* renamed from: k, reason: collision with root package name */
    private b1 f2309k;
    private ProgressDialog l;

    /* renamed from: g, reason: collision with root package name */
    private JsPromptResult f2305g = null;

    /* renamed from: h, reason: collision with root package name */
    private JsResult f2306h = null;

    /* renamed from: i, reason: collision with root package name */
    private AlertDialog f2307i = null;
    private Resources m = null;

    /* compiled from: DefaultUIController.java */
    class a implements DialogInterface.OnClickListener {
        a() {
        }

        @Override // android.content.DialogInterface.OnClickListener
        public void onClick(DialogInterface dialogInterface, int i2) {
            r rVar = r.this;
            rVar.q(rVar.f2307i);
            r rVar2 = r.this;
            rVar2.A(rVar2.f2305g);
        }
    }

    /* compiled from: DefaultUIController.java */
    class b implements DialogInterface.OnClickListener {
        b(r rVar) {
        }

        @Override // android.content.DialogInterface.OnClickListener
        public void onClick(DialogInterface dialogInterface, int i2) {
            if (dialogInterface != null) {
                dialogInterface.dismiss();
            }
        }
    }

    /* compiled from: DefaultUIController.java */
    class c implements DialogInterface.OnClickListener {
        final /* synthetic */ Handler.Callback d;

        c(r rVar, Handler.Callback callback) {
            this.d = callback;
        }

        @Override // android.content.DialogInterface.OnClickListener
        public void onClick(DialogInterface dialogInterface, int i2) {
            if (dialogInterface != null) {
                dialogInterface.dismiss();
            }
            Handler.Callback callback = this.d;
            if (callback != null) {
                callback.handleMessage(Message.obtain());
            }
        }
    }

    /* compiled from: DefaultUIController.java */
    class d implements DialogInterface.OnCancelListener {
        final /* synthetic */ Handler.Callback d;

        d(r rVar, Handler.Callback callback) {
            this.d = callback;
        }

        @Override // android.content.DialogInterface.OnCancelListener
        public void onCancel(DialogInterface dialogInterface) {
            dialogInterface.dismiss();
            Handler.Callback callback = this.d;
            if (callback != null) {
                callback.handleMessage(Message.obtain((Handler) null, -1));
            }
        }
    }

    /* compiled from: DefaultUIController.java */
    class e implements DialogInterface.OnClickListener {
        final /* synthetic */ Handler.Callback d;

        e(Handler.Callback callback) {
            this.d = callback;
        }

        @Override // android.content.DialogInterface.OnClickListener
        public void onClick(DialogInterface dialogInterface, int i2) {
            dialogInterface.dismiss();
            n0.c(r.this.c, "which:" + i2);
            if (this.d != null) {
                Message obtain = Message.obtain();
                obtain.what = i2;
                this.d.handleMessage(obtain);
            }
        }
    }

    /* compiled from: DefaultUIController.java */
    class f implements DialogInterface.OnCancelListener {
        f() {
        }

        @Override // android.content.DialogInterface.OnCancelListener
        public void onCancel(DialogInterface dialogInterface) {
            dialogInterface.dismiss();
            r rVar = r.this;
            rVar.A(rVar.f2306h);
        }
    }

    /* compiled from: DefaultUIController.java */
    class g implements DialogInterface.OnClickListener {
        g() {
        }

        @Override // android.content.DialogInterface.OnClickListener
        public void onClick(DialogInterface dialogInterface, int i2) {
            r rVar = r.this;
            rVar.q(rVar.f2304f);
            if (r.this.f2306h != null) {
                r.this.f2306h.confirm();
            }
        }
    }

    /* compiled from: DefaultUIController.java */
    class h implements DialogInterface.OnClickListener {
        h() {
        }

        @Override // android.content.DialogInterface.OnClickListener
        public void onClick(DialogInterface dialogInterface, int i2) {
            r rVar = r.this;
            rVar.q(rVar.f2304f);
            r rVar2 = r.this;
            rVar2.A(rVar2.f2306h);
        }
    }

    /* compiled from: DefaultUIController.java */
    class i implements DialogInterface.OnCancelListener {
        i() {
        }

        @Override // android.content.DialogInterface.OnCancelListener
        public void onCancel(DialogInterface dialogInterface) {
            dialogInterface.dismiss();
            r rVar = r.this;
            rVar.A(rVar.f2305g);
        }
    }

    /* compiled from: DefaultUIController.java */
    class j implements DialogInterface.OnClickListener {
        final /* synthetic */ EditText d;

        j(EditText editText) {
            this.d = editText;
        }

        @Override // android.content.DialogInterface.OnClickListener
        public void onClick(DialogInterface dialogInterface, int i2) {
            r rVar = r.this;
            rVar.q(rVar.f2307i);
            if (r.this.f2305g != null) {
                r.this.f2305g.confirm(this.d.getText().toString());
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void A(JsResult jsResult) {
        if (jsResult != null) {
            jsResult.cancel();
        }
    }

    static /* synthetic */ void v(Handler.Callback callback, View view) {
        if (callback != null) {
            callback.handleMessage(Message.obtain((Handler) null, 1));
        }
    }

    private void w(Handler.Callback callback) {
        Activity activity = this.f2308j;
        if (activity == null || activity.isFinishing()) {
            return;
        }
        if (Build.VERSION.SDK_INT < 17 || !activity.isDestroyed()) {
            new MaterialAlertDialogBuilder(activity).setTitle((CharSequence) this.m.getString(R.string.agentweb_tips)).setMessage((CharSequence) this.m.getString(R.string.agentweb_honeycomblow)).setNegativeButton((CharSequence) this.m.getString(R.string.agentweb_download), (DialogInterface.OnClickListener) new c(this, callback)).setPositiveButton((CharSequence) this.m.getString(R.string.agentweb_cancel), (DialogInterface.OnClickListener) new b(this)).create().show();
        }
    }

    private void x(String str, JsResult jsResult) {
        n0.c(this.c, "activity:" + this.f2308j.hashCode() + "  ");
        Activity activity = this.f2308j;
        if (activity == null || activity.isFinishing()) {
            A(jsResult);
            return;
        }
        if (Build.VERSION.SDK_INT >= 17 && activity.isDestroyed()) {
            A(jsResult);
            return;
        }
        if (this.f2304f == null) {
            this.f2304f = new MaterialAlertDialogBuilder(activity).setMessage((CharSequence) str).setNegativeButton(android.R.string.cancel, (DialogInterface.OnClickListener) new h()).setPositiveButton(android.R.string.ok, (DialogInterface.OnClickListener) new g()).setOnCancelListener((DialogInterface.OnCancelListener) new f()).create();
        }
        this.f2304f.setMessage(str);
        this.f2306h = jsResult;
        this.f2304f.show();
    }

    private void y(String str, String str2, JsPromptResult jsPromptResult) {
        Activity activity = this.f2308j;
        if (activity == null || activity.isFinishing()) {
            jsPromptResult.cancel();
            return;
        }
        if (Build.VERSION.SDK_INT >= 17 && activity.isDestroyed()) {
            jsPromptResult.cancel();
            return;
        }
        if (this.f2307i == null) {
            EditText editText = new EditText(activity);
            editText.setText(str2);
            this.f2307i = new MaterialAlertDialogBuilder(activity).setView((View) editText).setTitle((CharSequence) str).setNegativeButton(android.R.string.cancel, (DialogInterface.OnClickListener) new a()).setPositiveButton(android.R.string.ok, (DialogInterface.OnClickListener) new j(editText)).setOnCancelListener((DialogInterface.OnCancelListener) new i()).create();
        }
        this.f2305g = jsPromptResult;
        this.f2307i.show();
    }

    private void z(String[] strArr, Handler.Callback callback) {
        Activity activity = this.f2308j;
        if (activity == null || activity.isFinishing()) {
            return;
        }
        if (Build.VERSION.SDK_INT < 17 || !activity.isDestroyed()) {
            AlertDialog create = new MaterialAlertDialogBuilder(activity).setSingleChoiceItems((CharSequence[]) strArr, -1, (DialogInterface.OnClickListener) new e(callback)).setOnCancelListener((DialogInterface.OnCancelListener) new d(this, callback)).create();
            this.f2303e = create;
            create.show();
        }
    }

    @Override // net.fusionapp.core.webcore.e
    protected void a(b1 b1Var, Activity activity) {
        this.f2308j = activity;
        this.f2309k = b1Var;
        this.m = activity.getResources();
    }

    @Override // net.fusionapp.core.webcore.e
    public void e() {
        Activity activity = this.f2308j;
        if (activity == null || activity.isFinishing()) {
            return;
        }
        if (Build.VERSION.SDK_INT < 17 || !activity.isDestroyed()) {
            ProgressDialog progressDialog = this.l;
            if (progressDialog != null && progressDialog.isShowing()) {
                this.l.dismiss();
            }
            this.l = null;
        }
    }

    @Override // net.fusionapp.core.webcore.e
    public void f(String str, Handler.Callback callback) {
        w(callback);
    }

    @Override // net.fusionapp.core.webcore.e
    public void g(WebView webView, String str, String str2) {
        new MaterialAlertDialogBuilder(webView.getContext()).setTitle(R.string.title_tips_from_the_web).setMessage((CharSequence) str2).setPositiveButton(android.R.string.ok, (DialogInterface.OnClickListener) null).show();
    }

    @Override // net.fusionapp.core.webcore.e
    public void h(WebView webView, String str, String str2, JsResult jsResult) {
        x(str2, jsResult);
    }

    @Override // net.fusionapp.core.webcore.e
    public void i(WebView webView, String str, String str2, String str3, JsPromptResult jsPromptResult) {
        y(str2, str3, jsPromptResult);
    }

    @Override // net.fusionapp.core.webcore.e
    public void j(String str) {
        Activity activity = this.f2308j;
        if (activity == null || activity.isFinishing()) {
            return;
        }
        if (Build.VERSION.SDK_INT < 17 || !activity.isDestroyed()) {
            if (this.l == null) {
                this.l = new ProgressDialog(activity);
            }
            this.l.setCancelable(false);
            this.l.setCanceledOnTouchOutside(false);
            this.l.setMessage(str);
            this.l.show();
        }
    }

    @Override // net.fusionapp.core.webcore.e
    public void k(WebView webView, int i2, String str, String str2) {
        n0.c(this.c, "mWebParentLayout onMainFrameError:" + this.f2309k);
        b1 b1Var = this.f2309k;
        if (b1Var != null) {
            b1Var.g();
        }
    }

    @Override // net.fusionapp.core.webcore.e
    public void l(WebView webView, String str, final Handler.Callback callback) {
        Activity activity = this.f2308j;
        if (activity == null || activity.isFinishing()) {
            return;
        }
        if (Build.VERSION.SDK_INT < 17 || !activity.isDestroyed()) {
            Snackbar action = Snackbar.make((CoordinatorLayout) activity.findViewById(R.id.coordinator_content), activity.getString(R.string.agentweb_leave_app_and_go_other_page, new Object[]{n.q(str)}), -1).setAction(R.string.web_open, new View.OnClickListener() { // from class: net.fusionapp.core.webcore.b
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    r.v(callback, view);
                }
            });
            n.M(activity, action);
            action.show();
        }
    }

    @Override // net.fusionapp.core.webcore.e
    public void m(String[] strArr, String str, String str2) {
    }

    @Override // net.fusionapp.core.webcore.e
    public void n(WebView webView, String str, String[] strArr, Handler.Callback callback) {
        z(strArr, callback);
    }

    @Override // net.fusionapp.core.webcore.e
    public void o() {
        b1 b1Var = this.f2309k;
        if (b1Var != null) {
            b1Var.d();
        }
    }

    @Override // net.fusionapp.core.webcore.e
    public void p(String str, String str2) {
        if (TextUtils.isEmpty(str2) || !str2.contains("performDownload")) {
            n.L(this.f2308j.getApplicationContext(), str);
        }
    }
}
