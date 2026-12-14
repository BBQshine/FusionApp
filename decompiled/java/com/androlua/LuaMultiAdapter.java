package com.androlua;

import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Message;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Animation;
import android.widget.AbsListView;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.TextView;
import com.luajava.LuaException;
import com.luajava.LuaFunction;
import com.luajava.LuaJavaAPI;
import com.luajava.LuaState;
import com.luajava.LuaTable;
import java.io.IOException;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import net.fusionapp.core.FusionApp;

/* loaded from: classes.dex */
public class LuaMultiAdapter extends BaseAdapter {
    private LuaState L;
    private LuaFunction insert;
    private LuaFunction<View> loadLayout;
    private HashMap<String, Boolean> loaded;
    private HashMap<View, Animation> mAnimCache;
    private LuaTable<Integer, LuaFunction<Animation>> mAnimationUtil;
    private LuaContext mContext;
    private LuaTable<Integer, LuaTable<String, Object>> mData;
    private BitmapDrawable mDraw;
    private Handler mHandler;
    private LuaTable<Integer, LuaTable> mLayout;
    private boolean mNotifyOnChange;
    private Resources mRes;
    private HashMap<View, Boolean> mStyleCache;
    private LuaTable<String, Object> mTheme;
    private LuaFunction remove;
    private boolean updateing;

    private class AsyncLoader extends Thread {
        private LuaContext mContext;
        private String mPath;

        private AsyncLoader() {
        }

        public Drawable getBitmap(LuaContext luaContext, String str) {
            this.mContext = luaContext;
            this.mPath = str;
            if (!str.toLowerCase().startsWith("http://") && !str.toLowerCase().startsWith("https://")) {
                return new BitmapDrawable(LuaMultiAdapter.this.mRes, LuaBitmap.getBitmap(luaContext, str));
            }
            if (LuaBitmap.checkCache(luaContext, str)) {
                return new BitmapDrawable(LuaMultiAdapter.this.mRes, LuaBitmap.getBitmap(luaContext, str));
            }
            if (!LuaMultiAdapter.this.loaded.containsKey(this.mPath)) {
                start();
                LuaMultiAdapter.this.loaded.put(this.mPath, Boolean.TRUE);
            }
            return new LoadingDrawable(this.mContext.getContext());
        }

        @Override // java.lang.Thread, java.lang.Runnable
        public void run() {
            try {
                LuaBitmap.getBitmap(this.mContext, this.mPath);
                LuaMultiAdapter.this.mHandler.sendEmptyMessage(0);
            } catch (IOException e2) {
                this.mContext.sendError("AsyncLoader", e2);
            }
        }
    }

    public LuaMultiAdapter(LuaContext luaContext, LuaTable luaTable) {
        this(luaContext, (LuaTable<Integer, LuaTable<String, Object>>) null, (LuaTable<Integer, LuaTable>) luaTable);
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
            } else if (view instanceof TextView) {
                if (obj instanceof CharSequence) {
                    ((TextView) view).setText((CharSequence) obj);
                } else {
                    ((TextView) view).setText(obj.toString());
                }
            } else if (view instanceof ImageView) {
                if (obj instanceof Bitmap) {
                    ((ImageView) view).setImageBitmap((Bitmap) obj);
                } else if (obj instanceof String) {
                    ((ImageView) view).setImageDrawable(new AsyncLoader().getBitmap(this.mContext, (String) obj));
                } else if (obj instanceof Drawable) {
                    ((ImageView) view).setImageDrawable((Drawable) obj);
                } else if (obj instanceof Number) {
                    ((ImageView) view).setImageResource(((Number) obj).intValue());
                }
            }
        } catch (Exception e2) {
            this.mContext.sendError("setHelper", e2);
        }
    }

    public void add(LuaTable<String, Object> luaTable) {
        this.insert.call(this.mData, luaTable);
        if (this.mNotifyOnChange) {
            notifyDataSetChanged();
        }
    }

    public void addAll(LuaTable<Integer, LuaTable<String, Object>> luaTable) {
        int length = luaTable.length();
        for (int i2 = 1; i2 <= length; i2++) {
            this.insert.call(this.mData, luaTable.get(Integer.valueOf(i2)));
        }
        if (this.mNotifyOnChange) {
            notifyDataSetChanged();
        }
    }

    public void clear() {
        this.mData.clear();
        if (this.mNotifyOnChange) {
            notifyDataSetChanged();
        }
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

    @Override // android.widget.Adapter
    public Object getItem(int i2) {
        return this.mData.get(Integer.valueOf(i2 + 1));
    }

    @Override // android.widget.Adapter
    public long getItemId(int i2) {
        return i2 + 1;
    }

    @Override // android.widget.BaseAdapter, android.widget.Adapter
    public int getItemViewType(int i2) {
        int intValue = ((Long) this.mData.get(Integer.valueOf(i2 + 1)).get("__type")).intValue() - 1;
        if (intValue < 0) {
            return 0;
        }
        return intValue;
    }

    /* JADX WARN: Removed duplicated region for block: B:54:0x0139  */
    @Override // android.widget.Adapter
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    public android.view.View getView(int r11, android.view.View r12, android.view.ViewGroup r13) {
        /*
            Method dump skipped, instructions count: 320
            To view this dump add '--comments-level debug' option
        */
        throw new UnsupportedOperationException("Method not decompiled: com.androlua.LuaMultiAdapter.getView(int, android.view.View, android.view.ViewGroup):android.view.View");
    }

    @Override // android.widget.BaseAdapter, android.widget.Adapter
    public int getViewTypeCount() {
        return this.mLayout.length();
    }

    public void insert(int i2, LuaTable<String, Object> luaTable) {
        this.insert.call(this.mData, Integer.valueOf(i2 + 1), luaTable);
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
        new Handler().postDelayed(new Runnable() { // from class: com.androlua.LuaMultiAdapter.2
            @Override // java.lang.Runnable
            public void run() {
                LuaMultiAdapter.this.updateing = false;
            }
        }, 500L);
    }

    public void remove(int i2) {
        this.remove.call(this.mData, Integer.valueOf(i2 + 1));
        if (this.mNotifyOnChange) {
            notifyDataSetChanged();
        }
    }

    public void setAnimation(LuaTable<Integer, LuaFunction<Animation>> luaTable) {
        setAnimationUtil(luaTable);
    }

    public void setAnimationUtil(LuaTable<Integer, LuaFunction<Animation>> luaTable) {
        this.mAnimCache.clear();
        this.mAnimationUtil = luaTable;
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

    public LuaMultiAdapter(FusionApp fusionApp, LuaTable luaTable) {
        this(fusionApp.getLuaSupport(), (LuaTable<Integer, LuaTable<String, Object>>) null, (LuaTable<Integer, LuaTable>) luaTable);
    }

    public LuaMultiAdapter(FusionApp fusionApp, LuaTable<Integer, LuaTable<String, Object>> luaTable, LuaTable<Integer, LuaTable> luaTable2) {
        this(fusionApp.getLuaSupport(), luaTable, luaTable2);
    }

    public LuaMultiAdapter(LuaContext luaContext, LuaTable<Integer, LuaTable<String, Object>> luaTable, LuaTable<Integer, LuaTable> luaTable2) {
        this.mAnimCache = new HashMap<>();
        this.mStyleCache = new HashMap<>();
        this.mNotifyOnChange = true;
        this.mHandler = new Handler() { // from class: com.androlua.LuaMultiAdapter.1
            @Override // android.os.Handler
            public void handleMessage(Message message) {
                LuaMultiAdapter.this.notifyDataSetChanged();
            }
        };
        this.loaded = new HashMap<>();
        this.mContext = luaContext;
        this.mLayout = luaTable2;
        this.mRes = luaContext.getContext().getResources();
        LuaState luaState = luaContext.getLuaState();
        this.L = luaState;
        this.mData = luaTable == null ? new LuaTable<>(luaState) : luaTable;
        this.loadLayout = this.L.getLuaObject("loadlayout").getFunction();
        this.insert = this.L.getLuaObject("table").getField("insert").getFunction();
        this.remove = this.L.getLuaObject("table").getField("remove").getFunction();
        int length = this.mLayout.length();
        for (int i2 = 1; i2 <= length; i2++) {
            this.L.newTable();
            this.loadLayout.call(this.mLayout.get(Integer.valueOf(i2)), this.L.getLuaObject(-1), AbsListView.class);
            this.L.pop(1);
        }
    }
}
