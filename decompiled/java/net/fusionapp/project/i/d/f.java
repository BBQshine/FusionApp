package net.fusionapp.project.i.d;

import java.io.OutputStream;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Set;

/* compiled from: ZipOutput.java */
/* loaded from: classes2.dex */
public class f {
    OutputStream a;
    int b = 0;
    List<b> c = new LinkedList();
    Set<String> d = new HashSet();

    public f(OutputStream outputStream) {
        this.a = null;
        this.a = outputStream;
    }

    public void a() {
        a aVar = new a();
        aVar.f2654g = b();
        short size = (short) this.c.size();
        aVar.f2652e = size;
        aVar.d = size;
        Iterator<b> it2 = this.c.iterator();
        while (it2.hasNext()) {
            it2.next().o(this);
        }
        aVar.f2653f = b() - aVar.f2654g;
        aVar.f2655h = "";
        aVar.c(this);
        OutputStream outputStream = this.a;
        if (outputStream != null) {
            try {
                outputStream.close();
            } catch (Throwable unused) {
            }
        }
    }

    public int b() {
        return this.b;
    }

    public void c(b bVar) {
        String g2 = bVar.g();
        if (this.d.contains(g2)) {
            return;
        }
        bVar.p(this);
        this.c.add(bVar);
        this.d.add(g2);
    }

    public void d(byte[] bArr) {
        this.a.write(bArr);
        this.b += bArr.length;
    }

    public void e(byte[] bArr, int i2, int i3) {
        this.a.write(bArr, i2, i3);
        this.b += i3;
    }

    public void f(int i2) {
        byte[] bArr = new byte[4];
        for (int i3 = 0; i3 < 4; i3++) {
            bArr[i3] = (byte) (i2 & 255);
            i2 >>= 8;
        }
        this.a.write(bArr);
        this.b += 4;
    }

    public void g(short s) {
        byte[] bArr = new byte[2];
        for (int i2 = 0; i2 < 2; i2++) {
            bArr[i2] = (byte) (s & 255);
            s = (short) (s >> 8);
        }
        this.a.write(bArr);
        this.b += 2;
    }

    public void h(String str) {
        byte[] bytes = str.getBytes();
        this.a.write(bytes);
        this.b += bytes.length;
    }
}
