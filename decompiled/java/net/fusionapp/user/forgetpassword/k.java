package net.fusionapp.user.forgetpassword;

import android.os.Handler;
import android.os.Looper;
import androidx.core.os.HandlerCompat;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import net.fusionapp.user.forgetpassword.k;

/* compiled from: ForgetViewModel.java */
/* loaded from: classes2.dex */
public class k extends ViewModel {
    private MutableLiveData<i> a = new MutableLiveData<>();
    private MutableLiveData<n> b = new MutableLiveData<>();
    private MutableLiveData<n> c = new MutableLiveData<>();
    private m d;

    /* compiled from: ForgetViewModel.java */
    class a extends Thread {
        Handler d;

        /* renamed from: e, reason: collision with root package name */
        final /* synthetic */ String f2864e;

        /* renamed from: f, reason: collision with root package name */
        final /* synthetic */ String f2865f;

        /* renamed from: g, reason: collision with root package name */
        final /* synthetic */ String f2866g;

        a(String str, String str2, String str3) {
            this.f2864e = str;
            this.f2865f = str2;
            this.f2866g = str3;
        }

        /* JADX INFO: Access modifiers changed from: private */
        /* renamed from: a, reason: merged with bridge method [inline-methods] */
        public /* synthetic */ void b(n nVar) {
            k.this.c().setValue(nVar);
        }

        public Thread c(Handler handler) {
            this.d = handler;
            return this;
        }

        @Override // java.lang.Thread, java.lang.Runnable
        public void run() {
            final n b = k.this.d.b(this.f2864e, this.f2865f, this.f2866g);
            this.d.post(new Runnable() { // from class: net.fusionapp.user.forgetpassword.d
                @Override // java.lang.Runnable
                public final void run() {
                    k.a.this.b(b);
                }
            });
        }
    }

    /* compiled from: ForgetViewModel.java */
    class b extends Thread {
        Handler d;

        /* renamed from: e, reason: collision with root package name */
        final /* synthetic */ String f2868e;

        /* renamed from: f, reason: collision with root package name */
        final /* synthetic */ String f2869f;

        /* renamed from: g, reason: collision with root package name */
        final /* synthetic */ String f2870g;

        b(String str, String str2, String str3) {
            this.f2868e = str;
            this.f2869f = str2;
            this.f2870g = str3;
        }

        /* JADX INFO: Access modifiers changed from: private */
        /* renamed from: a, reason: merged with bridge method [inline-methods] */
        public /* synthetic */ void b(n nVar) {
            k.this.d().setValue(nVar);
        }

        public Thread c(Handler handler) {
            this.d = handler;
            return this;
        }

        @Override // java.lang.Thread, java.lang.Runnable
        public void run() {
            final n c = k.this.d.c(this.f2868e, this.f2869f, this.f2870g);
            this.d.post(new Runnable() { // from class: net.fusionapp.user.forgetpassword.e
                @Override // java.lang.Runnable
                public final void run() {
                    k.b.this.b(c);
                }
            });
        }
    }

    public k(m mVar) {
        this.d = mVar;
    }

    public MutableLiveData<i> b() {
        return this.a;
    }

    public MutableLiveData<n> c() {
        return this.b;
    }

    public MutableLiveData<n> d() {
        return this.c;
    }

    public void e(Looper looper, String str, String str2, String str3) {
        a aVar = new a(str, str2, str3);
        aVar.c(HandlerCompat.createAsync(looper));
        aVar.start();
    }

    public void f(Looper looper, String str, String str2, String str3) {
        b bVar = new b(str, str2, str3);
        bVar.c(HandlerCompat.createAsync(looper));
        bVar.start();
    }
}
