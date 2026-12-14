package net.fusionapp.ui.f.d;

import android.app.Application;
import android.content.res.TypedArray;
import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import java.util.ArrayList;
import net.fusionapp.R;
import net.fusionapp.g.j;
import net.fusionapp.ui.adapter.bean.ListItemBean;

/* compiled from: MineViewModel.java */
/* loaded from: classes2.dex */
public class b extends AndroidViewModel {
    private final MutableLiveData<ArrayList<ListItemBean>> a;

    public b(@NonNull Application application) {
        super(application);
        this.a = new MutableLiveData<>();
        TypedArray obtainTypedArray = getApplication().getResources().obtainTypedArray(R.array.mine_item_icons);
        String[] stringArray = getApplication().getResources().getStringArray(R.array.mine_item_titles);
        ArrayList<ListItemBean> arrayList = new ArrayList<>();
        int i2 = 0;
        for (String str : stringArray) {
            int i3 = i2 == 4 ? 2 : 1;
            ListItemBean listItemBean = new ListItemBean(i3);
            listItemBean.setIcon(obtainTypedArray.getDrawable(i2));
            listItemBean.setTitle(str);
            if (i3 == 2) {
                listItemBean.setChecked(j.a.c(application));
            }
            arrayList.add(listItemBean);
            i2++;
        }
        this.a.setValue(arrayList);
    }

    public LiveData<ArrayList<ListItemBean>> a() {
        return this.a;
    }

    public void b(ArrayList<ListItemBean> arrayList) {
        this.a.setValue(arrayList);
    }
}
