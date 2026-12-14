package net.fusionapp.core.ui.adapter;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentStatePagerAdapter;
import androidx.fragment.app.FragmentTransaction;
import androidx.viewpager.widget.ViewPager;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.fusionapp.core.FusionApp;
import net.fusionapp.core.config.ViewConfig;
import net.fusionapp.core.ui.fragment.l;
import net.fusionapp.core.ui.fragment.m;

/* compiled from: FusionWebFragmentPagerAdapter.java */
/* loaded from: classes2.dex */
public class c extends FragmentStatePagerAdapter {
    private final List<m> a;
    private FragmentManager b;

    public c(@NonNull FusionApp fusionApp, List<String> list, l lVar, ViewPager viewPager, ViewConfig.WebViewBean webViewBean) {
        super(fusionApp.getActivity().getSupportFragmentManager());
        this.a = new ArrayList();
        this.b = fusionApp.getActivity().getSupportFragmentManager();
        Iterator<String> it2 = list.iterator();
        while (it2.hasNext()) {
            m m = m.m(fusionApp, it2.next(), lVar, webViewBean);
            m.setViewPager(viewPager);
            this.a.add(m);
        }
    }

    public void a() {
        try {
            FragmentTransaction beginTransaction = this.b.beginTransaction();
            Iterator<m> it2 = this.a.iterator();
            while (it2.hasNext()) {
                beginTransaction.remove(it2.next());
            }
            this.a.clear();
            beginTransaction.commitAllowingStateLoss();
            notifyDataSetChanged();
        } catch (Exception unused) {
        }
    }

    public List<m> b() {
        return this.a;
    }

    @Override // androidx.viewpager.widget.PagerAdapter
    public int getCount() {
        return this.a.size();
    }

    @Override // androidx.fragment.app.FragmentStatePagerAdapter
    @NonNull
    public Fragment getItem(int i2) {
        return this.a.get(i2);
    }
}
