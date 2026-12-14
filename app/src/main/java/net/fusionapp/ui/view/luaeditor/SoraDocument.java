package net.fusionapp.ui.view.luaeditor;

import net.fusionapp.ui.view.luaeditor.myopicmobile.textwarrior.common.e;
import net.fusionapp.ui.view.luaeditor.myopicmobile.textwarrior.common.f;

/**
 * 兼容旧编辑器 {@code getText():f} 的返回类型。
 *
 * 旧 TextWarrior 的 {@code f} 是文档对象，调用方实际上只用到 {@code toString()}；
 * 这里把 sora 的内容包一层，保持字节码签名不变。
 */
public class SoraDocument extends f {

    private final String text;

    public SoraDocument(String text) {
        super((e) null);
        this.text = text == null ? "" : text;
    }

    @Override
    public int length() {
        return text.length();
    }

    @Override
    public char charAt(int index) {
        return text.charAt(index);
    }

    @Override
    public CharSequence subSequence(int start, int end) {
        return text.subSequence(start, end);
    }

    @Override
    public String toString() {
        return text;
    }
}
