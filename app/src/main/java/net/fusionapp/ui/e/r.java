package net.fusionapp.ui.e;

import android.app.Activity;
import android.content.DialogInterface;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;

import net.fusionapp.R;
import net.fusionapp.ui.view.SeekBar;

/* compiled from: NumberDialog.java */
public class r extends m {
    private TextView p;
    private SeekBar q;
    private View r;
    private View s;
    private int t;

    class a implements android.widget.SeekBar.OnSeekBarChangeListener {
        a() {
        }

        @Override
        public void onProgressChanged(android.widget.SeekBar seekBar, int i2, boolean z) {
            r.this.U();
        }

        @Override
        public void onStartTrackingTouch(android.widget.SeekBar seekBar) {
        }

        @Override
        public void onStopTrackingTouch(android.widget.SeekBar seekBar) {
        }
    }

    public interface b {
        void a(r rVar, int i2);
    }

    public r(@NonNull Activity activity) {
        super(activity);
        this.t = R.string.number_text;
        H(R.string.number_select);
        setView(LayoutInflater.from(activity).inflate(R.layout.dialog_number_select, null));
        this.p = findViewById(R.id.number_value);
        this.q = (net.fusionapp.ui.view.SeekBar) findViewById(R.id.seek_bar);
        this.s = findViewById(R.id.less);
        this.r = findViewById(R.id.add);
        this.q.setOnSeekBarChangeListener(new a());
        View.OnClickListener click = new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                r.this.O(view);
            }
        };
        this.s.setOnClickListener(click);
        this.r.setOnClickListener(click);
        U();
    }

    private void N(b bVar, DialogInterface dialogInterface, int i2) {
        if (bVar != null) {
            bVar.a(this, L());
        }
    }

    public int L() {
        return this.q.getValue();
    }

    public void O(View view) {
        net.fusionapp.ui.view.SeekBar seekBar = this.q;
        seekBar.setValue(seekBar.getValue() + (view.equals(this.s) ? -1 : 1));
    }

    public void P(int i2) {
        this.q.setMaxValue(i2);
    }

    public void Q(int i2) {
        this.q.setMinValue(i2);
        U();
    }

    public void R(int i2) {
        if (i2 < 0) {
            return;
        }
        this.t = i2;
    }

    public m S(int i2, final b bVar) {
        super.E(i2, new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialogInterface, int i3) {
                r.this.N(bVar, dialogInterface, i3);
            }
        });
        return this;
    }

    public void T(int i2) {
        this.q.setValue(i2);
    }

    public void U() {
        this.p.setText(getContext().getString(this.t, Integer.valueOf(L())));
    }
}
