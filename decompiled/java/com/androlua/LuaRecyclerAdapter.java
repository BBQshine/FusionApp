package com.androlua;

import android.annotation.SuppressLint;
import android.content.res.Resources;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Message;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Animation;
import android.widget.Filter;
import android.widget.Filterable;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.FragmentActivity;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.luajava.LuaException;
import com.luajava.LuaFunction;
import com.luajava.LuaJavaAPI;
import com.luajava.LuaObject;
import com.luajava.LuaState;
import com.luajava.LuaTable;
import java.io.File;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import net.fusionapp.core.FusionApp;
import net.fusionapp.core.R;

/* loaded from: classes.dex */
public class LuaRecyclerAdapter extends RecyclerView.Adapter<LuaViewHolder> implements Filterable {
    private LuaState L;
    private LuaFunction<?> insert;
    private HashMap<String, Boolean> loaded;
    private LuaFunction<View> loadlayout;
    private AdapterInterface mAdapterInterface;
    private HashMap<View, Animation> mAnimCache;
    private LuaFunction<Animation> mAnimationUtil;
    private String mClickViewId;
    private LuaTable<Integer, LuaTable<String, Object>> mData;
    private Drawable mDraw;
    private ArrayFilter mFilter;
    private FusionApp mFusionApp;

    @SuppressLint({"HandlerLeak"})
    private final Handler mHandler;
    private LuaTable mLayout;
    private LuaFunction mLuaFilter;
    private LuaContext mLuaSupport;
    private boolean mNotifyOnChange;
    private OnItemClickListener mOnItemClickListener;
    private OnItemLongClickListener mOnItemLongClickListener;
    private CharSequence mPrefix;
    private Resources mRes;
    private HashMap<View, Boolean> mStyleCache;
    private LuaTable<String, Object> mTheme;
    private LuaFunction<?> remove;
    private boolean updateing;

    public interface AdapterInterface {
        void onBindViewHolder(LuaViewHolder luaViewHolder, int i2);
    }

    private class ArrayFilter extends Filter {
        private ArrayFilter() {
        }

        @Override // android.widget.Filter
        protected Filter.FilterResults performFiltering(CharSequence charSequence) {
            Filter.FilterResults filterResults = new Filter.FilterResults();
            LuaRecyclerAdapter.this.mPrefix = charSequence;
            if (LuaRecyclerAdapter.this.mData == null) {
                return filterResults;
            }
            if (LuaRecyclerAdapter.this.mLuaFilter != null) {
                LuaRecyclerAdapter.this.mHandler.sendEmptyMessage(1);
                return null;
            }
            filterResults.values = LuaRecyclerAdapter.this.mData;
            filterResults.count = LuaRecyclerAdapter.this.mData.size();
            return filterResults;
        }

        @Override // android.widget.Filter
        protected void publishResults(CharSequence charSequence, Filter.FilterResults filterResults) {
        }
    }

    static class LuaViewHolder extends RecyclerView.ViewHolder {
        public LuaObject tag;

        public LuaViewHolder(View view) {
            super(view);
        }

        public LuaObject getTag() {
            return this.tag;
        }

        public void setTag(LuaObject luaObject) {
            this.tag = luaObject;
        }
    }

    public interface OnItemClickListener {
        void onItemClick(LuaRecyclerAdapter luaRecyclerAdapter, View view, View view2, int i2);
    }

    public interface OnItemLongClickListener {
        boolean onItemLongClick(LuaRecyclerAdapter luaRecyclerAdapter, View view, View view2, int i2);
    }

    public LuaRecyclerAdapter(FusionApp fusionApp, LuaTable luaTable) {
        this(fusionApp, null, luaTable);
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: c, reason: merged with bridge method [inline-methods] */
    public /* synthetic */ void d(LuaViewHolder luaViewHolder, View view) {
        OnItemClickListener onItemClickListener = this.mOnItemClickListener;
        if (onItemClickListener != null) {
            onItemClickListener.onItemClick(this, luaViewHolder.itemView, view, luaViewHolder.getAdapterPosition());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: e, reason: merged with bridge method [inline-methods] */
    public /* synthetic */ boolean f(LuaViewHolder luaViewHolder, View view) {
        OnItemLongClickListener onItemLongClickListener = this.mOnItemLongClickListener;
        return onItemLongClickListener != null && onItemLongClickListener.onItemLongClick(this, luaViewHolder.itemView, view, luaViewHolder.getAdapterPosition());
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
                    Glide.with(this.mLuaSupport.getContext()).load2(obj).into(imageView);
                    return;
                }
                String valueOf = String.valueOf(obj);
                if (valueOf.startsWith("/") && this.mFusionApp.getLoader() != null) {
                    File file = new File(this.mLuaSupport.getFusionDir() + valueOf);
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
            this.mLuaSupport.sendError("setHelper", e2);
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

    public void chageData() {
        super.notifyDataSetChanged();
        if (this.updateing) {
            return;
        }
        this.updateing = true;
        new Handler().postDelayed(new Runnable() { // from class: com.androlua.LuaRecyclerAdapter.1
            @Override // java.lang.Runnable
            public void run() {
                LuaRecyclerAdapter.this.updateing = false;
            }
        }, 500L);
    }

    public void clear() {
        this.mData.clear();
        if (this.mNotifyOnChange) {
            notifyDataSetChanged();
        }
    }

    public void filter(CharSequence charSequence) {
        getFilter().filter(charSequence);
    }

    public LuaTable<Integer, LuaTable<String, Object>> getData() {
        return this.mData;
    }

    @Override // android.widget.Filterable
    public Filter getFilter() {
        if (this.mFilter == null) {
            this.mFilter = new ArrayFilter();
        }
        return this.mFilter;
    }

    @Override // androidx.recyclerview.widget.RecyclerView.Adapter
    public int getItemCount() {
        return this.mData.length();
    }

    @Override // androidx.recyclerview.widget.RecyclerView.Adapter
    public long getItemId(int i2) {
        return i2 + 1;
    }

    @Override // androidx.recyclerview.widget.RecyclerView.Adapter
    public int getItemViewType(int i2) {
        return i2;
    }

    public void insert(int i2, LuaTable<String, Object> luaTable) {
        this.insert.call(this.mData, Integer.valueOf(i2 + 1), luaTable);
        if (this.mNotifyOnChange) {
            chageData();
        }
    }

    public void remove(int i2) {
        this.remove.call(this.mData, Integer.valueOf(i2 + 1));
        if (this.mNotifyOnChange) {
            notifyDataSetChanged();
        }
    }

    public void setAdapterInterface(AdapterInterface adapterInterface) {
        this.mAdapterInterface = adapterInterface;
    }

    public void setAnimation(LuaFunction<Animation> luaFunction) {
        setAnimationUtil(luaFunction);
    }

    public void setAnimationUtil(LuaFunction<Animation> luaFunction) {
        this.mAnimCache.clear();
        this.mAnimationUtil = luaFunction;
    }

    public void setClickViewId(String str) {
        this.mClickViewId = str;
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

    public void setOnItemClickListener(OnItemClickListener onItemClickListener) {
        this.mOnItemClickListener = onItemClickListener;
    }

    public void setOnItemLongClickListener(OnItemLongClickListener onItemLongClickListener) {
        this.mOnItemLongClickListener = onItemLongClickListener;
    }

    public void setStyle(LuaTable<String, Object> luaTable) {
        this.mStyleCache.clear();
        this.mTheme = luaTable;
    }

    public LuaRecyclerAdapter(FusionApp fusionApp, LuaTable<Integer, LuaTable<String, Object>> luaTable, LuaTable luaTable2) {
        this.loaded = new HashMap<>();
        this.mStyleCache = new HashMap<>();
        this.mAnimCache = new HashMap<>();
        this.mNotifyOnChange = true;
        this.mClickViewId = null;
        this.mHandler = new Handler() { // from class: com.androlua.LuaRecyclerAdapter.2
            @Override // android.os.Handler
            public void handleMessage(Message message) {
                if (message.what == 0) {
                    LuaRecyclerAdapter.this.notifyDataSetChanged();
                    return;
                }
                try {
                    LuaTable luaTable3 = new LuaTable(LuaRecyclerAdapter.this.mData.getLuaState());
                    LuaRecyclerAdapter.this.mLuaFilter.call(LuaRecyclerAdapter.this.mData, luaTable3, LuaRecyclerAdapter.this.mPrefix);
                    LuaRecyclerAdapter.this.mData = luaTable3;
                    LuaRecyclerAdapter.this.notifyDataSetChanged();
                } catch (LuaException e2) {
                    e2.printStackTrace();
                    LuaRecyclerAdapter.this.mLuaSupport.sendError("performFiltering", e2);
                }
            }
        };
        this.mFusionApp = fusionApp;
        LuaContext luaSupport = fusionApp.getLuaSupport();
        this.mLuaSupport = luaSupport;
        this.mLayout = luaTable2;
        this.mRes = luaSupport.getContext().getResources();
        this.mDraw = ContextCompat.getDrawable(fusionApp.getActivity(), R.drawable.ic_error_red_32dp);
        LuaState luaState = this.mLuaSupport.getLuaState();
        this.L = luaState;
        this.mData = luaTable == null ? new LuaTable<>(luaState) : luaTable;
        this.loadlayout = this.L.getLuaObject("loadlayout").getFunction();
        this.insert = this.L.getLuaObject("table").getField("insert").getFunction();
        this.remove = this.L.getLuaObject("table").getField("remove").getFunction();
        this.L.newTable();
        this.loadlayout.call(this.mLayout, this.L.getLuaObject(-1), ViewGroup.class);
        this.L.pop(1);
    }

    /* JADX WARN: Removed duplicated region for block: B:28:0x0095  */
    /* JADX WARN: Removed duplicated region for block: B:43:0x00b6  */
    /* JADX WARN: Removed duplicated region for block: B:46:0x00bc  */
    /* JADX WARN: Removed duplicated region for block: B:49:0x00d2  */
    /* JADX WARN: Removed duplicated region for block: B:52:? A[RETURN, SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:53:0x00a0 A[EXC_TOP_SPLITTER, SYNTHETIC] */
    @Override // androidx.recyclerview.widget.RecyclerView.Adapter
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    public void onBindViewHolder(@androidx.annotation.NonNull final com.androlua.LuaRecyclerAdapter.LuaViewHolder r10, int r11) {
        /*
            r9 = this;
            android.view.View r0 = r10.itemView
            com.luajava.LuaObject r1 = r10.getTag()
            com.luajava.LuaTable<java.lang.Integer, com.luajava.LuaTable<java.lang.String, java.lang.Object>> r2 = r9.mData
            int r3 = r11 + 1
            java.lang.Integer r3 = java.lang.Integer.valueOf(r3)
            java.lang.Object r2 = r2.get(r3)
            com.luajava.LuaTable r2 = (com.luajava.LuaTable) r2
            java.util.Set r2 = r2.entrySet()
            java.util.Iterator r2 = r2.iterator()
        L1c:
            boolean r3 = r2.hasNext()
            if (r3 == 0) goto L64
            java.lang.Object r3 = r2.next()
            java.util.Map$Entry r3 = (java.util.Map.Entry) r3
            java.lang.Object r4 = r3.getKey()     // Catch: java.lang.Exception -> L59
            java.lang.String r4 = (java.lang.String) r4     // Catch: java.lang.Exception -> L59
            java.lang.Object r3 = r3.getValue()     // Catch: java.lang.Exception -> L59
            com.luajava.LuaObject r5 = r1.getField(r4)     // Catch: java.lang.Exception -> L59
            boolean r6 = r5.isJavaObject()     // Catch: java.lang.Exception -> L59
            if (r6 == 0) goto L1c
            com.luajava.LuaTable<java.lang.String, java.lang.Object> r6 = r9.mTheme     // Catch: java.lang.Exception -> L59
            if (r6 == 0) goto L4f
            java.lang.Object r6 = r5.getObject()     // Catch: java.lang.Exception -> L59
            android.view.View r6 = (android.view.View) r6     // Catch: java.lang.Exception -> L59
            com.luajava.LuaTable<java.lang.String, java.lang.Object> r7 = r9.mTheme     // Catch: java.lang.Exception -> L59
            java.lang.Object r4 = r7.get(r4)     // Catch: java.lang.Exception -> L59
            r9.setHelper(r6, r4)     // Catch: java.lang.Exception -> L59
        L4f:
            java.lang.Object r4 = r5.getObject()     // Catch: java.lang.Exception -> L59
            android.view.View r4 = (android.view.View) r4     // Catch: java.lang.Exception -> L59
            r9.setHelper(r4, r3)     // Catch: java.lang.Exception -> L59
            goto L1c
        L59:
            r3 = move-exception
            java.lang.String r3 = r3.getMessage()
            java.lang.String r4 = "lua"
            android.util.Log.i(r4, r3)
            goto L1c
        L64:
            com.luajava.LuaFunction<android.view.animation.Animation> r2 = r9.mAnimationUtil
            if (r2 == 0) goto L9b
            if (r0 == 0) goto L9b
            java.util.HashMap<android.view.View, android.view.animation.Animation> r2 = r9.mAnimCache
            java.lang.Object r2 = r2.get(r0)
            android.view.animation.Animation r2 = (android.view.animation.Animation) r2
            if (r2 != 0) goto L93
            com.luajava.LuaFunction<android.view.animation.Animation> r3 = r9.mAnimationUtil     // Catch: java.lang.Exception -> L87
            r4 = 0
            java.lang.Object[] r4 = new java.lang.Object[r4]     // Catch: java.lang.Exception -> L87
            java.lang.Object r3 = r3.call(r4)     // Catch: java.lang.Exception -> L87
            android.view.animation.Animation r3 = (android.view.animation.Animation) r3     // Catch: java.lang.Exception -> L87
            java.util.HashMap<android.view.View, android.view.animation.Animation> r2 = r9.mAnimCache     // Catch: java.lang.Exception -> L85
            r2.put(r0, r3)     // Catch: java.lang.Exception -> L85
            goto L92
        L85:
            r2 = move-exception
            goto L8b
        L87:
            r3 = move-exception
            r8 = r3
            r3 = r2
            r2 = r8
        L8b:
            com.androlua.LuaContext r4 = r9.mLuaSupport
            java.lang.String r5 = "setAnimation"
            r4.sendError(r5, r2)
        L92:
            r2 = r3
        L93:
            if (r2 == 0) goto L9b
            r0.clearAnimation()
            r0.startAnimation(r2)
        L9b:
            r0 = 0
            java.lang.String r2 = r9.mClickViewId
            if (r2 == 0) goto Lb4
            com.luajava.LuaObject r1 = r1.getField(r2)     // Catch: java.lang.Exception -> Lb0
            if (r1 == 0) goto Lb4
            java.lang.Object r1 = r1.getObject()     // Catch: java.lang.Exception -> Lb0
            boolean r2 = r1 instanceof android.view.View     // Catch: java.lang.Exception -> Lb0
            if (r2 == 0) goto Lb4
            r0 = r1
            goto Lb4
        Lb0:
            r1 = move-exception
            r1.printStackTrace()
        Lb4:
            if (r0 != 0) goto Lb8
            android.view.View r0 = r10.itemView
        Lb8:
            boolean r1 = r0 instanceof android.view.View
            if (r1 == 0) goto Lce
            android.view.View r0 = (android.view.View) r0
            com.androlua.a r1 = new com.androlua.a
            r1.<init>()
            r0.setOnClickListener(r1)
            com.androlua.b r1 = new com.androlua.b
            r1.<init>()
            r0.setOnLongClickListener(r1)
        Lce:
            com.androlua.LuaRecyclerAdapter$AdapterInterface r0 = r9.mAdapterInterface
            if (r0 == 0) goto Ld5
            r0.onBindViewHolder(r10, r11)
        Ld5:
            return
        */
        throw new UnsupportedOperationException("Method not decompiled: com.androlua.LuaRecyclerAdapter.onBindViewHolder(com.androlua.LuaRecyclerAdapter$LuaViewHolder, int):void");
    }

    /* JADX WARN: Removed duplicated region for block: B:24:0x00cd  */
    @Override // androidx.recyclerview.widget.RecyclerView.Adapter
    @androidx.annotation.NonNull
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    public com.androlua.LuaRecyclerAdapter.LuaViewHolder onCreateViewHolder(android.view.ViewGroup r8, int r9) {
        /*
            r7 = this;
            r8 = 0
            r0 = 1
            r1 = 0
            com.luajava.LuaState r2 = r7.L     // Catch: com.luajava.LuaException -> L49
            r2.newTable()     // Catch: com.luajava.LuaException -> L49
            com.luajava.LuaState r2 = r7.L     // Catch: com.luajava.LuaException -> L49
            r3 = -1
            com.luajava.LuaObject r1 = r2.getLuaObject(r3)     // Catch: com.luajava.LuaException -> L49
            com.luajava.LuaState r2 = r7.L     // Catch: com.luajava.LuaException -> L49
            r2.pop(r0)     // Catch: com.luajava.LuaException -> L49
            com.luajava.LuaFunction<android.view.View> r2 = r7.loadlayout     // Catch: com.luajava.LuaException -> L49
            r3 = 3
            java.lang.Object[] r3 = new java.lang.Object[r3]     // Catch: com.luajava.LuaException -> L49
            com.luajava.LuaTable r4 = r7.mLayout     // Catch: com.luajava.LuaException -> L49
            r3[r8] = r4     // Catch: com.luajava.LuaException -> L49
            r3[r0] = r1     // Catch: com.luajava.LuaException -> L49
            r4 = 2
            java.lang.Class<android.view.ViewGroup> r5 = android.view.ViewGroup.class
            r3[r4] = r5     // Catch: com.luajava.LuaException -> L49
            java.lang.Object r2 = r2.call(r3)     // Catch: com.luajava.LuaException -> L49
            android.view.View r2 = (android.view.View) r2     // Catch: com.luajava.LuaException -> L49
            java.lang.String r3 = "fa2"
            java.lang.StringBuilder r4 = new java.lang.StringBuilder     // Catch: com.luajava.LuaException -> L49
            r4.<init>()     // Catch: com.luajava.LuaException -> L49
            java.lang.String r5 = "holder:"
            r4.append(r5)     // Catch: com.luajava.LuaException -> L49
            java.lang.Class r5 = r1.getClass()     // Catch: com.luajava.LuaException -> L49
            java.lang.String r5 = r5.getSimpleName()     // Catch: com.luajava.LuaException -> L49
            r4.append(r5)     // Catch: com.luajava.LuaException -> L49
            java.lang.String r4 = r4.toString()     // Catch: com.luajava.LuaException -> L49
            android.util.Log.d(r3, r4)     // Catch: com.luajava.LuaException -> L49
            goto L54
        L49:
            android.view.View r2 = new android.view.View
            com.androlua.LuaContext r3 = r7.mLuaSupport
            android.content.Context r3 = r3.getContext()
            r2.<init>(r3)
        L54:
            com.luajava.LuaTable<java.lang.Integer, com.luajava.LuaTable<java.lang.String, java.lang.Object>> r3 = r7.mData
            int r4 = r9 + 1
            java.lang.Integer r4 = java.lang.Integer.valueOf(r4)
            java.lang.Object r3 = r3.get(r4)
            com.luajava.LuaTable r3 = (com.luajava.LuaTable) r3
            if (r3 != 0) goto L80
            java.lang.StringBuilder r8 = new java.lang.StringBuilder
            r8.<init>()
            r8.append(r9)
            java.lang.String r9 = " is null"
            r8.append(r9)
            java.lang.String r8 = r8.toString()
            java.lang.String r9 = "lua"
            android.util.Log.i(r9, r8)
            com.androlua.LuaRecyclerAdapter$LuaViewHolder r8 = new com.androlua.LuaRecyclerAdapter$LuaViewHolder
            r8.<init>(r2)
            return r8
        L80:
            java.util.HashMap<android.view.View, java.lang.Boolean> r9 = r7.mStyleCache
            java.lang.Object r9 = r9.get(r2)
            if (r9 != 0) goto L89
            goto L8a
        L89:
            r0 = r8
        L8a:
            if (r0 == 0) goto L93
            java.util.HashMap<android.view.View, java.lang.Boolean> r9 = r7.mStyleCache
            java.lang.Boolean r0 = java.lang.Boolean.TRUE
            r9.put(r2, r0)
        L93:
            boolean r9 = r7.updateing
            if (r9 == 0) goto L9d
            com.androlua.LuaRecyclerAdapter$LuaViewHolder r8 = new com.androlua.LuaRecyclerAdapter$LuaViewHolder
            r8.<init>(r2)
            return r8
        L9d:
            com.luajava.LuaFunction<android.view.animation.Animation> r9 = r7.mAnimationUtil
            if (r9 == 0) goto Ld3
            if (r2 == 0) goto Ld3
            java.util.HashMap<android.view.View, android.view.animation.Animation> r9 = r7.mAnimCache
            java.lang.Object r9 = r9.get(r2)
            android.view.animation.Animation r9 = (android.view.animation.Animation) r9
            if (r9 != 0) goto Lcb
            com.luajava.LuaFunction<android.view.animation.Animation> r0 = r7.mAnimationUtil     // Catch: java.lang.Exception -> Lbf
            java.lang.Object[] r8 = new java.lang.Object[r8]     // Catch: java.lang.Exception -> Lbf
            java.lang.Object r8 = r0.call(r8)     // Catch: java.lang.Exception -> Lbf
            android.view.animation.Animation r8 = (android.view.animation.Animation) r8     // Catch: java.lang.Exception -> Lbf
            java.util.HashMap<android.view.View, android.view.animation.Animation> r9 = r7.mAnimCache     // Catch: java.lang.Exception -> Lbd
            r9.put(r2, r8)     // Catch: java.lang.Exception -> Lbd
            goto Lca
        Lbd:
            r9 = move-exception
            goto Lc3
        Lbf:
            r8 = move-exception
            r6 = r9
            r9 = r8
            r8 = r6
        Lc3:
            com.androlua.LuaContext r0 = r7.mLuaSupport
            java.lang.String r3 = "setAnimation"
            r0.sendError(r3, r9)
        Lca:
            r9 = r8
        Lcb:
            if (r9 == 0) goto Ld3
            r2.clearAnimation()
            r2.startAnimation(r9)
        Ld3:
            com.androlua.LuaRecyclerAdapter$LuaViewHolder r8 = new com.androlua.LuaRecyclerAdapter$LuaViewHolder
            r8.<init>(r2)
            r8.setTag(r1)
            return r8
        */
        throw new UnsupportedOperationException("Method not decompiled: com.androlua.LuaRecyclerAdapter.onCreateViewHolder(android.view.ViewGroup, int):com.androlua.LuaRecyclerAdapter$LuaViewHolder");
    }
}
