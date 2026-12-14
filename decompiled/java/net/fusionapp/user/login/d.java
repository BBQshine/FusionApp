package net.fusionapp.user.login;

import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import androidx.core.os.HandlerCompat;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import net.fusionapp.R;
import net.fusionapp.user.data.e;
import net.fusionapp.user.login.d;

/* compiled from: LoginViewModel.java */
/* loaded from: classes2.dex */
public class d extends ViewModel {
    private MutableLiveData<b> a = new MutableLiveData<>();
    private MutableLiveData<c> b = new MutableLiveData<>();
    private net.fusionapp.user.data.c c;

    /* compiled from: LoginViewModel.java */
    class a extends Thread {
        final /* synthetic */ String d;

        /* renamed from: e, reason: collision with root package name */
        final /* synthetic */ String f2879e;

        /* renamed from: f, reason: collision with root package name */
        final /* synthetic */ Handler f2880f;

        a(String str, String str2, Handler handler) {
            this.d = str;
            this.f2879e = str2;
            this.f2880f = handler;
        }

        /* JADX INFO: Access modifiers changed from: private */
        /* renamed from: a, reason: merged with bridge method [inline-methods] */
        public /* synthetic */ void b(net.fusionapp.user.data.e eVar) {
            if (!(eVar instanceof e.c)) {
                d.this.b.setValue(new c(eVar.toString()));
                return;
            }
            net.fusionapp.user.data.model.b bVar = (net.fusionapp.user.data.model.b) ((e.c) eVar).a();
            if (bVar != null) {
                d.this.b.setValue(new c(bVar));
            } else {
                d.this.b.setValue(new c("not token."));
            }
        }

        public Thread c(Handler handler) {
            return this;
        }

        @Override // java.lang.Thread, java.lang.Runnable
        public void run() {
            final net.fusionapp.user.data.e<?> d = d.this.c.d(this.d, this.f2879e);
            this.f2880f.post(new Runnable() { // from class: net.fusionapp.user.login.a
                @Override // java.lang.Runnable
                public final void run() {
                    d.a.this.b(d);
                }
            });
            super.run();
        }
    }

    d(net.fusionapp.user.data.c cVar) {
        this.c = cVar;
    }

    private boolean e(String str) {
        if (TextUtils.isEmpty(str)) {
            return false;
        }
        return str.contains("@") ? net.fusionapp.f.b.d.c(str) : net.fusionapp.f.b.d.e(str);
    }

    LiveData<b> c() {
        return this.a;
    }

    LiveData<c> d() {
        return this.b;
    }

    public void f(Looper looper, String str, String str2) {
        Handler createAsync = HandlerCompat.createAsync(looper);
        a aVar = new a(str, str2, createAsync);
        aVar.c(createAsync);
        aVar.start();
    }

    public void g(String str, String str2) {
        if (!TextUtils.isEmpty(str) && !e(str)) {
            this.a.setValue(new b(Integer.valueOf(R.string.invalid_username), null));
        } else if (TextUtils.isEmpty(str2) || net.fusionapp.f.b.d.d(str2)) {
            this.a.setValue(new b(true));
        } else {
            this.a.setValue(new b(null, Integer.valueOf(R.string.invalid_password)));
        }
    }
}
