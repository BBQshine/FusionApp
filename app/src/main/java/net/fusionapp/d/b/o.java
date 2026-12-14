package net.fusionapp.d.b;

import android.content.Context;
import android.os.Handler;
import androidx.core.os.HandlerCompat;
import com.androlua.LuaUtil;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import net.fusionapp.d.b.o;

/* compiled from: FilesProcessor.java */
/* loaded from: classes2.dex */
public class o {
    private Handler a;
    private b b;

    /* compiled from: FilesProcessor.java */
    class a extends Thread {
        final /* synthetic */ List d;

        a(List list) {
            this.d = list;
        }

        /* JADX INFO: Access modifiers changed from: private */
        /* renamed from: a, reason: merged with bridge method [inline-methods] */
        public /* synthetic */ void b(List list) {
            if (list.size() == 0) {
                o.this.b.b();
            } else {
                o.this.b.a(list);
            }
        }

        @Override // java.lang.Thread, java.lang.Runnable
        public void run() {
            super.run();
            final List<File> c = o.this.c(this.d);
            o.this.a.post(new Runnable() { // from class: net.fusionapp.d.b.l
                @Override // java.lang.Runnable
                public final void run() {
                    o.a.this.b(c);
                }
            });
        }
    }

    /* compiled from: FilesProcessor.java */
    public interface b {
        void a(List<File> list);

        void b();
    }

    public o(Context context) {
        this.a = HandlerCompat.createAsync(context.getMainLooper());
    }

    public List<File> c(List<File> list) {
        ArrayList arrayList = new ArrayList();
        for (File file : list) {
            if (!(file.isDirectory() ? LuaUtil.rmDir(file) : file.delete())) {
                arrayList.add(file);
            }
        }
        return arrayList;
    }

    public void d(List<File> list) {
        new a(list).start();
    }

    public void e(b bVar) {
        this.b = bVar;
    }
}
