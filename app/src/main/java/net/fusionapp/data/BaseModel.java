package net.fusionapp.data;

import androidx.annotation.Keep;

@Keep
/* loaded from: classes2.dex */
public class BaseModel {
    private int code;
    private String msg;

    public int getCode() {
        return this.code;
    }

    public String getMsg() {
        return this.msg;
    }

    public void setCode(int i2) {
        this.code = i2;
    }

    public void setMsg(String str) {
        this.msg = str;
    }
}
