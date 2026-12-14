package com.luajava;

/* loaded from: classes.dex */
public class LuaString implements CharSequence {
    private byte[] a;

    public LuaString(String str) {
        this.a = new byte[0];
        this.a = str.getBytes();
    }

    public LuaString(byte[] bArr) {
        this.a = new byte[0];
        this.a = bArr;
    }

    @Override // java.lang.CharSequence
    public char charAt(int i2) {
        return (char) this.a[i2];
    }

    @Override // java.lang.CharSequence
    public int length() {
        return this.a.length;
    }

    @Override // java.lang.CharSequence
    public CharSequence subSequence(int i2, int i3) {
        return new String(this.a, i2, i3);
    }

    public byte[] toByteArray() {
        return this.a;
    }

    @Override // java.lang.CharSequence
    public String toString() {
        return new String(this.a);
    }
}
