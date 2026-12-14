package com.androlua;

import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.Rect;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Message;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Animation;
import android.widget.AbsListView;
import android.widget.ArrayListAdapter;
import android.widget.ImageView;
import android.widget.TextView;
import com.luajava.LuaException;
import com.luajava.LuaObject;
import com.luajava.LuaState;
import java.io.IOException;
import java.util.HashMap;
import net.fusionapp.core.FusionApp;

/* loaded from: classes.dex */
public class LuaArrayAdapter extends ArrayListAdapter {
    private LuaState L;
    private HashMap<String, Boolean> loaded;
    private LuaObject loadlayout;
    private Animation mAnimation;
    private LuaContext mContext;
    private Drawable mDraw;
    private Handler mHandler;
    private Resources mRes;
    private LuaObject mResource;

    private class AsyncLoader extends Thread {
        private LuaContext mContext;
        private String mPath;

        private AsyncLoader() {
        }

        public Drawable getBitmap(LuaContext luaContext, String str) {
            this.mContext = luaContext;
            this.mPath = str;
            if (!str.toLowerCase().startsWith("http://") && !str.toLowerCase().startsWith("https://")) {
                return new BitmapDrawable(LuaArrayAdapter.this.mRes, LuaBitmap.getBitmap(luaContext, str));
            }
            if (LuaBitmap.checkCache(luaContext, str)) {
                return new BitmapDrawable(LuaArrayAdapter.this.mRes, LuaBitmap.getBitmap(luaContext, str));
            }
            if (!LuaArrayAdapter.this.loaded.containsKey(this.mPath)) {
                start();
                LuaArrayAdapter.this.loaded.put(this.mPath, Boolean.TRUE);
            }
            return new LoadingDrawable(this.mContext.getContext());
        }

        @Override // java.lang.Thread, java.lang.Runnable
        public void run() {
            try {
                LuaBitmap.getBitmap(this.mContext, this.mPath);
                LuaArrayAdapter.this.mHandler.sendEmptyMessage(0);
            } catch (IOException e2) {
                e2.printStackTrace();
                this.mContext.sendError("AsyncLoader", e2);
            }
        }
    }

    public LuaArrayAdapter(FusionApp fusionApp, LuaObject luaObject) {
        this(fusionApp.getLuaSupport(), luaObject, new String[0]);
    }

    /* JADX WARN: Multi-variable type inference failed */
    private void setHelper(View view, Object obj) {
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
            try {
                ImageView imageView = (ImageView) view;
                Drawable drawable = null;
                Object[] objArr = 0;
                if (obj instanceof Bitmap) {
                    drawable = new BitmapDrawable(this.mRes, (Bitmap) obj);
                } else if (obj instanceof String) {
                    drawable = new AsyncLoader().getBitmap(this.mContext, (String) obj);
                } else if (obj instanceof Drawable) {
                    drawable = (Drawable) obj;
                } else if (obj instanceof Number) {
                    drawable = this.mRes.getDrawable(((Number) obj).intValue());
                }
                imageView.setImageDrawable(drawable);
                if (drawable instanceof BitmapDrawable) {
                    Bitmap bitmap = ((BitmapDrawable) drawable).getBitmap();
                    int width = bitmap.getWidth();
                    int height = bitmap.getHeight();
                    if (imageView.getScaleType() == ImageView.ScaleType.FIT_XY) {
                        imageView.setLayoutParams(new ViewGroup.LayoutParams(this.mContext.getScreenWidth(), (int) ((this.mContext.getScreenWidth() * height) / width)));
                        return;
                    }
                    return;
                }
                if (drawable instanceof LoadingDrawable) {
                    imageView.setLayoutParams(new ViewGroup.LayoutParams(this.mContext.getScreenWidth(), this.mContext.getScreenWidth() / 4));
                } else if (drawable instanceof Drawable) {
                    Rect bounds = drawable.getBounds();
                    int width2 = bounds.width();
                    int height2 = bounds.height();
                    if (imageView.getScaleType() == ImageView.ScaleType.FIT_XY) {
                        imageView.setLayoutParams(new ViewGroup.LayoutParams(this.mContext.getScreenWidth(), (int) ((this.mContext.getScreenWidth() * height2) / width2)));
                    }
                }
            } catch (Exception e2) {
                Log.i("lua", e2.getMessage());
            }
        }
    }

    public Animation getAnimation() {
        return this.mAnimation;
    }

    @Override // android.widget.ArrayListAdapter, android.widget.BaseAdapter, android.widget.SpinnerAdapter
    public View getDropDownView(int i2, View view, ViewGroup viewGroup) {
        return getView(i2, view, viewGroup);
    }

    @Override // android.widget.ArrayListAdapter, android.widget.Adapter
    public View getView(int i2, View view, ViewGroup viewGroup) {
        if (view == null) {
            this.L.newTable();
            LuaObject luaObject = this.L.getLuaObject(-1);
            this.L.pop(1);
            try {
                view = (View) this.loadlayout.call(this.mResource, luaObject, AbsListView.class);
            } catch (LuaException unused) {
                return new View(this.mContext.getContext());
            }
        }
        setHelper(view, getItem(i2));
        Animation animation = this.mAnimation;
        if (animation != null) {
            view.startAnimation(animation);
        }
        return view;
    }

    public void setAnimation(Animation animation) {
        this.mAnimation = animation;
    }

    public LuaArrayAdapter(LuaContext luaContext, LuaObject luaObject) {
        this(luaContext, luaObject, new String[0]);
    }

    public LuaArrayAdapter(FusionApp fusionApp, LuaObject luaObject, Object[] objArr) {
        this(fusionApp.getLuaSupport(), luaObject, objArr);
    }

    public LuaArrayAdapter(LuaContext luaContext, LuaObject luaObject, Object[] objArr) {
        super(luaContext.getContext(), 0, objArr);
        this.mHandler = new Handler() { // from class: com.androlua.LuaArrayAdapter.1
            @Override // android.os.Handler
            public void handleMessage(Message message) {
                LuaArrayAdapter.this.notifyDataSetChanged();
            }
        };
        this.loaded = new HashMap<>();
        this.mContext = luaContext;
        this.mResource = luaObject;
        this.mRes = luaContext.getContext().getResources();
        LuaState luaState = luaContext.getLuaState();
        this.L = luaState;
        this.loadlayout = luaState.getLuaObject("loadlayout");
        this.L.newTable();
        this.loadlayout.call(this.mResource, this.L.getLuaObject(-1), AbsListView.class);
        this.L.pop(1);
    }
}
