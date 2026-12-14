package net.fusionapp.ui.view.luaeditor.a.a.a;

import android.R;
import android.content.Context;
import android.content.res.TypedArray;
import android.view.ActionMode;
import android.view.Menu;
import android.view.MenuItem;

/* compiled from: ClipboardPanel.java */
/* loaded from: classes2.dex */
public class d {
    protected e a;
    private Context b;
    private ActionMode c;

    /* compiled from: ClipboardPanel.java */
    class a implements ActionMode.Callback {
        a() {
        }

        @Override // android.view.ActionMode.Callback
        public boolean onActionItemClicked(ActionMode actionMode, MenuItem menuItem) {
            int itemId = menuItem.getItemId();
            if (itemId == 0) {
                d.this.a.I0();
                return false;
            }
            if (itemId == 1) {
                d.this.a.E();
                actionMode.finish();
                return false;
            }
            if (itemId == 2) {
                d.this.a.C();
                actionMode.finish();
                return false;
            }
            if (itemId != 3) {
                return false;
            }
            d.this.a.A0();
            actionMode.finish();
            return false;
        }

        @Override // android.view.ActionMode.Callback
        public boolean onCreateActionMode(ActionMode actionMode, Menu menu) {
            d.this.c = actionMode;
            actionMode.setTitle(R.string.selectTextMode);
            TypedArray obtainStyledAttributes = d.this.b.getTheme().obtainStyledAttributes(new int[]{R.attr.actionModeSelectAllDrawable, R.attr.actionModeCutDrawable, R.attr.actionModeCopyDrawable, R.attr.actionModePasteDrawable});
            menu.add(0, 0, 0, d.this.b.getString(R.string.selectAll)).setShowAsActionFlags(2).setAlphabeticShortcut('a').setIcon(obtainStyledAttributes.getDrawable(0));
            menu.add(0, 1, 0, d.this.b.getString(R.string.cut)).setShowAsActionFlags(2).setAlphabeticShortcut('x').setIcon(obtainStyledAttributes.getDrawable(1));
            menu.add(0, 2, 0, d.this.b.getString(R.string.copy)).setShowAsActionFlags(2).setAlphabeticShortcut('c').setIcon(obtainStyledAttributes.getDrawable(2));
            menu.add(0, 3, 0, d.this.b.getString(R.string.paste)).setShowAsActionFlags(2).setAlphabeticShortcut('v').setIcon(obtainStyledAttributes.getDrawable(3));
            obtainStyledAttributes.recycle();
            return true;
        }

        @Override // android.view.ActionMode.Callback
        public void onDestroyActionMode(ActionMode actionMode) {
            d.this.a.J0(false);
            d.this.c = null;
        }

        @Override // android.view.ActionMode.Callback
        public boolean onPrepareActionMode(ActionMode actionMode, Menu menu) {
            return false;
        }
    }

    public d(e eVar) {
        this.a = eVar;
        this.b = eVar.getContext();
    }

    public void c() {
        f();
    }

    public void d() {
        e();
    }

    public void e() {
        if (this.c == null) {
            this.a.startActionMode(new a());
        }
    }

    public void f() {
        ActionMode actionMode = this.c;
        if (actionMode != null) {
            actionMode.finish();
            this.c = null;
        }
    }
}
