package net.fusionapp.ui.f.d;

import android.app.Application;
import android.content.res.TypedArray;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import net.fusionapp.R;
import net.fusionapp.g.j;
import net.fusionapp.ui.adapter.bean.ListItemBean;

import java.util.ArrayList;

/**
 * "我的" tab list model, restored from fusionapp-libs.jar (formerly
 * net.fusionapp.ui.f.d.b). It is activity-scoped and survives configuration
 * changes, which is why MineNightModeSync refreshes the night-mode bean when
 * MineFragment resumes after the theme was changed elsewhere.
 */
public class b extends AndroidViewModel {

    private final MutableLiveData<ArrayList<ListItemBean>> a = new MutableLiveData<>();

    public b(@NonNull Application application) {
        super(application);
        TypedArray icons = getApplication().getResources()
                .obtainTypedArray(R.array.mine_item_icons);
        String[] titles = getApplication().getResources()
                .getStringArray(R.array.mine_item_titles);
        ArrayList<ListItemBean> items = new ArrayList<>();
        for (int i = 0; i < titles.length; i++) {
            int type = i == 4 ? ListItemBean.SWITCH : ListItemBean.TEXT;
            ListItemBean item = new ListItemBean(type);
            item.setIcon(icons.getDrawable(i));
            item.setTitle(titles[i]);
            if (type == ListItemBean.SWITCH) {
                item.setChecked(j.a.c(application));
            }
            items.add(item);
        }
        this.a.setValue(items);
    }

    public LiveData<ArrayList<ListItemBean>> a() {
        return this.a;
    }

    public void b(ArrayList<ListItemBean> list) {
        this.a.setValue(list);
    }
}
