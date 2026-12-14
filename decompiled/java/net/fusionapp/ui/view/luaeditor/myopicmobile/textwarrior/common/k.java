package net.fusionapp.ui.view.luaeditor.myopicmobile.textwarrior.common;

import android.graphics.Rect;
import com.androlua.LuaLexer;
import com.androlua.LuaTokenTypes;
import java.util.ArrayList;
import java.util.List;

/* compiled from: Lexer.java */
/* loaded from: classes2.dex */
public class k {
    private static h d = j.E();

    /* renamed from: e, reason: collision with root package name */
    private static ArrayList<Rect> f2827e = new ArrayList<>();
    b a;
    private f b;
    private c c = null;

    /* compiled from: Lexer.java */
    static /* synthetic */ class a {
        static final /* synthetic */ int[] a;

        static {
            int[] iArr = new int[LuaTokenTypes.values().length];
            a = iArr;
            try {
                iArr[LuaTokenTypes.TRUE.ordinal()] = 1;
            } catch (NoSuchFieldError unused) {
            }
            try {
                a[LuaTokenTypes.FALSE.ordinal()] = 2;
            } catch (NoSuchFieldError unused2) {
            }
            try {
                a[LuaTokenTypes.DO.ordinal()] = 3;
            } catch (NoSuchFieldError unused3) {
            }
            try {
                a[LuaTokenTypes.FUNCTION.ordinal()] = 4;
            } catch (NoSuchFieldError unused4) {
            }
            try {
                a[LuaTokenTypes.NOT.ordinal()] = 5;
            } catch (NoSuchFieldError unused5) {
            }
            try {
                a[LuaTokenTypes.AND.ordinal()] = 6;
            } catch (NoSuchFieldError unused6) {
            }
            try {
                a[LuaTokenTypes.OR.ordinal()] = 7;
            } catch (NoSuchFieldError unused7) {
            }
            try {
                a[LuaTokenTypes.IF.ordinal()] = 8;
            } catch (NoSuchFieldError unused8) {
            }
            try {
                a[LuaTokenTypes.THEN.ordinal()] = 9;
            } catch (NoSuchFieldError unused9) {
            }
            try {
                a[LuaTokenTypes.ELSEIF.ordinal()] = 10;
            } catch (NoSuchFieldError unused10) {
            }
            try {
                a[LuaTokenTypes.ELSE.ordinal()] = 11;
            } catch (NoSuchFieldError unused11) {
            }
            try {
                a[LuaTokenTypes.WHILE.ordinal()] = 12;
            } catch (NoSuchFieldError unused12) {
            }
            try {
                a[LuaTokenTypes.FOR.ordinal()] = 13;
            } catch (NoSuchFieldError unused13) {
            }
            try {
                a[LuaTokenTypes.IN.ordinal()] = 14;
            } catch (NoSuchFieldError unused14) {
            }
            try {
                a[LuaTokenTypes.RETURN.ordinal()] = 15;
            } catch (NoSuchFieldError unused15) {
            }
            try {
                a[LuaTokenTypes.BREAK.ordinal()] = 16;
            } catch (NoSuchFieldError unused16) {
            }
            try {
                a[LuaTokenTypes.LOCAL.ordinal()] = 17;
            } catch (NoSuchFieldError unused17) {
            }
            try {
                a[LuaTokenTypes.REPEAT.ordinal()] = 18;
            } catch (NoSuchFieldError unused18) {
            }
            try {
                a[LuaTokenTypes.UNTIL.ordinal()] = 19;
            } catch (NoSuchFieldError unused19) {
            }
            try {
                a[LuaTokenTypes.END.ordinal()] = 20;
            } catch (NoSuchFieldError unused20) {
            }
            try {
                a[LuaTokenTypes.NIL.ordinal()] = 21;
            } catch (NoSuchFieldError unused21) {
            }
            try {
                a[LuaTokenTypes.SWITCH.ordinal()] = 22;
            } catch (NoSuchFieldError unused22) {
            }
            try {
                a[LuaTokenTypes.CASE.ordinal()] = 23;
            } catch (NoSuchFieldError unused23) {
            }
            try {
                a[LuaTokenTypes.DEFAULT.ordinal()] = 24;
            } catch (NoSuchFieldError unused24) {
            }
            try {
                a[LuaTokenTypes.CONTINUE.ordinal()] = 25;
            } catch (NoSuchFieldError unused25) {
            }
            try {
                a[LuaTokenTypes.GOTO.ordinal()] = 26;
            } catch (NoSuchFieldError unused26) {
            }
            try {
                a[LuaTokenTypes.LAMBDA.ordinal()] = 27;
            } catch (NoSuchFieldError unused27) {
            }
            try {
                a[LuaTokenTypes.DEFER.ordinal()] = 28;
            } catch (NoSuchFieldError unused28) {
            }
            try {
                a[LuaTokenTypes.WHEN.ordinal()] = 29;
            } catch (NoSuchFieldError unused29) {
            }
            try {
                a[LuaTokenTypes.LCURLY.ordinal()] = 30;
            } catch (NoSuchFieldError unused30) {
            }
            try {
                a[LuaTokenTypes.RCURLY.ordinal()] = 31;
            } catch (NoSuchFieldError unused31) {
            }
            try {
                a[LuaTokenTypes.LPAREN.ordinal()] = 32;
            } catch (NoSuchFieldError unused32) {
            }
            try {
                a[LuaTokenTypes.RPAREN.ordinal()] = 33;
            } catch (NoSuchFieldError unused33) {
            }
            try {
                a[LuaTokenTypes.LBRACK.ordinal()] = 34;
            } catch (NoSuchFieldError unused34) {
            }
            try {
                a[LuaTokenTypes.RBRACK.ordinal()] = 35;
            } catch (NoSuchFieldError unused35) {
            }
            try {
                a[LuaTokenTypes.COMMA.ordinal()] = 36;
            } catch (NoSuchFieldError unused36) {
            }
            try {
                a[LuaTokenTypes.DOT.ordinal()] = 37;
            } catch (NoSuchFieldError unused37) {
            }
            try {
                a[LuaTokenTypes.STRING.ordinal()] = 38;
            } catch (NoSuchFieldError unused38) {
            }
            try {
                a[LuaTokenTypes.LONG_STRING.ordinal()] = 39;
            } catch (NoSuchFieldError unused39) {
            }
            try {
                a[LuaTokenTypes.NAME.ordinal()] = 40;
            } catch (NoSuchFieldError unused40) {
            }
            try {
                a[LuaTokenTypes.SHORT_COMMENT.ordinal()] = 41;
            } catch (NoSuchFieldError unused41) {
            }
            try {
                a[LuaTokenTypes.BLOCK_COMMENT.ordinal()] = 42;
            } catch (NoSuchFieldError unused42) {
            }
            try {
                a[LuaTokenTypes.DOC_COMMENT.ordinal()] = 43;
            } catch (NoSuchFieldError unused43) {
            }
            try {
                a[LuaTokenTypes.NUMBER.ordinal()] = 44;
            } catch (NoSuchFieldError unused44) {
            }
        }
    }

    /* compiled from: Lexer.java */
    public interface b {
        void a(List<m> list);
    }

    /* compiled from: Lexer.java */
    private class c extends Thread {
        private final k d;

        /* renamed from: g, reason: collision with root package name */
        private ArrayList<m> f2830g;

        /* renamed from: f, reason: collision with root package name */
        private boolean f2829f = false;

        /* renamed from: e, reason: collision with root package name */
        private final g f2828e = new g();

        public c(k kVar) {
            this.d = kVar;
        }

        private void c() {
            LuaTokenTypes advance;
            int i2;
            LuaTokenTypes luaTokenTypes;
            c cVar = this;
            f c = k.this.c();
            int k2 = c.k();
            ArrayList<m> arrayList = new ArrayList<>(8196);
            ArrayList arrayList2 = new ArrayList(8196);
            ArrayList arrayList3 = new ArrayList(8196);
            ArrayList arrayList4 = new ArrayList(8196);
            LuaLexer luaLexer = new LuaLexer(c);
            h d = k.d();
            d.c();
            try {
                String str = "";
                StringBuilder sb = new StringBuilder();
                int i3 = -1;
                LuaTokenTypes luaTokenTypes2 = null;
                boolean z = false;
                LuaTokenTypes luaTokenTypes3 = null;
                boolean z2 = true;
                LuaTokenTypes luaTokenTypes4 = null;
                while (!cVar.f2828e.b() && (advance = luaLexer.advance()) != null) {
                    int yylength = luaLexer.yylength();
                    if (z && luaTokenTypes3 == (luaTokenTypes = LuaTokenTypes.STRING) && advance != luaTokenTypes) {
                        String sb2 = sb.toString();
                        if (sb.length() > 2) {
                            d.b(sb2.substring(1, sb2.length() - 1));
                        }
                        sb = new StringBuilder();
                        z = false;
                    }
                    boolean z3 = z;
                    switch (a.a[advance.ordinal()]) {
                        case 1:
                        case 2:
                        case 5:
                        case 6:
                        case 7:
                        case 9:
                        case 10:
                        case 11:
                        case 14:
                        case 15:
                        case 16:
                        case 17:
                        case 18:
                        case 19:
                        case 21:
                        case 23:
                        case 24:
                        case 25:
                        case 26:
                        case 27:
                        case 28:
                        case 29:
                            i2 = k2;
                            arrayList.add(new m(yylength, 1));
                            z = z3;
                            break;
                        case 3:
                            i2 = k2;
                            if (z2) {
                                arrayList3.add(new Rect(luaLexer.yychar(), luaLexer.yyline(), 0, luaLexer.yyline()));
                            }
                            arrayList.add(new m(yylength, 1));
                            z = z3;
                            z2 = true;
                            break;
                        case 4:
                        case 8:
                        case 22:
                            i2 = k2;
                            arrayList3.add(new Rect(luaLexer.yychar(), luaLexer.yyline(), 0, luaLexer.yyline()));
                            arrayList.add(new m(yylength, 1));
                            z = z3;
                            break;
                        case 12:
                        case 13:
                            i2 = k2;
                            arrayList3.add(new Rect(luaLexer.yychar(), luaLexer.yyline(), 0, luaLexer.yyline()));
                            arrayList.add(new m(yylength, 1));
                            z = z3;
                            z2 = false;
                            break;
                        case 20:
                            i2 = k2;
                            int size = arrayList3.size();
                            if (size > 0) {
                                Rect rect = (Rect) arrayList3.remove(size - 1);
                                rect.bottom = luaLexer.yyline();
                                rect.right = luaLexer.yychar();
                                if (rect.bottom - rect.top > 1) {
                                    arrayList2.add(rect);
                                }
                            }
                            arrayList.add(new m(yylength, 1));
                            z = z3;
                            z2 = true;
                            break;
                        case 30:
                            i2 = k2;
                            arrayList4.add(new Rect(luaLexer.yychar(), luaLexer.yyline(), 0, luaLexer.yyline()));
                            arrayList.add(new m(yylength, 2));
                            z = z3;
                            break;
                        case 31:
                            int size2 = arrayList4.size();
                            if (size2 > 0) {
                                Rect rect2 = (Rect) arrayList4.remove(size2 - 1);
                                rect2.bottom = luaLexer.yyline();
                                rect2.right = luaLexer.yychar();
                                if (rect2.bottom - rect2.top > 1) {
                                    arrayList2.add(rect2);
                                }
                            }
                            arrayList.add(new m(yylength, 2));
                            i2 = k2;
                            z = z3;
                            break;
                        case 32:
                        case 33:
                        case 34:
                        case 35:
                        case 36:
                        case 37:
                            arrayList.add(new m(yylength, 2));
                            i2 = k2;
                            z = z3;
                            break;
                        case 38:
                        case 39:
                            arrayList.add(new m(yylength, 50));
                            if (k2 <= 9999) {
                                if (str.equals("require")) {
                                    z3 = true;
                                }
                                if (z3) {
                                    sb.append(luaLexer.yytext());
                                }
                            }
                            i2 = k2;
                            z = z3;
                            break;
                        case 40:
                            if (k2 <= 9999) {
                                if (luaTokenTypes2 == LuaTokenTypes.NUMBER) {
                                    m mVar = arrayList.get(arrayList.size() - 1);
                                    mVar.d(0);
                                    mVar.c(mVar.a() + yylength);
                                }
                                String yytext = luaLexer.yytext();
                                if (luaTokenTypes3 == LuaTokenTypes.FUNCTION) {
                                    arrayList.add(new m(yylength, 4));
                                    d.b(yytext);
                                } else if (d.x(yytext)) {
                                    arrayList.add(new m(yylength, 4));
                                } else {
                                    if (luaTokenTypes3 != LuaTokenTypes.GOTO && luaTokenTypes3 != LuaTokenTypes.AT) {
                                        if (luaTokenTypes3 == LuaTokenTypes.MULT && luaTokenTypes4 == LuaTokenTypes.LOCAL) {
                                            arrayList.add(new m(yylength, 2));
                                        } else if (d.i(yytext)) {
                                            arrayList.add(new m(yylength, 3));
                                        } else if (luaTokenTypes3 == LuaTokenTypes.DOT && d.i(str) && d.j(str, yytext)) {
                                            arrayList.add(new m(yylength, 3));
                                        } else if (d.t(yytext)) {
                                            arrayList.add(new m(yylength, 3));
                                        } else {
                                            arrayList.add(new m(yylength, 0));
                                        }
                                    }
                                    arrayList.add(new m(yylength, 4));
                                }
                                if (luaTokenTypes3 == LuaTokenTypes.ASSIGN && yytext.equals("require")) {
                                    d.b(str);
                                    if (i3 >= 0) {
                                        arrayList.get(i3 - 1).d(4);
                                    }
                                }
                                i3 = arrayList.size();
                                str = yytext;
                                i2 = k2;
                                z = z3;
                                break;
                            } else {
                                arrayList.add(new m(yylength, 0));
                                i2 = k2;
                                z = z3;
                                break;
                            }
                            break;
                        case 41:
                        case 42:
                        case 43:
                            arrayList.add(new m(yylength, 30));
                            i2 = k2;
                            z = z3;
                            break;
                        case 44:
                            arrayList.add(new m(yylength, 4));
                            i2 = k2;
                            z = z3;
                            break;
                        default:
                            i2 = k2;
                            arrayList.add(new m(yylength, 0));
                            z = z3;
                            break;
                    }
                    luaTokenTypes2 = advance;
                    cVar = this;
                    k2 = i2;
                    luaTokenTypes4 = luaTokenTypes3;
                    luaTokenTypes3 = luaTokenTypes2 != LuaTokenTypes.WHITE_SPACE ? luaTokenTypes2 : luaTokenTypes3;
                }
            } catch (Exception e2) {
                e2.printStackTrace();
                TextWarriorException.b(e2.getMessage());
            }
            if (arrayList.isEmpty()) {
                arrayList.add(new m(0, 0));
            }
            d.D();
            ArrayList unused = k.f2827e = arrayList2;
            this.f2830g = arrayList;
        }

        public void a() {
            this.f2828e.c();
        }

        public void b() {
            this.f2829f = true;
            this.f2828e.c();
        }

        /* JADX WARN: Code restructure failed: missing block: B:37:0x0086, code lost:
        
            if (r2.m(r9) != false) goto L49;
         */
        /* JADX WARN: Code restructure failed: missing block: B:38:0x00a4, code lost:
        
            r9 = 127;
            r12 = ' ';
         */
        /* JADX WARN: Code restructure failed: missing block: B:49:0x00a2, code lost:
        
            if (r2.m(r9) != false) goto L49;
         */
        /* JADX WARN: Code restructure failed: missing block: B:53:0x00ae, code lost:
        
            if (r2.r(r9, r12) != false) goto L52;
         */
        /* JADX WARN: Code restructure failed: missing block: B:57:0x00bd, code lost:
        
            if (r12 == '\n') goto L52;
         */
        /*
            Code decompiled incorrectly, please refer to instructions dump.
            To view partially-correct add '--show-bad-code' argument
        */
        public void d() {
            /*
                Method dump skipped, instructions count: 482
                To view this dump add '--comments-level debug' option
            */
            throw new UnsupportedOperationException("Method not decompiled: net.fusionapp.ui.view.luaeditor.myopicmobile.textwarrior.common.k.c.d():void");
        }

        @Override // java.lang.Thread, java.lang.Runnable
        public void run() {
            do {
                this.f2829f = false;
                this.f2828e.a();
                if (k.d() instanceof i) {
                    c();
                } else {
                    d();
                }
            } while (this.f2829f);
            if (this.f2828e.b()) {
                return;
            }
            this.d.i(this.f2830g);
        }
    }

    public k(b bVar) {
        this.a = null;
        this.a = bVar;
    }

    public static synchronized h d() {
        h hVar;
        synchronized (k.class) {
            hVar = d;
        }
        return hVar;
    }

    public static ArrayList<Rect> e() {
        return f2827e;
    }

    public static synchronized void g(h hVar) {
        synchronized (k.class) {
            d = hVar;
        }
    }

    public void b() {
        c cVar = this.c;
        if (cVar != null) {
            cVar.a();
            this.c = null;
        }
    }

    public synchronized f c() {
        return this.b;
    }

    public synchronized void f(f fVar) {
        this.b = fVar;
    }

    public void h(f fVar) {
        if (d().v()) {
            f(new f(fVar));
            c cVar = this.c;
            if (cVar != null) {
                cVar.b();
                return;
            }
            c cVar2 = new c(this);
            this.c = cVar2;
            cVar2.start();
        }
    }

    void i(List<m> list) {
        b bVar = this.a;
        if (bVar != null) {
            bVar.a(list);
        }
        this.c = null;
    }
}
