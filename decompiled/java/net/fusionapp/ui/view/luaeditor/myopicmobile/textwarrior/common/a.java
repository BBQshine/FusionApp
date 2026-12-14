package net.fusionapp.ui.view.luaeditor.myopicmobile.textwarrior.common;

import com.androlua.LuaLexer;
import com.androlua.LuaTokenTypes;
import java.io.IOException;

/* compiled from: AutoIndent.java */
/* loaded from: classes2.dex */
public class a {

    /* compiled from: AutoIndent.java */
    /* renamed from: net.fusionapp.ui.view.luaeditor.myopicmobile.textwarrior.common.a$a, reason: collision with other inner class name */
    static /* synthetic */ class C0166a {
        static final /* synthetic */ int[] a;

        static {
            int[] iArr = new int[LuaTokenTypes.values().length];
            a = iArr;
            try {
                iArr[LuaTokenTypes.FOR.ordinal()] = 1;
            } catch (NoSuchFieldError unused) {
            }
            try {
                a[LuaTokenTypes.WHILE.ordinal()] = 2;
            } catch (NoSuchFieldError unused2) {
            }
            try {
                a[LuaTokenTypes.FUNCTION.ordinal()] = 3;
            } catch (NoSuchFieldError unused3) {
            }
            try {
                a[LuaTokenTypes.IF.ordinal()] = 4;
            } catch (NoSuchFieldError unused4) {
            }
            try {
                a[LuaTokenTypes.REPEAT.ordinal()] = 5;
            } catch (NoSuchFieldError unused5) {
            }
            try {
                a[LuaTokenTypes.LCURLY.ordinal()] = 6;
            } catch (NoSuchFieldError unused6) {
            }
            try {
                a[LuaTokenTypes.SWITCH.ordinal()] = 7;
            } catch (NoSuchFieldError unused7) {
            }
            try {
                a[LuaTokenTypes.UNTIL.ordinal()] = 8;
            } catch (NoSuchFieldError unused8) {
            }
            try {
                a[LuaTokenTypes.END.ordinal()] = 9;
            } catch (NoSuchFieldError unused9) {
            }
            try {
                a[LuaTokenTypes.RCURLY.ordinal()] = 10;
            } catch (NoSuchFieldError unused10) {
            }
            try {
                a[LuaTokenTypes.WHITE_SPACE.ordinal()] = 11;
            } catch (NoSuchFieldError unused11) {
            }
            try {
                a[LuaTokenTypes.ELSE.ordinal()] = 12;
            } catch (NoSuchFieldError unused12) {
            }
            try {
                a[LuaTokenTypes.ELSEIF.ordinal()] = 13;
            } catch (NoSuchFieldError unused13) {
            }
            try {
                a[LuaTokenTypes.CASE.ordinal()] = 14;
            } catch (NoSuchFieldError unused14) {
            }
            try {
                a[LuaTokenTypes.DEFAULT.ordinal()] = 15;
            } catch (NoSuchFieldError unused15) {
            }
            try {
                a[LuaTokenTypes.DOUBLE_COLON.ordinal()] = 16;
            } catch (NoSuchFieldError unused16) {
            }
            try {
                a[LuaTokenTypes.AT.ordinal()] = 17;
            } catch (NoSuchFieldError unused17) {
            }
        }
    }

    public static int a(CharSequence charSequence) {
        LuaLexer luaLexer = new LuaLexer(charSequence);
        int i2 = 0;
        while (true) {
            try {
                LuaTokenTypes advance = luaLexer.advance();
                if (advance == null) {
                    break;
                }
                i2 = luaLexer.yytext().equals("switch") ? i2 + 1 : i2 + d(advance);
            } catch (IOException e2) {
                e2.printStackTrace();
            }
        }
        return i2;
    }

    private static char[] b(int i2) {
        if (i2 < 0) {
            return new char[0];
        }
        char[] cArr = new char[i2];
        for (int i3 = 0; i3 < i2; i3++) {
            cArr[i3] = ' ';
        }
        return cArr;
    }

    public static CharSequence c(CharSequence charSequence, int i2) {
        LuaTokenTypes advance;
        StringBuilder sb = new StringBuilder();
        LuaLexer luaLexer = new LuaLexer(charSequence);
        boolean z = true;
        int i3 = 0;
        while (true) {
            try {
                advance = luaLexer.advance();
            } catch (IOException e2) {
                e2.printStackTrace();
            }
            if (advance == null) {
                return sb;
            }
            if (advance == LuaTokenTypes.NEW_LINE) {
                if (sb.length() > 0 && sb.charAt(sb.length() - 1) == ' ') {
                    sb.deleteCharAt(sb.length() - 1);
                }
                sb.append('\n');
                i3 = Math.max(0, i3);
                z = true;
            } else if (z) {
                switch (C0166a.a[advance.ordinal()]) {
                    case 8:
                    case 9:
                    case 10:
                        i3--;
                        sb.append(b(i3 * i2));
                        sb.append(luaLexer.yytext());
                        z = false;
                        break;
                    case 11:
                        break;
                    case 12:
                    case 13:
                    case 14:
                    case 15:
                        sb.append(b((i3 * i2) - (i2 / 2)));
                        sb.append(luaLexer.yytext());
                        z = false;
                        break;
                    case 16:
                    case 17:
                        sb.append(luaLexer.yytext());
                        z = false;
                        break;
                    default:
                        sb.append(b(i3 * i2));
                        sb.append(luaLexer.yytext());
                        i3 += d(advance);
                        z = false;
                        break;
                }
            } else if (advance == LuaTokenTypes.WHITE_SPACE) {
                sb.append(' ');
            } else {
                sb.append(luaLexer.yytext());
                i3 += d(advance);
            }
        }
    }

    private static int d(LuaTokenTypes luaTokenTypes) {
        switch (C0166a.a[luaTokenTypes.ordinal()]) {
            case 1:
            case 2:
            case 3:
            case 4:
            case 5:
            case 6:
            case 7:
                return 1;
            case 8:
            case 9:
            case 10:
                return -1;
            default:
                return 0;
        }
    }
}
