package net.fusionapp.c;

import java.util.ArrayList;
import java.util.Iterator;

/* compiled from: ClassModel.kt */
/* loaded from: classes2.dex */
public final class a<T> {
    private T a;
    private ArrayList<InterfaceC0119a<T>> b = new ArrayList<>();

    /* compiled from: ClassModel.kt */
    /* renamed from: net.fusionapp.c.a$a, reason: collision with other inner class name */
    public interface InterfaceC0119a<T> {
        void onChanged(T t);
    }

    public final T a() {
        return this.a;
    }

    public final void b(InterfaceC0119a<T> interfaceC0119a) {
        this.b.add(interfaceC0119a);
    }

    public final void c(T t) {
        this.a = t;
        if (t == null || this.b.size() <= 0) {
            return;
        }
        Iterator<T> it2 = this.b.iterator();
        while (it2.hasNext()) {
            InterfaceC0119a interfaceC0119a = (InterfaceC0119a) it2.next();
            if (interfaceC0119a != null) {
                interfaceC0119a.onChanged(t);
            }
        }
    }
}
