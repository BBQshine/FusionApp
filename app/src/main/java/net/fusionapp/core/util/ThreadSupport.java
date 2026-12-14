package net.fusionapp.core.util;

import android.os.Handler;
import android.os.Looper;
import androidx.annotation.Keep;
import androidx.core.os.HandlerCompat;

@Keep
/* loaded from: classes2.dex */
public class ThreadSupport {
    private final Handler mHandler = HandlerCompat.createAsync(Looper.getMainLooper());
    private Object[] mObjects;
    private a mRunInterface;

    public interface a {
        void a(ThreadSupport threadSupport, Object... objArr);
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: a, reason: merged with bridge method [inline-methods] */
    public /* synthetic */ void b() {
        a aVar = this.mRunInterface;
        if (aVar != null) {
            aVar.a(this, this.mObjects);
        }
    }

    public void call(Runnable runnable) {
        this.mHandler.post(runnable);
    }

    public void run() {
        new Thread(new Runnable() { // from class: net.fusionapp.core.util.a
            @Override // java.lang.Runnable
            public final void run() {
                ThreadSupport.this.b();
            }
        }).start();
    }

    public ThreadSupport setRunnable(a aVar) {
        this.mRunInterface = aVar;
        return this;
    }

    public void start(Object... objArr) {
        this.mObjects = objArr;
        run();
    }
}
