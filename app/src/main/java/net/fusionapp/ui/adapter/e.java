package net.fusionapp.ui.adapter;

import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentPagerAdapter;
import androidx.fragment.app.FragmentTransaction;
import java.util.Iterator;
import java.util.List;

/* compiled from: MyFragmentPagerAdapter.java */
/* loaded from: classes2.dex */
public class e extends FragmentPagerAdapter {
    private List<Fragment> a;
    private FragmentManager b;
    /**
     * When >= 0, getCount() is capped to this many items. DeferredLoadViewPager
     * uses it to instantiate only the visible page during startup and inflate
     * the adjacent page only when the user actually swipes or switches pages.
     */
    private int stagedCount = -1;

    public e(@NonNull FragmentManager fragmentManager, List<Fragment> list) {
        super(fragmentManager);
        this.b = fragmentManager;
        this.a = list;
    }

    public void a() {
        this.stagedCount = -1;
        FragmentTransaction beginTransaction = this.b.beginTransaction();
        Iterator<Fragment> it2 = this.a.iterator();
        while (it2.hasNext()) {
            beginTransaction.remove(it2.next());
        }
        this.a.clear();
        beginTransaction.commitAllowingStateLoss();
        notifyDataSetChanged();
    }

    public List<Fragment> b() {
        return this.a;
    }

    public void c(List<Fragment> list) {
        a();
        this.a = list;
        notifyDataSetChanged();
    }

    @Override // androidx.fragment.app.FragmentPagerAdapter, androidx.viewpager.widget.PagerAdapter
    public void destroyItem(@NonNull ViewGroup viewGroup, int i2, @NonNull Object obj) {
        super.destroyItem(viewGroup, i2, obj);
    }

    /** Caps getCount() while >= 0 so ViewPager can populate pages in stages. */
    public void setStagedCount(int count) {
        if (this.stagedCount == count) {
            return;
        }
        this.stagedCount = count;
        notifyDataSetChanged();
    }

    @Override // androidx.viewpager.widget.PagerAdapter
    public int getCount() {
        int size = this.a.size();
        if (this.stagedCount >= 0 && this.stagedCount < size) {
            return this.stagedCount;
        }
        return size;
    }

    @Override // androidx.fragment.app.FragmentPagerAdapter
    @NonNull
    public Fragment getItem(int i2) {
        return this.a.get(i2);
    }

    @Override // androidx.fragment.app.FragmentPagerAdapter, androidx.viewpager.widget.PagerAdapter
    @NonNull
    public Object instantiateItem(@NonNull ViewGroup viewGroup, int i2) {
        Object item = super.instantiateItem(viewGroup, i2);
        /*
         * After a theme change AndroidX recreates MainActivity and restores the
         * previously added fragments from FragmentManager. FragmentPagerAdapter
         * then returns those restored instances, while the list supplied to us
         * (also MainActivity.d) still contains the freshly constructed, never
         * attached fragments. The home FAB resolves its handler through that
         * list and skips non-added fragments, so clicking 创建 after a theme
         * switch did nothing. Keep the list (and MainActivity's project
         * fragment reference) pointed at the actual restored instances.
         */
        if (item instanceof Fragment && i2 >= 0 && i2 < this.a.size()) {
            Fragment actual = (Fragment) item;
            if (this.a.get(i2) != actual) {
                this.a.set(i2, actual);
            }
            if (i2 == 0 && actual instanceof net.fusionapp.ui.f.e.b) {
                android.content.Context context = viewGroup.getContext();
                if (context instanceof net.fusionapp.MainActivity) {
                    ((net.fusionapp.MainActivity) context).j =
                            (net.fusionapp.ui.f.e.b) actual;
                }
            }
        }
        return item;
    }
}
