package net.fusionapp.ui.e;

import android.app.Activity;
import android.content.DialogInterface;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckedTextView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.widget.AppCompatTextView;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.chad.library.adapter.base.viewholder.BaseViewHolder;
import com.google.android.material.button.MaterialButton;

import net.fusionapp.R;
import net.fusionapp.ui.adapter.viewholder.MyBaseViewHolder;

import java.util.List;

/**
 * Unified bottom sheet dialog styled like the project build-config sheet:
 * drag handle, large title, rounded cards, accent primary button and rounded
 * secondary button. Keeps the original builder API so every existing caller
 * (including jar fragments) gets the new look and interaction.
 */
public class m extends l {

    private final ImageView f;
    private final RecyclerView g;
    private final View h;
    TextView i;
    private final TextView j;
    private final LinearLayout k;
    private final CheckedTextView l;
    private final LinearLayout m;
    private final Activity n;
    private MaterialButton o;
    private LinearLayout customContainer;
    private LinearLayout buttonRow;
    private MaterialButton negativeButton;
    private MaterialButton positiveButton;

    class a extends com.chad.library.a.a.b<String, BaseViewHolder> {
        a(m mVar, int i2, List list) {
            super(i2, list);
        }

        @Override
        public BaseViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            return L(parent, viewType);
        }

        @Override
        public void onBindViewHolder(BaseViewHolder holder, int position) {
            I(holder, position);
        }

        @Override
        protected void m(BaseViewHolder holder, String item) {
            holder.setText(R.id.name, item);
        }
    }

    public m(@NonNull Activity activity) {
        super(activity);
        this.n = activity;
        super.setContentView(R.layout.dialog_base);
        this.i = findViewById(R.id.title);
        this.j = (TextView) findViewById(R.id.dialog_message);
        this.g = (RecyclerView) findViewById(R.id.dialog_recycler_view);
        this.f = (ImageView) findViewById(R.id.icon);
        this.l = (CheckedTextView) findViewById(R.id.check_view);
        this.k = (LinearLayout) findViewById(R.id.button_bar);
        this.m = (LinearLayout) findViewById(R.id.dialog_content);
        this.customContainer = (LinearLayout) findViewById(R.id.dialog_custom_container);
        this.buttonRow = (LinearLayout) findViewById(R.id.dialog_button_row);
        this.negativeButton = (MaterialButton) findViewById(R.id.negative_btn);
        this.positiveButton = (MaterialButton) findViewById(R.id.positive_btn);
        this.h = findViewById(R.id.dialog_close);
        if (this.h != null) {
            this.h.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    m.this.m(view);
                }
            });
        }
        styleChrome();
    }

    private void styleChrome() {
        if (this.j != null) {
            this.j.setBackground(rounded(colorCard, 18));
            int pad = dp(14);
            this.j.setPadding(pad, pad, pad, pad);
            this.j.setTextColor(colorTextPrimary);
            this.j.setLinkTextColor(colorAccent);
        }
        if (this.l != null) {
            this.l.setTextColor(colorAccent);
        }
        styleButton(this.negativeButton, colorCard, colorTextPrimary);
        styleButton(this.positiveButton, colorAccent, colorOnAccent);
        layoutButtons();
    }

    private void ensureButtonBar() {
        if (this.k != null) {
            this.k.setVisibility(View.VISIBLE);
        }
    }

    private void layoutButtons() {
        if (this.k == null || this.buttonRow == null) {
            return;
        }
        boolean showNegative = this.negativeButton != null
                && this.negativeButton.getVisibility() == View.VISIBLE;
        boolean showPositive = this.positiveButton != null
                && this.positiveButton.getVisibility() == View.VISIBLE;
        boolean showCheck = this.l != null && this.l.getVisibility() == View.VISIBLE;
        boolean showExtra = this.o != null;
        boolean showBar = showNegative || showPositive || showCheck || showExtra;
        this.k.setVisibility(showBar ? View.VISIBLE : View.GONE);
        if (this.negativeButton != null) {
            LinearLayout.LayoutParams lp =
                    (LinearLayout.LayoutParams) this.negativeButton.getLayoutParams();
            lp.width = 0;
            lp.height = dp(56);
            lp.weight = (showPositive && showNegative) ? 0.32f : 1f;
            this.negativeButton.setLayoutParams(lp);
        }
        if (this.positiveButton != null) {
            LinearLayout.LayoutParams lp =
                    (LinearLayout.LayoutParams) this.positiveButton.getLayoutParams();
            lp.width = 0;
            lp.height = dp(56);
            lp.weight = (showPositive && showNegative) ? 0.68f : 1f;
            lp.setMarginStart(showNegative ? dp(12) : 0);
            this.positiveButton.setLayoutParams(lp);
        }
    }

    private void J() {
        if (this.f.getVisibility() == View.GONE) {
            this.f.setVisibility(View.VISIBLE);
            this.f.setColorFilter(colorAccent);
        }
    }

    public void m(View view) {
        dismiss();
    }

    public m A(String str) {
        this.j.setText(str);
        this.j.setVisibility(View.VISIBLE);
        return this;
    }

    public m B(int i2, DialogInterface.OnClickListener onClickListener) {
        C(getContext().getResources().getString(i2), onClickListener);
        return this;
    }

    public m C(CharSequence charSequence, final DialogInterface.OnClickListener onClickListener) {
        ensureButtonBar();
        MaterialButton f2 = f();
        f2.setVisibility(View.VISIBLE);
        f2.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if (onClickListener != null) {
                    onClickListener.onClick(m.this, -2);
                }
                dismiss();
            }
        });
        f2.setText(charSequence);
        layoutButtons();
        return this;
    }

    public m D(String str, final DialogInterface.OnClickListener onClickListener) {
        ensureButtonBar();
        MaterialButton materialButton = new MaterialButton(this.n);
        this.o = materialButton;
        materialButton.setText(str);
        materialButton.setAllCaps(false);
        materialButton.setTextSize(17.0f);
        materialButton.setCornerRadius(dp(16));
        materialButton.setVisibility(View.VISIBLE);
        materialButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if (onClickListener != null) {
                    onClickListener.onClick(m.this, -3);
                }
            }
        });
        b(this.o);
        return this;
    }

    public m E(int i2, DialogInterface.OnClickListener onClickListener) {
        F(getContext().getResources().getString(i2), onClickListener);
        return this;
    }

    public m F(CharSequence charSequence, final DialogInterface.OnClickListener onClickListener) {
        ensureButtonBar();
        this.positiveButton.setVisibility(View.VISIBLE);
        this.positiveButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if (onClickListener != null) {
                    onClickListener.onClick(m.this, -1);
                }
                dismiss();
            }
        });
        this.positiveButton.setText(charSequence);
        layoutButtons();
        return this;
    }

    public m G(String str) {
        this.i.setText(str);
        return this;
    }

    public m H(int i2) {
        this.i.setText(i2);
        return this;
    }

    public m I(int i2) {
        setView(this.d.getLayoutInflater().inflate(i2, (ViewGroup) null));
        return this;
    }

    public void b(View view) {
        if (this.buttonRow == null || view == null) {
            return;
        }
        ensureButtonBar();
        if (view.getParent() instanceof ViewGroup) {
            ((ViewGroup) view.getParent()).removeView(view);
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(56));
        lp.setMarginEnd(dp(12));
        if (view instanceof MaterialButton) {
            MaterialButton button = (MaterialButton) view;
            button.setAllCaps(false);
            button.setTextSize(17.0f);
            button.setCornerRadius(dp(16));
        }
        this.buttonRow.addView(view, 0, lp);
        layoutButtons();
    }

    public LinearLayout d() {
        return this.m;
    }

    public TextView e() {
        return this.j;
    }

    public MaterialButton f() {
        return this.negativeButton;
    }

    public MaterialButton g() {
        return this.o;
    }

    public MaterialButton h() {
        return this.positiveButton;
    }

    public RecyclerView i() {
        return this.g;
    }

    public TextView j() {
        return this.i;
    }

    public boolean k() {
        return this.l.isChecked();
    }

    @Override
    public void setCancelable(boolean z) {
        super.setCancelable(z);
        if (z) {
            return;
        }
        this.h.setVisibility(View.INVISIBLE);
        this.h.setClickable(false);
    }

    public void setMessage(CharSequence charSequence) {
        this.j.setText(charSequence);
        this.j.setVisibility(View.VISIBLE);
    }

    @Override
    public void setTitle(int i2) {
        this.i.setText(i2);
    }

    /** 移除 setView() 添加的自定义内容，避免加载完成后留下空白卡片占位。 */
    public void clearCustomView() {
        if (this.customContainer == null) {
            return;
        }
        this.customContainer.removeAllViews();
        this.customContainer.setVisibility(View.GONE);
    }

    public void setView(View view) {
        if (view == null || this.customContainer == null) {
            return;
        }
        this.customContainer.setVisibility(View.VISIBLE);
        if (view.getParent() instanceof ViewGroup) {
            ((ViewGroup) view.getParent()).removeView(view);
        }
        LinearLayout card = new LinearLayout(this.n);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(rounded(colorCard, 18));
        card.setClipToOutline(true);
        int pad = dp(14);
        card.setPadding(pad, pad, pad, pad);
        card.addView(view, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        this.customContainer.addView(card, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        View message = view.findViewById(R.id.message_view);
        if (message instanceof CardView) {
            CardView alert = (CardView) message;
            alert.setCardBackgroundColor(colorCard);
            alert.setRadius(dp(14));
            alert.setCardElevation(0.0f);
        }
    }

    public m u(RecyclerView.Adapter adapter) {
        if (this.g.getVisibility() == View.GONE) {
            this.g.setVisibility(View.VISIBLE);
            this.g.setLayoutManager(new LinearLayoutManager(this.d));
            this.g.setBackground(rounded(colorCard, 18));
            this.g.setClipToOutline(true);
            int pad = dp(6);
            this.g.setPadding(pad, pad, pad, pad);
        }
        this.g.setAdapter(adapter);
        return this;
    }

    public m v(int i2) {
        w(this.d.getString(i2));
        return this;
    }

    public m w(String str) {
        this.l.setText(str);
        this.l.setVisibility(View.VISIBLE);
        this.l.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                ((CheckedTextView) view).toggle();
            }
        });
        layoutButtons();
        return this;
    }

    public m x(int i2) {
        if (i2 <= 0) {
            return this;
        }
        this.f.setImageResource(i2);
        J();
        return this;
    }

    public void y(List<String> list, com.chad.library.a.a.f.d dVar) {
        a aVar = new a(this, R.layout.item_sheet_option, list);
        if (dVar != null) {
            aVar.V(dVar);
        }
        u(aVar);
    }

    public m z(int i2) {
        A(this.d.getString(i2));
        return this;
    }
}
