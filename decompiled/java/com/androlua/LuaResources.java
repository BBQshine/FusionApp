package com.androlua;

import android.annotation.SuppressLint;
import android.annotation.TargetApi;
import android.content.res.AssetFileDescriptor;
import android.content.res.AssetManager;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.content.res.TypedArray;
import android.content.res.XmlResourceParser;
import android.graphics.Movie;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.util.AttributeSet;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import com.luajava.LuaMetaTable;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Objects;

@SuppressLint({"UseSparseArrays"})
/* loaded from: classes.dex */
public class LuaResources extends Resources implements LuaMetaTable {
    private static int mId = 2131034112;
    private final HashMap<Integer, Boolean> mBooleanMap;
    private final HashMap<Integer, Integer> mColorMap;
    private final HashMap<Integer, Drawable> mDrawableMap;
    private final HashMap<Integer, Float> mFloatMap;
    private final HashMap<String, Integer> mIdMap;
    private final HashMap<Integer, int[]> mIntArrayMap;
    private final HashMap<Integer, Integer> mIntMap;
    private Resources mSuperResources;
    private final HashMap<Integer, String[]> mTextArrayMap;
    private final HashMap<Integer, String> mTextMap;
    private final HashMap<Integer, Typeface> mTypefaceMap;

    public LuaResources(AssetManager assetManager, DisplayMetrics displayMetrics, Configuration configuration) {
        super(assetManager, displayMetrics, configuration);
        this.mTextMap = new HashMap<>();
        this.mDrawableMap = new HashMap<>();
        this.mColorMap = new HashMap<>();
        this.mTextArrayMap = new HashMap<>();
        this.mIntArrayMap = new HashMap<>();
        this.mTypefaceMap = new HashMap<>();
        this.mIntMap = new HashMap<>();
        this.mFloatMap = new HashMap<>();
        this.mBooleanMap = new HashMap<>();
        this.mIdMap = new HashMap<>();
    }

    @Override // com.luajava.LuaMetaTable
    public Object __call(Object... objArr) {
        return null;
    }

    @Override // com.luajava.LuaMetaTable
    public Object __index(String str) {
        return get(str);
    }

    @Override // com.luajava.LuaMetaTable
    public void __newIndex(String str, Object obj) {
        put(str, obj);
    }

    public Object get(String str) {
        return this.mIdMap.get(str);
    }

    @Override // android.content.res.Resources
    public XmlResourceParser getAnimation(int i2) {
        return this.mSuperResources.getAnimation(i2);
    }

    @Override // android.content.res.Resources
    public boolean getBoolean(int i2) {
        Boolean bool = this.mBooleanMap.get(Integer.valueOf(i2));
        return bool != null ? bool.booleanValue() : this.mSuperResources.getBoolean(i2);
    }

    @Override // android.content.res.Resources
    public int getColor(int i2) {
        Integer num = this.mColorMap.get(Integer.valueOf(i2));
        return num != null ? num.intValue() : this.mSuperResources.getColor(i2);
    }

    @Override // android.content.res.Resources
    @TargetApi(23)
    public ColorStateList getColorStateList(int i2, Resources.Theme theme) {
        return this.mSuperResources.getColorStateList(i2, theme);
    }

    @Override // android.content.res.Resources
    public Configuration getConfiguration() {
        return this.mSuperResources.getConfiguration();
    }

    @Override // android.content.res.Resources
    public float getDimension(int i2) {
        return this.mSuperResources.getDimension(i2);
    }

    @Override // android.content.res.Resources
    public int getDimensionPixelOffset(int i2) {
        return this.mSuperResources.getDimensionPixelOffset(i2);
    }

    @Override // android.content.res.Resources
    public int getDimensionPixelSize(int i2) {
        return this.mSuperResources.getDimensionPixelSize(i2);
    }

    @Override // android.content.res.Resources
    public DisplayMetrics getDisplayMetrics() {
        return this.mSuperResources.getDisplayMetrics();
    }

    @Override // android.content.res.Resources
    public Drawable getDrawable(int i2) {
        Drawable drawable = this.mDrawableMap.get(Integer.valueOf(i2));
        return drawable != null ? drawable : this.mSuperResources.getDrawable(i2);
    }

    @Override // android.content.res.Resources
    public Drawable getDrawableForDensity(int i2, int i3) {
        return this.mSuperResources.getDrawableForDensity(i2, i3);
    }

    @Override // android.content.res.Resources
    @TargetApi(26)
    public Typeface getFont(int i2) {
        Typeface typeface = this.mTypefaceMap.get(Integer.valueOf(i2));
        return typeface != null ? typeface : this.mSuperResources.getFont(i2);
    }

    @Override // android.content.res.Resources
    public float getFraction(int i2, int i3, int i4) {
        return this.mSuperResources.getFraction(i2, i3, i4);
    }

    @Override // android.content.res.Resources
    public int getIdentifier(String str, String str2, String str3) {
        return this.mSuperResources.getIdentifier(str, str2, str3);
    }

    @Override // android.content.res.Resources
    public int[] getIntArray(int i2) {
        int[] iArr = this.mIntArrayMap.get(Integer.valueOf(i2));
        return iArr != null ? iArr : this.mSuperResources.getIntArray(i2);
    }

    @Override // android.content.res.Resources
    public int getInteger(int i2) {
        Integer num = this.mIntMap.get(Integer.valueOf(i2));
        return num != null ? num.intValue() : this.mSuperResources.getInteger(i2);
    }

    @Override // android.content.res.Resources
    public XmlResourceParser getLayout(int i2) {
        return this.mSuperResources.getLayout(i2);
    }

    @Override // android.content.res.Resources
    public Movie getMovie(int i2) {
        return this.mSuperResources.getMovie(i2);
    }

    @Override // android.content.res.Resources
    public String getQuantityString(int i2, int i3) {
        return this.mSuperResources.getQuantityString(i2, i3);
    }

    @Override // android.content.res.Resources
    public CharSequence getQuantityText(int i2, int i3) {
        return this.mSuperResources.getQuantityText(i2, i3);
    }

    @Override // android.content.res.Resources
    public String getResourceEntryName(int i2) {
        return this.mSuperResources.getResourceEntryName(i2);
    }

    @Override // android.content.res.Resources
    public String getResourceName(int i2) {
        return this.mSuperResources.getResourceName(i2);
    }

    @Override // android.content.res.Resources
    public String getResourcePackageName(int i2) {
        return this.mSuperResources.getResourcePackageName(i2);
    }

    @Override // android.content.res.Resources
    public String getResourceTypeName(int i2) {
        return this.mSuperResources.getResourceTypeName(i2);
    }

    @Override // android.content.res.Resources
    public String getString(int i2) {
        return getText(i2).toString();
    }

    @Override // android.content.res.Resources
    public String[] getStringArray(int i2) {
        String[] strArr = this.mTextArrayMap.get(Integer.valueOf(i2));
        return strArr != null ? strArr : this.mSuperResources.getStringArray(i2);
    }

    @Override // android.content.res.Resources
    public CharSequence getText(int i2) {
        String str = this.mTextMap.get(Integer.valueOf(i2));
        return str != null ? str : this.mSuperResources.getText(i2);
    }

    @Override // android.content.res.Resources
    public CharSequence[] getTextArray(int i2) {
        String[] strArr = this.mTextArrayMap.get(Integer.valueOf(i2));
        return strArr != null ? strArr : this.mSuperResources.getTextArray(i2);
    }

    @Override // android.content.res.Resources
    public void getValue(int i2, TypedValue typedValue, boolean z) {
        this.mSuperResources.getValue(i2, typedValue, z);
    }

    @Override // android.content.res.Resources
    public void getValueForDensity(int i2, int i3, TypedValue typedValue, boolean z) {
        this.mSuperResources.getValueForDensity(i2, i3, typedValue, z);
    }

    @Override // android.content.res.Resources
    public XmlResourceParser getXml(int i2) {
        return this.mSuperResources.getXml(i2);
    }

    @Override // android.content.res.Resources
    public TypedArray obtainAttributes(AttributeSet attributeSet, int[] iArr) {
        return this.mSuperResources.obtainAttributes(attributeSet, iArr);
    }

    @Override // android.content.res.Resources
    public TypedArray obtainTypedArray(int i2) {
        return this.mSuperResources.obtainTypedArray(i2);
    }

    @Override // android.content.res.Resources
    public InputStream openRawResource(int i2) {
        return this.mSuperResources.openRawResource(i2);
    }

    @Override // android.content.res.Resources
    public AssetFileDescriptor openRawResourceFd(int i2) {
        return this.mSuperResources.openRawResourceFd(i2);
    }

    @Override // android.content.res.Resources
    public void parseBundleExtra(String str, AttributeSet attributeSet, Bundle bundle) {
        this.mSuperResources.parseBundleExtra(str, attributeSet, bundle);
    }

    @Override // android.content.res.Resources
    public void parseBundleExtras(XmlResourceParser xmlResourceParser, Bundle bundle) {
        this.mSuperResources.parseBundleExtras(xmlResourceParser, bundle);
    }

    public int put(String str, Object obj) {
        Objects.requireNonNull(obj);
        int i2 = mId;
        mId = i2 + 1;
        if (obj instanceof Drawable) {
            setDrawable(i2, (Drawable) obj);
        } else if (obj instanceof String) {
            setText(i2, (String) obj);
        } else if (obj instanceof String[]) {
            setTextArray(i2, (String[]) obj);
        } else if (obj instanceof Number) {
            setColor(i2, ((Number) obj).intValue());
        } else {
            if (!(obj instanceof int[])) {
                throw new IllegalArgumentException();
            }
            setIntArray(i2, (int[]) obj);
        }
        this.mIdMap.put(str, Integer.valueOf(i2));
        return i2;
    }

    public void setBoolean(int i2, Boolean bool) {
        this.mBooleanMap.put(Integer.valueOf(i2), bool);
    }

    public void setColor(int i2, int i3) {
        this.mColorMap.put(Integer.valueOf(i2), Integer.valueOf(i3));
    }

    public void setDrawable(int i2, Drawable drawable) {
        this.mDrawableMap.put(Integer.valueOf(i2), drawable);
    }

    public void setFont(int i2, Typeface typeface) {
        this.mTypefaceMap.put(Integer.valueOf(i2), typeface);
    }

    public void setIntArray(int i2, int[] iArr) {
        this.mIntArrayMap.put(Integer.valueOf(i2), iArr);
    }

    public void setString(int i2, String str) {
        this.mTextMap.put(Integer.valueOf(i2), str);
    }

    public void setStringArray(int i2, String[] strArr) {
        this.mTextArrayMap.put(Integer.valueOf(i2), strArr);
    }

    public void setSuperResources(Resources resources) {
        this.mSuperResources = resources;
    }

    public void setText(int i2, String str) {
        this.mTextMap.put(Integer.valueOf(i2), str);
    }

    public void setTextArray(int i2, String[] strArr) {
        this.mTextArrayMap.put(Integer.valueOf(i2), strArr);
    }

    @Override // android.content.res.Resources
    public ColorStateList getColorStateList(int i2) {
        return this.mSuperResources.getColorStateList(i2);
    }

    @Override // android.content.res.Resources
    public Drawable getDrawableForDensity(int i2, int i3, Resources.Theme theme) {
        return this.mSuperResources.getDrawableForDensity(i2, i3, theme);
    }

    @Override // android.content.res.Resources
    public String getQuantityString(int i2, int i3, Object... objArr) {
        return this.mSuperResources.getQuantityString(i2, i3, objArr);
    }

    @Override // android.content.res.Resources
    public String getString(int i2, Object... objArr) {
        return String.format(getString(i2), objArr);
    }

    @Override // android.content.res.Resources
    public void getValue(String str, TypedValue typedValue, boolean z) {
        this.mSuperResources.getValue(str, typedValue, z);
    }

    @Override // android.content.res.Resources
    public InputStream openRawResource(int i2, TypedValue typedValue) {
        return this.mSuperResources.openRawResource(i2, typedValue);
    }

    @Override // android.content.res.Resources
    @TargetApi(21)
    public Drawable getDrawable(int i2, Resources.Theme theme) {
        Drawable drawable = this.mDrawableMap.get(Integer.valueOf(i2));
        return drawable != null ? drawable : this.mSuperResources.getDrawable(i2, theme);
    }

    @Override // android.content.res.Resources
    public CharSequence getText(int i2, CharSequence charSequence) {
        String str = this.mTextMap.get(Integer.valueOf(i2));
        return str != null ? str : this.mSuperResources.getText(i2, charSequence);
    }

    @Override // android.content.res.Resources
    @TargetApi(23)
    public int getColor(int i2, Resources.Theme theme) {
        Integer num = this.mColorMap.get(Integer.valueOf(i2));
        if (num != null) {
            return num.intValue();
        }
        return this.mSuperResources.getColor(i2, theme);
    }
}
