package net.fusionapp.editor.bean;

import androidx.annotation.Keep;
import java.util.List;

@Keep
/* loaded from: classes2.dex */
public class ModuleConfigBean {
    public String author;
    public String description;
    public String displayName;
    public List<ExampleListBean> exampleList;
    public String name;
    public Double version;

    @Keep
    public static class ExampleListBean {
        public String content;
        public String name;
    }
}
