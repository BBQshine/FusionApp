package net.fusionapp.user.data.model;

import kotlin.z.c.i;

/* compiled from: UserInfo.kt */
/* loaded from: classes2.dex */
public final class b {
    private final int a;
    private final a b;

    public final a a() {
        return this.b;
    }

    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof b)) {
            return false;
        }
        b bVar = (b) obj;
        return this.a == bVar.a && i.a(this.b, bVar.b);
    }

    public int hashCode() {
        int i2 = this.a * 31;
        a aVar = this.b;
        return i2 + (aVar != null ? aVar.hashCode() : 0);
    }

    public String toString() {
        return "UserInfo(status=" + this.a + ", data=" + this.b + ")";
    }
}
