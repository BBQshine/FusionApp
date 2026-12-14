package net.fusionapp.project.i;

/* compiled from: Base64.java */
/* loaded from: classes2.dex */
public class a {
    private static final char[] a = {'A', 'B', 'C', 'D', 'E', 'F', 'G', 'H', 'I', 'J', 'K', 'L', 'M', 'N', 'O', 'P', 'Q', 'R', 'S', 'T', 'U', 'V', 'W', 'X', 'Y', 'Z', 'a', 'b', 'c', 'd', 'e', 'f', 'g', 'h', 'i', 'j', 'k', 'l', 'm', 'n', 'o', 'p', 'q', 'r', 's', 't', 'u', 'v', 'w', 'x', 'y', 'z', '0', '1', '2', '3', '4', '5', '6', '7', '8', '9', '+', '/'};
    private static int[] b = new int[128];

    static {
        int i2 = 0;
        int i3 = 0;
        while (true) {
            int[] iArr = b;
            if (i3 >= iArr.length) {
                break;
            }
            iArr[i3] = -1;
            i3++;
        }
        while (true) {
            char[] cArr = a;
            if (i2 >= cArr.length) {
                return;
            }
            b[cArr[i2]] = i2;
            i2++;
        }
    }

    public static String a(byte[] bArr) {
        return b(bArr, 0, bArr.length);
    }

    public static String b(byte[] bArr, int i2, int i3) {
        int i4 = ((i3 + 2) / 3) * 4;
        char[] cArr = new char[i4];
        int i5 = 0;
        for (int i6 = 0; i6 < i4; i6 += 4) {
            c(bArr, i2 + i5, i3 - i5, cArr, i6);
            i5 += 3;
        }
        return new String(cArr);
    }

    private static void c(byte[] bArr, int i2, int i3, char[] cArr, int i4) {
        byte b2 = bArr[i2];
        char[] cArr2 = a;
        cArr[i4] = cArr2[(b2 >>> 2) & 63];
        if (i3 > 2) {
            byte b3 = bArr[i2 + 1];
            byte b4 = bArr[i2 + 2];
            cArr[i4 + 1] = cArr2[((b2 << 4) & 48) + ((b3 >>> 4) & 15)];
            cArr[i4 + 2] = cArr2[((b3 << 2) & 60) + ((b4 >>> 6) & 3)];
            cArr[i4 + 3] = cArr2[b4 & 63];
            return;
        }
        if (i3 <= 1) {
            cArr[i4 + 1] = cArr2[((b2 << 4) & 48) + 0];
            cArr[i4 + 2] = '=';
            cArr[i4 + 3] = '=';
        } else {
            byte b5 = bArr[i2 + 1];
            cArr[i4 + 1] = cArr2[((b2 << 4) & 48) + ((b5 >>> 4) & 15)];
            cArr[i4 + 2] = cArr2[((b5 << 2) & 60) + 0];
            cArr[i4 + 3] = '=';
        }
    }
}
