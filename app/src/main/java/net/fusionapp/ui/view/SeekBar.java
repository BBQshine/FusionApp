package net.fusionapp.ui.view;

import android.content.Context;
import android.util.AttributeSet;
import androidx.annotation.NonNull;
import androidx.appcompat.widget.AppCompatSeekBar;

/* loaded from: classes2.dex */
public class SeekBar extends AppCompatSeekBar {
    private int d;

    public SeekBar(@NonNull Context context, AttributeSet attributeSet) {
        super(context, attributeSet);
        this.d = 0;
    }

    public int getValue() {
        return super.getProgress() + this.d;
    }

    public void setMaxValue(int i2) {
        setMax(i2 - this.d);
    }

    public void setMinValue(int i2) {
        this.d = i2;
    }

    public void setValue(int i2) {
        setProgress(i2 - this.d);
    }
}
