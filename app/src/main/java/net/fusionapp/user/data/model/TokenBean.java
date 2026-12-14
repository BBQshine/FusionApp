package net.fusionapp.user.data.model;

import androidx.annotation.Keep;

@Keep
/* loaded from: classes2.dex */
public class TokenBean {
    private String code;
    private String msg;

    public String getCode() {
        return this.code;
    }

    public String getMsg() {
        return this.msg;
    }

    public void setCode(String str) {
        this.code = str;
    }

    public void setMsg(String str) {
        this.msg = str;
    }
}
