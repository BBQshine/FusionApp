package net.fusionapp.ui.view.luaeditor.myopicmobile.textwarrior.common;

/* compiled from: LinearSearchStrategy.java */
/* loaded from: classes2.dex */
public class l {
    private int a = 0;

    protected boolean a(f fVar, String str, int i2, boolean z) {
        if (fVar.e() - i2 < str.length()) {
            return false;
        }
        for (int i3 = 0; i3 < str.length(); i3++) {
            if (z && str.charAt(i3) != fVar.charAt(i3 + i2)) {
                return false;
            }
            if (!z && Character.toLowerCase(str.charAt(i3)) != Character.toLowerCase(fVar.charAt(i3 + i2))) {
                return false;
            }
        }
        return true;
    }

    /* JADX WARN: Code restructure failed: missing block: B:19:0x004e, code lost:
    
        return r6;
     */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    public int b(net.fusionapp.ui.view.luaeditor.myopicmobile.textwarrior.common.f r4, java.lang.String r5, int r6, int r7, boolean r8, boolean r9) {
        /*
            r3 = this;
            int r0 = r5.length()
            r1 = -1
            if (r0 != 0) goto L8
            return r1
        L8:
            if (r6 >= 0) goto L10
            java.lang.String r6 = "TextBuffer.find: Invalid start position"
            net.fusionapp.ui.view.luaeditor.myopicmobile.textwarrior.common.TextWarriorException.b(r6)
            r6 = 0
        L10:
            int r0 = r4.e()
            if (r7 <= r0) goto L1f
            java.lang.String r7 = "TextBuffer.find: Invalid end position"
            net.fusionapp.ui.view.luaeditor.myopicmobile.textwarrior.common.TextWarriorException.b(r7)
            int r7 = r4.e()
        L1f:
            int r0 = r4.e()
            int r2 = r5.length()
            int r0 = r0 - r2
            int r0 = r0 + 1
            int r7 = java.lang.Math.min(r7, r0)
        L2e:
            if (r6 >= r7) goto L4c
            boolean r0 = r3.a(r4, r5, r6, r8)
            if (r0 == 0) goto L43
            if (r9 == 0) goto L4c
            int r0 = r5.length()
            boolean r0 = r3.c(r4, r6, r0)
            if (r0 == 0) goto L43
            goto L4c
        L43:
            int r6 = r6 + 1
            int r0 = r3.a
            int r0 = r0 + 1
            r3.a = r0
            goto L2e
        L4c:
            if (r6 >= r7) goto L4f
            return r6
        L4f:
            return r1
        */
        throw new UnsupportedOperationException("Method not decompiled: net.fusionapp.ui.view.luaeditor.myopicmobile.textwarrior.common.l.b(net.fusionapp.ui.view.luaeditor.myopicmobile.textwarrior.common.f, java.lang.String, int, int, boolean, boolean):int");
    }

    protected boolean c(f fVar, int i2, int i3) {
        h d = k.d();
        boolean y = i2 == 0 ? true : d.y(fVar.charAt(i2 - 1));
        int i4 = i2 + i3;
        return y && (i4 == fVar.e() ? true : d.y(fVar.charAt(i4)));
    }
}
