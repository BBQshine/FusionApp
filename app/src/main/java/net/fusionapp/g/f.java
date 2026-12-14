package net.fusionapp.g;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import com.bumptech.glide.Glide;

/* compiled from: CacheUtils.java */
/* loaded from: classes2.dex */
public class f {

    /* compiled from: CacheUtils.java */
    static class a extends Thread {
        final /* synthetic */ Context d;

        a(Context context) {
            this.d = context;
        }

        @Override // java.lang.Thread, java.lang.Runnable
        public void run() {
            super.run();
            final Context context = this.d;
            // Glide 要求 clearDiskCache() 在后台线程、clearMemory() 在主线程调用。
            Glide.get(context).clearDiskCache();
            new Handler(Looper.getMainLooper()).post(new Runnable() {
                @Override
                public void run() {
                    Glide.get(context).clearMemory();
                }
            });
        }
    }

    public static void a(Context context) {
        new a(context).start();
    }
}
