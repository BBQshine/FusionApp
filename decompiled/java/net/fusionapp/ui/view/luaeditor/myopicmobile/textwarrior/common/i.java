package net.fusionapp.ui.view.luaeditor.myopicmobile.textwarrior.common;

import java.util.HashMap;
import java.util.Map;

/* compiled from: LanguageLua.java */
/* loaded from: classes2.dex */
public class i extends h {

    /* renamed from: k, reason: collision with root package name */
    private static h f2825k;
    private static final String[] l = "and|break|case|continue|default|defer|do|else|elseif|end|false|for|function|goto|if|in|lambda|local|nil|not|or|repeat|return|switch|then|true|until|when|while".split("\\|");
    private static final String[] m = "self|__add|__band|__bnot|__bor|__bxor|__call|__close|__concat|__div|__eq|__gc|__idiv|__index|__le|__len|__lt|__mod|__mul|__newindex|__pow|__shl|__shr|__sub|__tostring|__unm|_ENV|_G|assert|collectgarbage|dofile|error|findtable|getmetatable|ipairs|load|loadfile|loadstring|module|next|pairs|pcall|print|rawequal|rawget|rawlen|rawset|require|select|self|setmetatable|tointeger|tonumber|tostring|type|unpack|xpcall|activity|call|compile|dump|each|enum|import|loadbitmap|loadlayout|loadmenu|service|set|task|thread|timer|coroutine|debug|io|luajava|math|os|package|string|table|utf8|onKeyShortcut|onKeyDown|onKeyUp|onKeyLongPress|onTouchEvent|onMenuItemClick|onDestroy|onStop|onResume|onStart|onRestart|onActivityResult|onPause|onSearchEvent|onHomeButtonClick|onDrawerItemClick|onFloatingActionButtonClick|shouldShowRequestPermissionRationale|onRequestPermissionsResult|onError".split("\\|");
    private static final char[] n = {'(', ')', '{', '}', ',', ';', '=', '+', '-', '/', '*', '&', '!', '|', ':', '[', ']', '<', '>', '?', '~', '%', '^'};
    private static final HashMap<String, String[]> o = new HashMap<>();

    private i() {
        super.C(n);
        super.A(l);
        super.B(m);
        super.a("io", "close|flush|info|input|isdir|lines|ls|mkdir|open|output|popen|read|readall|stderr|stdin|stdout|tmpfile|type|write".split("\\|"));
        super.a("string", "byte|char|dump|find|format|gfind|gmatch|gsub|len|lower|match|pack|packsize|rep|reverse|sub|unpack|upper".split("\\|"));
        super.a("luajava", "astable|bindClass|clear|coding|createArray|createProxy|getContext|instanceof|loadLib|loaded|luapath|new|newArray|newInstance|override|package|tostring".split("\\|"));
        super.a("os", "clock|date|difftime|execute|exit|getenv|remove|rename|setlocale|time|tmpname".split("\\|"));
        super.a("table", "clear|clone|concat|const|find|foreach|foreachi|gfind|insert|maxn|move|pack|remove|size|sort|unpack".split("\\|"));
        super.a("math", "abs|acos|asin|atan|atan2|ceil|cos|cosh|deg|exp|floor|fmod|frexp|huge|ldexp|log|log10|max|maxinteger|min|mininteger|modf|pi|pow|rad|random|randomseed|sin|sinh|sqrt|tan|tanh|tointeger|type|ult".split("\\|"));
        super.a("utf8", "byte|char|charpattern|charpos|codepoint|codes|escape|find|fold|gfind|gmatch|gsub|insert|len|lower|match|ncasecmp|next|offset|remove|reverse|sub|title|upper|width|widthindex".split("\\|"));
        super.a("coroutine", "create|isyieldable|resume|running|status|wrap|yield".split("\\|"));
        super.a("package", "config|cpath|loaded|loaders|loadlib|path|preload|searchers|searchpath|seeall".split("\\|"));
        super.a("debug", "debug|gethook|getinfo|getlocal|getmetatable|getregistry|getupvalue|getuservalue|sethook|setlocal|setmetatable|setupvalue|setuservalue|traceback|upvalueid|upvaluejoin".split("\\|"));
        for (Map.Entry<String, String[]> entry : o.entrySet()) {
            super.a(entry.getKey(), entry.getValue());
        }
    }

    public static h E() {
        if (f2825k == null) {
            f2825k = new i();
        }
        return f2825k;
    }

    public static void F(String str, String[] strArr) {
        o.put(str, strArr);
    }

    @Override // net.fusionapp.ui.view.luaeditor.myopicmobile.textwarrior.common.h
    public boolean o(char c) {
        return false;
    }

    @Override // net.fusionapp.ui.view.luaeditor.myopicmobile.textwarrior.common.h
    public boolean q(char c, char c2) {
        return c == '-' && c2 == '-';
    }

    @Override // net.fusionapp.ui.view.luaeditor.myopicmobile.textwarrior.common.h
    public boolean r(char c, char c2) {
        return c == ']' && c2 == ']';
    }

    @Override // net.fusionapp.ui.view.luaeditor.myopicmobile.textwarrior.common.h
    public boolean s(char c, char c2) {
        return c == '[' && c2 == '[';
    }
}
