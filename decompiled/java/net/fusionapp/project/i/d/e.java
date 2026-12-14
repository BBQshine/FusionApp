package net.fusionapp.project.i.d;

import java.io.File;
import java.io.RandomAccessFile;
import java.util.LinkedHashMap;
import java.util.Map;

/* compiled from: ZipInput.java */
/* loaded from: classes2.dex */
public class e {
    public String a;
    RandomAccessFile b;
    long c;
    int d = 0;

    /* renamed from: e, reason: collision with root package name */
    Map<String, b> f2671e = new LinkedHashMap();

    /* renamed from: f, reason: collision with root package name */
    a f2672f;

    public e(String str) {
        this.b = null;
        this.a = str;
        RandomAccessFile randomAccessFile = new RandomAccessFile(new File(this.a), "r");
        this.b = randomAccessFile;
        this.c = randomAccessFile.length();
    }

    private void b() {
        try {
            this.b.seek(j(256));
            this.f2672f = a.b(this);
            this.b.seek(r0.f2654g);
            for (int i2 = 0; i2 < this.f2672f.f2652e; i2++) {
                b l = b.l(this);
                this.f2671e.put(l.g(), l);
            }
        } catch (Throwable unused) {
        }
    }

    public static e e(String str) {
        e eVar = new e(str);
        eVar.b();
        return eVar;
    }

    public void a() {
        RandomAccessFile randomAccessFile = this.b;
        if (randomAccessFile != null) {
            try {
                randomAccessFile.close();
            } catch (Throwable unused) {
            }
        }
    }

    public Map<String, b> c() {
        return this.f2671e;
    }

    public long d() {
        return this.b.getFilePointer();
    }

    public byte[] f(int i2) {
        byte[] bArr = new byte[i2];
        for (int i3 = 0; i3 < i2; i3++) {
            bArr[i3] = this.b.readByte();
        }
        return bArr;
    }

    public int g() {
        int i2 = 0;
        for (int i3 = 0; i3 < 4; i3++) {
            i2 |= this.b.readUnsignedByte() << (i3 * 8);
        }
        return i2;
    }

    public short h() {
        short s = 0;
        for (int i2 = 0; i2 < 2; i2++) {
            s = (short) (s | (this.b.readUnsignedByte() << (i2 * 8)));
        }
        return s;
    }

    public String i(int i2) {
        byte[] bArr = new byte[i2];
        for (int i3 = 0; i3 < i2; i3++) {
            bArr[i3] = this.b.readByte();
        }
        return new String(bArr);
    }

    public long j(int i2) {
        long j2 = i2;
        long j3 = this.c;
        if (j2 > j3 || i2 > 65536) {
            throw new IllegalStateException("End of central directory not found in " + this.a);
        }
        int min = (int) Math.min(j3, j2);
        byte[] bArr = new byte[min];
        long j4 = min;
        this.b.seek(this.c - j4);
        this.b.readFully(bArr);
        for (int i3 = min - 22; i3 >= 0; i3--) {
            this.d++;
            if (bArr[i3] == 80 && bArr[i3 + 1] == 75 && bArr[i3 + 2] == 5 && bArr[i3 + 3] == 6) {
                return (this.c - j4) + i3;
            }
        }
        return j(i2 * 2);
    }

    public void k(long j2) {
        this.b.seek(j2);
    }
}
