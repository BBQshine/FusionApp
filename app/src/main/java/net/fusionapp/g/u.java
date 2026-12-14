package net.fusionapp.g;

import android.view.MenuItem;
import androidx.viewpager.widget.ViewPager;
import com.google.android.material.bottomnavigation.BottomNavigationView;

/* compiled from: UiBindHelper.java */
/* loaded from: classes2.dex */
public class u {

    /* compiled from: UiBindHelper.java */
    static class a implements ViewPager.OnPageChangeListener {
        final /* synthetic */ BottomNavigationView d;

        /* renamed from: e, reason: collision with root package name */
        final /* synthetic */ int[] e;

        a(BottomNavigationView bottomNavigationView, int[] iArr) {
            this.d = bottomNavigationView;
            this.e = iArr;
        }

        @Override // androidx.viewpager.widget.ViewPager.OnPageChangeListener
        public void onPageScrollStateChanged(int i2) {
        }

        @Override // androidx.viewpager.widget.ViewPager.OnPageChangeListener
        public void onPageScrolled(int i2, float f2, int i3) {
        }

        @Override // androidx.viewpager.widget.ViewPager.OnPageChangeListener
        public void onPageSelected(int i2) {
            this.d.setSelectedItemId(this.e[i2]);
        }
    }

    public static void a(final ViewPager viewPager, BottomNavigationView bottomNavigationView, final int... iArr) {
        bottomNavigationView.setOnNavigationItemSelectedListener(new BottomNavigationView.OnNavigationItemSelectedListener() { // from class: net.fusionapp.g.a
            @Override // com.google.android.material.bottomnavigation.BottomNavigationView.OnNavigationItemSelectedListener
            public final boolean onNavigationItemSelected(MenuItem menuItem) {
                return u.b(iArr, viewPager, menuItem);
            }
        });
        viewPager.addOnPageChangeListener(new a(bottomNavigationView, iArr));
    }

    static /* synthetic */ boolean b(int[] iArr, ViewPager viewPager, MenuItem menuItem) {
        int i2 = 0;
        int i3 = 0;
        while (true) {
            if (i3 >= iArr.length) {
                break;
            }
            if (iArr[i3] == menuItem.getItemId()) {
                i2 = i3;
                break;
            }
            i3++;
        }
        viewPager.setCurrentItem(i2);
        return true;
    }
}
