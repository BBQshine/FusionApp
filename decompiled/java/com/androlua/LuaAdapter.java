package com.androlua;

import android.annotation.SuppressLint;
import android.content.res.Resources;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Message;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Animation;
import android.widget.AbsListView;
import android.widget.BaseAdapter;
import android.widget.Filter;
import android.widget.Filterable;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.fragment.app.FragmentActivity;
import com.bumptech.glide.Glide;
import com.luajava.LuaException;
import com.luajava.LuaFunction;
import com.luajava.LuaJavaAPI;
import com.luajava.LuaState;
import com.luajava.LuaTable;
import java.io.File;
import java.io.IOException;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import net.fusionapp.core.FusionApp;

/* loaded from: classes.dex */
public class LuaAdapter extends BaseAdapter implements Filterable {
    private LuaState L;
    private LuaFunction insert;
    private HashMap<String, Boolean> loaded;
    private LuaFunction<View> loadlayout;
    private HashMap<View, Animation> mAnimCache;
    private LuaFunction<Animation> mAnimationUtil;
    private final LuaTable<Integer, LuaTable<String, Object>> mBaseData;
    private LuaContext mContext;
    private LuaTable<Integer, LuaTable<String, Object>> mData;
    private BitmapDrawable mDraw;
    private ArrayFilter mFilter;
    private FusionApp mFusionApp;

    @SuppressLint({"HandlerLeak"})
    private Handler mHandler;
    private LuaTable mLayout;
    private final Object mLock;
    private LuaFunction mLuaFilter;
    private boolean mNotifyOnChange;
    private CharSequence mPrefix;
    private Resources mRes;
    private HashMap<View, Boolean> mStyleCache;
    private LuaTable<String, Object> mTheme;
    private LuaFunction remove;
    private boolean updateing;

    private class ArrayFilter extends Filter {
        private ArrayFilter() {
        }

        @Override // android.widget.Filter
        protected Filter.FilterResults performFiltering(CharSequence charSequence) {
            Filter.FilterResults filterResults = new Filter.FilterResults();
            LuaAdapter.this.mPrefix = charSequence;
            if (LuaAdapter.this.mData == null) {
                return filterResults;
            }
            if (LuaAdapter.this.mLuaFilter != null) {
                LuaAdapter.this.mHandler.sendEmptyMessage(1);
                return null;
            }
            filterResults.values = LuaAdapter.this.mData;
            filterResults.count = LuaAdapter.this.mData.size();
            return filterResults;
        }

        @Override // android.widget.Filter
        protected void publishResults(CharSequence charSequence, Filter.FilterResults filterResults) {
        }
    }

    private class AsyncLoader extends Thread {
        private LuaContext mContext;
        private String mPath;

        private AsyncLoader() {
        }

        public Drawable getBitmap(LuaContext luaContext, String str) {
            this.mContext = luaContext;
            this.mPath = str;
            if (!str.toLowerCase().startsWith("http://") && !str.toLowerCase().startsWith("https://")) {
                return new BitmapDrawable(LuaAdapter.this.mRes, LuaBitmap.getBitmap(luaContext, str));
            }
            if (LuaBitmap.checkCache(luaContext, str)) {
                return new BitmapDrawable(LuaAdapter.this.mRes, LuaBitmap.getBitmap(luaContext, str));
            }
            if (!LuaAdapter.this.loaded.containsKey(this.mPath)) {
                start();
                LuaAdapter.this.loaded.put(this.mPath, Boolean.TRUE);
            }
            return new LoadingDrawable(this.mContext.getContext());
        }

        @Override // java.lang.Thread, java.lang.Runnable
        public void run() {
            try {
                LuaBitmap.getBitmap(this.mContext, this.mPath);
                LuaAdapter.this.mHandler.sendEmptyMessage(0);
            } catch (IOException e2) {
                this.mContext.sendError("AsyncLoader", e2);
            }
        }
    }

    public LuaAdapter(LuaContext luaContext, LuaTable luaTable) {
        this(luaContext, (LuaTable<Integer, LuaTable<String, Object>>) null, luaTable);
    }

    private int javaSetListener(Object obj, String str, Object obj2) {
        Iterator<Method> it2 = LuaJavaAPI.getMethod(obj.getClass(), "setOn" + str.substring(2) + "Listener", false).iterator();
        while (it2.hasNext()) {
            Method next = it2.next();
            Class<?>[] parameterTypes = next.getParameterTypes();
            if (parameterTypes.length == 1 && parameterTypes[0].isInterface()) {
                this.L.newTable();
                this.L.pushObjectValue(obj2);
                this.L.setField(-2, str);
                try {
                    next.invoke(obj, this.L.getLuaObject(-1).createProxy(parameterTypes[0]));
                    return 1;
                } catch (Exception e2) {
                    throw new LuaException(e2);
                }
            }
        }
        return 0;
    }

    private int javaSetMethod(Object obj, String str, Object obj2) {
        if (Character.isLowerCase(str.charAt(0))) {
            str = Character.toUpperCase(str.charAt(0)) + str.substring(1);
        }
        Class<?> cls = obj2.getClass();
        StringBuilder sb = new StringBuilder();
        Iterator<Method> it2 = LuaJavaAPI.getMethod(obj.getClass(), "set" + str, false).iterator();
        while (it2.hasNext()) {
            Method next = it2.next();
            Class<?>[] parameterTypes = next.getParameterTypes();
            if (parameterTypes.length == 1) {
                if (parameterTypes[0].isPrimitive()) {
                    try {
                        if (!(obj2 instanceof Double) && !(obj2 instanceof Float)) {
                            if (!(obj2 instanceof Long) && !(obj2 instanceof Integer)) {
                                if (obj2 instanceof Boolean) {
                                    next.invoke(obj, (Boolean) obj2);
                                    return 1;
                                }
                            }
                            next.invoke(obj, LuaState.convertLuaNumber(Long.valueOf(((Number) obj2).longValue()), parameterTypes[0]));
                            return 1;
                        }
                        next.invoke(obj, LuaState.convertLuaNumber(Double.valueOf(((Number) obj2).doubleValue()), parameterTypes[0]));
                        return 1;
                    } catch (Exception e2) {
                        sb.append(e2.getMessage());
                        sb.append("\n");
                    }
                } else if (parameterTypes[0].isAssignableFrom(cls)) {
                    try {
                        next.invoke(obj, obj2);
                        return 1;
                    } catch (Exception e3) {
                        sb.append(e3.getMessage());
                        sb.append("\n");
                    }
                } else {
                    continue;
                }
            }
        }
        if (sb.length() <= 0) {
            throw new LuaException("Invalid setter " + str + " is not a method.\n");
        }
        throw new LuaException("Invalid setter " + str + ". Invalid Parameters.\n" + sb.toString() + cls.toString());
    }

    private int javaSetter(Object obj, String str, Object obj2) {
        return (str.length() > 2 && str.substring(0, 2).equals("on") && (obj2 instanceof LuaFunction)) ? javaSetListener(obj, str, obj2) : javaSetMethod(obj, str, obj2);
    }

    private void setFields(View view, LuaTable<String, Object> luaTable) {
        for (Map.Entry<String, Object> entry : luaTable.entrySet()) {
            String key = entry.getKey();
            Object value = entry.getValue();
            if (key.toLowerCase().equals("src")) {
                setHelper(view, value);
            } else {
                javaSetter(view, key, value);
            }
        }
    }

    private void setHelper(View view, Object obj) {
        try {
            if (obj instanceof LuaTable) {
                setFields(view, (LuaTable) obj);
                return;
            }
            if (view instanceof TextView) {
                if (obj instanceof CharSequence) {
                    ((TextView) view).setText((CharSequence) obj);
                    return;
                } else {
                    ((TextView) view).setText(obj.toString());
                    return;
                }
            }
            if (view instanceof ImageView) {
                ImageView imageView = (ImageView) view;
                if (obj instanceof Number) {
                    imageView.setImageResource(((Number) obj).intValue());
                    return;
                }
                if (!(obj instanceof String) && !(obj instanceof File)) {
                    Glide.with((FragmentActivity) this.mFusionApp.getActivity()).load2(obj).into(imageView);
                    return;
                }
                String valueOf = String.valueOf(obj);
                if (valueOf.startsWith("/") && this.mFusionApp.getLoader() != null) {
                    File file = new File(this.mFusionApp.getLuaSupport().getFusionDir() + valueOf);
                    File file2 = new File(this.mFusionApp.getLoader().getImagesDir(valueOf));
                    if (file.exists()) {
                        valueOf = file.getAbsolutePath();
                    } else if (file2.exists()) {
                        valueOf = file2.getAbsolutePath();
                    }
                }
                Glide.with((FragmentActivity) this.mFusionApp.getActivity()).load2(valueOf).into(imageView);
            }
        } catch (Exception e2) {
            this.mContext.sendError("setHelper", e2);
        }
    }

    public void add(LuaTable<String, Object> luaTable) {
        this.insert.call(this.mBaseData, luaTable);
        if (this.mNotifyOnChange) {
            notifyDataSetChanged();
        }
    }

    public void addAll(LuaTable<Integer, LuaTable<String, Object>> luaTable) {
        int length = luaTable.length();
        for (int i2 = 1; i2 <= length; i2++) {
            this.insert.call(this.mBaseData, luaTable.get(Integer.valueOf(i2)));
        }
        if (this.mNotifyOnChange) {
            notifyDataSetChanged();
        }
    }

    public void clear() {
        this.mBaseData.clear();
        if (this.mNotifyOnChange) {
            notifyDataSetChanged();
        }
    }

    public void filter(CharSequence charSequence) {
        getFilter().filter(charSequence);
    }

    @Override // android.widget.Adapter
    public int getCount() {
        return this.mData.length();
    }

    public LuaTable<Integer, LuaTable<String, Object>> getData() {
        return this.mData;
    }

    @Override // android.widget.BaseAdapter, android.widget.SpinnerAdapter
    public View getDropDownView(int i2, View view, ViewGroup viewGroup) {
        return getView(i2, view, viewGroup);
    }

    @Override // android.widget.Filterable
    public Filter getFilter() {
        if (this.mFilter == null) {
            this.mFilter = new ArrayFilter();
        }
        return this.mFilter;
    }

    @Override // android.widget.Adapter
    public Object getItem(int i2) {
        return this.mData.get(Integer.valueOf(i2 + 1));
    }

    @Override // android.widget.Adapter
    public long getItemId(int i2) {
        return i2 + 1;
    }

    /* JADX WARN: Removed duplicated region for block: B:45:0x0100  */
    @Override // android.widget.Adapter
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    public android.view.View getView(int r10, android.view.View r11, android.view.ViewGroup r12) {
        /*
            Method dump skipped, instructions count: 263
            To view this dump add '--comments-level debug' option
        */
        throw new UnsupportedOperationException("Method not decompiled: com.androlua.LuaAdapter.getView(int, android.view.View, android.view.ViewGroup):android.view.View");
    }

    public void insert(int i2, LuaTable<String, Object> luaTable) {
        this.insert.call(this.mBaseData, Integer.valueOf(i2 + 1), luaTable);
        if (this.mNotifyOnChange) {
            notifyDataSetChanged();
        }
    }

    @Override // android.widget.BaseAdapter
    public void notifyDataSetChanged() {
        super.notifyDataSetChanged();
        if (this.updateing) {
            return;
        }
        this.updateing = true;
        new Handler().postDelayed(new Runnable() { // from class: com.androlua.LuaAdapter.2
            @Override // java.lang.Runnable
            public void run() {
                LuaAdapter.this.updateing = false;
            }
        }, 500L);
    }

    public void remove(int i2) {
        this.remove.call(this.mBaseData, Integer.valueOf(i2 + 1));
        if (this.mNotifyOnChange) {
            notifyDataSetChanged();
        }
    }

    public void setAnimation(LuaFunction<Animation> luaFunction) {
        setAnimationUtil(luaFunction);
    }

    public void setAnimationUtil(LuaFunction<Animation> luaFunction) {
        this.mAnimCache.clear();
        this.mAnimationUtil = luaFunction;
    }

    public void setFilter(LuaFunction luaFunction) {
        this.mLuaFilter = luaFunction;
    }

    public void setNotifyOnChange(boolean z) {
        this.mNotifyOnChange = z;
        if (z) {
            notifyDataSetChanged();
        }
    }

    public void setStyle(LuaTable<String, Object> luaTable) {
        this.mStyleCache.clear();
        this.mTheme = luaTable;
    }

    public LuaAdapter(FusionApp fusionApp, LuaTable luaTable) {
        this(fusionApp.getLuaSupport(), (LuaTable<Integer, LuaTable<String, Object>>) null, luaTable);
        this.mFusionApp = fusionApp;
    }

    public LuaAdapter(FusionApp fusionApp, LuaTable<Integer, LuaTable<String, Object>> luaTable, LuaTable luaTable2) {
        this(fusionApp.getLuaSupport(), luaTable, luaTable2);
        this.mFusionApp = fusionApp;
    }

    public LuaAdapter(LuaContext luaContext, LuaTable<Integer, LuaTable<String, Object>> luaTable, LuaTable luaTable2) {
        this.mLock = new Object();
        this.mAnimCache = new HashMap<>();
        this.mStyleCache = new HashMap<>();
        this.mNotifyOnChange = true;
        this.mHandler = new Handler() { // from class: com.androlua.LuaAdapter.1
            @Override // android.os.Handler
            public void handleMessage(Message message) {
                if (message.what == 0) {
                    LuaAdapter.this.notifyDataSetChanged();
                    return;
                }
                try {
                    LuaTable luaTable3 = new LuaTable(LuaAdapter.this.mData.getLuaState());
                    LuaAdapter.this.mLuaFilter.call(LuaAdapter.this.mBaseData, luaTable3, LuaAdapter.this.mPrefix);
                    LuaAdapter.this.mData = luaTable3;
                    LuaAdapter.this.notifyDataSetChanged();
                } catch (LuaException e2) {
                    e2.printStackTrace();
                    LuaAdapter.this.mContext.sendError("performFiltering", e2);
                }
            }
        };
        this.loaded = new HashMap<>();
        this.mContext = luaContext;
        this.mLayout = luaTable2;
        this.mRes = luaContext.getContext().getResources();
        LuaState luaState = luaContext.getLuaState();
        this.L = luaState;
        luaTable = luaTable == null ? new LuaTable<>(luaState) : luaTable;
        this.mData = luaTable;
        this.mBaseData = luaTable;
        this.loadlayout = this.L.getLuaObject("loadlayout").getFunction();
        this.insert = this.L.getLuaObject("table").getField("insert").getFunction();
        this.remove = this.L.getLuaObject("table").getField("remove").getFunction();
        this.L.newTable();
        this.loadlayout.call(this.mLayout, this.L.getLuaObject(-1), AbsListView.class);
        this.L.pop(1);
    }
}
