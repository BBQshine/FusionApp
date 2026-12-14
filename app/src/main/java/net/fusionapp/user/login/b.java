package net.fusionapp.user.login;

import androidx.annotation.Nullable;

/* compiled from: LoginFormState.java */
/* loaded from: classes2.dex */
class b {

    @Nullable
    private Integer a;

    @Nullable
    private Integer b;
    private boolean c;

    b(@Nullable Integer num, @Nullable Integer num2) {
        this.a = num;
        this.b = num2;
        this.c = false;
    }

    @Nullable
    Integer a() {
        return this.b;
    }

    @Nullable
    Integer b() {
        return this.a;
    }

    boolean c() {
        return this.c;
    }

    b(boolean z) {
        this.a = null;
        this.b = null;
        this.c = z;
    }
}
