package com.androlua;

import android.accessibilityservice.AccessibilityService;
import android.annotation.SuppressLint;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.Configuration;
import android.graphics.Path;
import android.net.Uri;
import android.os.AsyncTask;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.util.DisplayMetrics;
import android.util.Log;
import android.view.KeyEvent;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat;
import androidx.webkit.ProxyConfig;
import com.androlua.util.ClickRunnable;
import com.androlua.util.GlobalActionAutomator;
import com.luajava.LuaException;
import com.luajava.LuaFunction;
import com.luajava.LuaTable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

@SuppressLint({"NewApi"})
/* loaded from: classes.dex */
public class LuaAccessibilityService extends AccessibilityService {
    private static LuaAccessibilityService mLuaAccessibilityService;
    public static LuaFunction onAccessibilityEvent;
    private static AccessibilityServiceCallbacks sAccessibilityServiceCallbacks;
    private HashMap<String, ComponentName> appMap = new HashMap<>();
    private Handler handler;
    private LuaApplication mApplication;
    private Map mData;
    private GlobalActionAutomator mGlobalActionAutomator;
    private boolean mOk;
    private int mScreenDensity;
    private int mScreenHeight;
    private int mScreenWidth;

    public interface AccessibilityServiceCallbacks {
        void onAccessibilityEvent(LuaAccessibilityService luaAccessibilityService, AccessibilityEvent accessibilityEvent);

        void onConfigurationChanged(LuaAccessibilityService luaAccessibilityService, Configuration configuration);

        void onCreate(LuaAccessibilityService luaAccessibilityService);

        void onDestroy(LuaAccessibilityService luaAccessibilityService);

        void onInterrupt(LuaAccessibilityService luaAccessibilityService);

        boolean onKeyEvent(LuaAccessibilityService luaAccessibilityService, KeyEvent keyEvent);

        void onServiceConnected(LuaAccessibilityService luaAccessibilityService);
    }

    private void asyncGetAllApp() {
        new AsyncTask<String, String, HashMap<String, ComponentName>>() { // from class: com.androlua.LuaAccessibilityService.7
            /* JADX INFO: Access modifiers changed from: protected */
            @Override // android.os.AsyncTask
            public HashMap<String, ComponentName> doInBackground(String... strArr) {
                HashMap<String, ComponentName> hashMap = new HashMap<>();
                PackageManager packageManager = LuaAccessibilityService.this.getPackageManager();
                Intent intent = new Intent("android.intent.action.MAIN", (Uri) null);
                intent.addCategory("android.intent.category.DEFAULT");
                List<ResolveInfo> queryIntentActivities = packageManager.queryIntentActivities(intent, 0);
                Collections.sort(queryIntentActivities, new ResolveInfo.DisplayNameComparator(packageManager));
                int size = queryIntentActivities.size();
                for (int i2 = 0; i2 < size; i2++) {
                    ResolveInfo resolveInfo = queryIntentActivities.get(i2);
                    CharSequence loadLabel = resolveInfo.loadLabel(packageManager);
                    ActivityInfo activityInfo = resolveInfo.activityInfo;
                    hashMap.put(loadLabel.toString().toLowerCase(), new ComponentName(activityInfo.applicationInfo.packageName, activityInfo.name));
                }
                Intent intent2 = new Intent("android.intent.action.MAIN", (Uri) null);
                intent2.addCategory("android.intent.category.LAUNCHER");
                List<ResolveInfo> queryIntentActivities2 = packageManager.queryIntentActivities(intent2, 0);
                Collections.sort(queryIntentActivities2, new ResolveInfo.DisplayNameComparator(packageManager));
                int size2 = queryIntentActivities2.size();
                for (int i3 = 0; i3 < size2; i3++) {
                    ResolveInfo resolveInfo2 = queryIntentActivities2.get(i3);
                    CharSequence loadLabel2 = resolveInfo2.loadLabel(packageManager);
                    ActivityInfo activityInfo2 = resolveInfo2.activityInfo;
                    hashMap.put(loadLabel2.toString().toLowerCase(), new ComponentName(activityInfo2.applicationInfo.packageName, activityInfo2.name));
                }
                return hashMap;
            }

            /* JADX INFO: Access modifiers changed from: protected */
            @Override // android.os.AsyncTask
            public void onPostExecute(HashMap<String, ComponentName> hashMap) {
                super.onPostExecute((AnonymousClass7) hashMap);
                if (hashMap == null || hashMap.isEmpty()) {
                    return;
                }
                LuaAccessibilityService.this.appMap = hashMap;
            }
        }.execute("");
    }

    private AccessibilityNodeInfo checkClick(AccessibilityNodeInfo accessibilityNodeInfo) {
        for (AccessibilityNodeInfo accessibilityNodeInfo2 = accessibilityNodeInfo; accessibilityNodeInfo2 != null; accessibilityNodeInfo2 = accessibilityNodeInfo2.getParent()) {
            try {
                if (isClickable(accessibilityNodeInfo2)) {
                    return accessibilityNodeInfo2;
                }
            } catch (Exception e2) {
                e2.printStackTrace();
            }
        }
        return accessibilityNodeInfo;
    }

    private AccessibilityNodeInfo checkParent(AccessibilityNodeInfo accessibilityNodeInfo) {
        return accessibilityNodeInfo;
    }

    private AccessibilityNodeInfo findListView(AccessibilityNodeInfo accessibilityNodeInfo) {
        if (accessibilityNodeInfo == null) {
            return null;
        }
        if (isListView2(accessibilityNodeInfo)) {
            return accessibilityNodeInfo;
        }
        int childCount = accessibilityNodeInfo.getChildCount();
        for (int i2 = 0; i2 < childCount; i2++) {
            AccessibilityNodeInfo findListView = findListView(accessibilityNodeInfo.getChild(i2));
            if (findListView != null) {
                return findListView;
            }
        }
        return null;
    }

    private void findNodeInfoByText(List<AccessibilityNodeInfo> list, AccessibilityNodeInfo accessibilityNodeInfo, String str) {
        if (accessibilityNodeInfo == null) {
            return;
        }
        String[] split = str.split("\\|");
        CharSequence[] charSequenceArr = {accessibilityNodeInfo.getContentDescription(), accessibilityNodeInfo.getText()};
        for (String str2 : split) {
            boolean z = !str2.startsWith(ProxyConfig.MATCH_ALL_SCHEMES);
            boolean z2 = !str2.endsWith(ProxyConfig.MATCH_ALL_SCHEMES);
            String str3 = str2;
            if (!z) {
                str3 = str2.substring(1);
            }
            if (!z2) {
                str3 = str3.substring(0, str3.length() - 1);
            }
            int i2 = 0;
            while (true) {
                if (i2 >= 2) {
                    break;
                }
                CharSequence charSequence = charSequenceArr[i2];
                if (charSequence != null) {
                    String trim = charSequence.toString().trim();
                    if (!z || !z2) {
                        if (!z) {
                            if (!z2) {
                                if (trim.contains(str3)) {
                                    list.add(accessibilityNodeInfo);
                                    break;
                                }
                            } else {
                                if (trim.endsWith(str3)) {
                                    list.add(accessibilityNodeInfo);
                                    break;
                                }
                            }
                        } else {
                            if (trim.startsWith(str3)) {
                                list.add(accessibilityNodeInfo);
                                break;
                            }
                        }
                    } else {
                        if (str3.equals(trim)) {
                            list.add(accessibilityNodeInfo);
                            break;
                        }
                    }
                }
                i2++;
            }
        }
        int childCount = accessibilityNodeInfo.getChildCount();
        for (int i3 = 0; i3 < childCount; i3++) {
            findNodeInfoByText(list, accessibilityNodeInfo.getChild(i3), str);
        }
    }

    private void getAllApp() {
        PackageManager packageManager = getPackageManager();
        Intent intent = new Intent("android.intent.action.MAIN", (Uri) null);
        intent.addCategory("android.intent.category.DEFAULT");
        List<ResolveInfo> queryIntentActivities = packageManager.queryIntentActivities(intent, 0);
        Collections.sort(queryIntentActivities, new ResolveInfo.DisplayNameComparator(packageManager));
        if (queryIntentActivities != null) {
            int size = queryIntentActivities.size();
            this.appMap.clear();
            for (int i2 = 0; i2 < size; i2++) {
                ResolveInfo resolveInfo = queryIntentActivities.get(i2);
                CharSequence loadLabel = resolveInfo.loadLabel(packageManager);
                ActivityInfo activityInfo = resolveInfo.activityInfo;
                this.appMap.put(loadLabel.toString().toLowerCase(), new ComponentName(activityInfo.applicationInfo.packageName, activityInfo.name));
            }
        }
        getAllApp2();
    }

    private void getAllApp2() {
        PackageManager packageManager = getPackageManager();
        Intent intent = new Intent("android.intent.action.MAIN", (Uri) null);
        intent.addCategory("android.intent.category.LAUNCHER");
        List<ResolveInfo> queryIntentActivities = packageManager.queryIntentActivities(intent, 0);
        Collections.sort(queryIntentActivities, new ResolveInfo.DisplayNameComparator(packageManager));
        if (queryIntentActivities != null) {
            int size = queryIntentActivities.size();
            for (int i2 = 0; i2 < size; i2++) {
                ResolveInfo resolveInfo = queryIntentActivities.get(i2);
                CharSequence loadLabel = resolveInfo.loadLabel(packageManager);
                ActivityInfo activityInfo = resolveInfo.activityInfo;
                this.appMap.put(loadLabel.toString().toLowerCase(), new ComponentName(activityInfo.applicationInfo.packageName, activityInfo.name));
            }
        }
    }

    public static LuaAccessibilityService getInstance() {
        return mLuaAccessibilityService;
    }

    private void init() {
        WindowManager windowManager = (WindowManager) getSystemService("window");
        DisplayMetrics displayMetrics = new DisplayMetrics();
        if (windowManager == null) {
            return;
        }
        windowManager.getDefaultDisplay().getRealMetrics(displayMetrics);
        this.mScreenDensity = displayMetrics.densityDpi;
        this.mScreenWidth = displayMetrics.widthPixels;
        this.mScreenHeight = displayMetrics.heightPixels;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void sendError(String str, LuaException luaException) {
    }

    public static void setCallback(AccessibilityServiceCallbacks accessibilityServiceCallbacks) {
        sAccessibilityServiceCallbacks = accessibilityServiceCallbacks;
    }

    public boolean appendCopy() {
        return appendCopy(getText(getFocusView()));
    }

    public boolean click(e.d.a aVar) {
        return click(aVar.a, aVar.b);
    }

    public boolean copy() {
        return copy(getText(getFocusView()));
    }

    public boolean deleteApp(String str) {
        this.appMap.clear();
        getAllApp2();
        ComponentName componentName = this.appMap.get(str.toLowerCase());
        if (componentName == null) {
            return false;
        }
        Intent intent = new Intent("android.intent.action.DELETE", Uri.parse("package:" + componentName.getPackageName()));
        intent.setFlags(270532608);
        startActivity(intent);
        return true;
    }

    public boolean execute(String str, AccessibilityNodeInfo accessibilityNodeInfo) {
        str.hashCode();
        switch (str) {
            case "打开通知栏":
            case "通知栏":
                toNotifications();
                return true;
            case "复制":
                copy(getText(accessibilityNodeInfo));
                return true;
            case "清空":
                if (Build.VERSION.SDK_INT >= 21) {
                    return accessibilityNodeInfo.performAction(2097152);
                }
                return false;
            case "点击":
                toClick(accessibilityNodeInfo);
                return true;
            case "粘贴":
                paste(accessibilityNodeInfo);
                return true;
            case "返回":
                toBack();
                return true;
            case "长按":
                toLongClick(accessibilityNodeInfo);
                return true;
            case "主屏幕":
                toHome();
                return true;
            case "减少进度":
                return scrollBackward(accessibilityNodeInfo);
            case "向上翻页":
                AccessibilityNodeInfo findListView = findListView(getRootInActiveWindow());
                if (findListView == null) {
                    return false;
                }
                return scrollBackward(findListView);
            case "向下翻页":
                AccessibilityNodeInfo findListView2 = findListView(getRootInActiveWindow());
                if (findListView2 == null) {
                    return false;
                }
                return scrollForward(findListView2);
            case "增加进度":
                return scrollForward(accessibilityNodeInfo);
            case "最近任务":
                toRecents();
                return true;
            case "追加复制":
                appendCopy(getText(accessibilityNodeInfo));
                return true;
            default:
                return false;
        }
    }

    public AccessibilityNodeInfo findAccessibilityNodeInfo(String str) {
        int lastIndexOf = str.lastIndexOf("@");
        if (lastIndexOf > 0) {
            if (!str.substring(lastIndexOf + 1).equals(getAppName(getFocusView()))) {
                return null;
            }
            str = str.substring(0, lastIndexOf);
        }
        int lastIndexOf2 = str.lastIndexOf("#");
        int i2 = -1;
        if (lastIndexOf2 > 0) {
            try {
                i2 = Integer.valueOf(str.substring(lastIndexOf2 + 1)).intValue();
            } catch (Exception unused) {
            }
            str = str.substring(0, lastIndexOf2);
        }
        char charAt = str.charAt(0);
        if (charAt == '$') {
            return findAccessibilityNodeInfoByIndex(str.substring(1));
        }
        if (charAt == '%') {
            if (execute(str.substring(1), getFocusView())) {
                return AccessibilityNodeInfo.obtain();
            }
            return null;
        }
        if (charAt != '>') {
            return charAt != '@' ? findAccessibilityNodeInfoByText(str, i2) : findAccessibilityNodeInfoById(str.substring(1), i2);
        }
        if (startApp(str.substring(1))) {
            return AccessibilityNodeInfo.obtain();
        }
        return null;
    }

    public List<AccessibilityNodeInfo> findAccessibilityNodeInfoById(String str) {
        AccessibilityNodeInfo rootInActiveWindow = getRootInActiveWindow();
        return rootInActiveWindow == null ? new ArrayList() : rootInActiveWindow.findAccessibilityNodeInfosByText(str);
    }

    public AccessibilityNodeInfo findAccessibilityNodeInfoByIndex(String str) {
        AccessibilityNodeInfo rootInActiveWindow = getRootInActiveWindow();
        if (rootInActiveWindow == null) {
            return null;
        }
        for (String str2 : str.split("-")) {
            try {
                int intValue = Integer.valueOf(str2).intValue();
                if (rootInActiveWindow.getChildCount() <= intValue || (rootInActiveWindow = rootInActiveWindow.getChild(intValue)) == null) {
                    return null;
                }
            } catch (Exception e2) {
                e2.printStackTrace();
                return null;
            }
        }
        return rootInActiveWindow;
    }

    public List<AccessibilityNodeInfo> findAccessibilityNodeInfoByText(String str) {
        AccessibilityNodeInfo rootInActiveWindow = getRootInActiveWindow();
        List<AccessibilityNodeInfo> arrayList = new ArrayList<>();
        if (rootInActiveWindow == null) {
            return arrayList;
        }
        String[] split = str.split("\\|");
        int length = split.length;
        int i2 = 0;
        int i3 = 0;
        while (i3 < length) {
            String str2 = split[i3];
            if (!str2.isEmpty()) {
                if (str2.charAt(i2) == '%') {
                    execute(str2.substring(1), getFocusView());
                    return arrayList;
                }
                int lastIndexOf = str2.lastIndexOf(38);
                String str3 = str2;
                if (lastIndexOf > 0) {
                    if (findAccessibilityNodeInfo(str2.substring(lastIndexOf + 1)) != null) {
                        str3 = str2.substring(i2, lastIndexOf);
                    }
                }
                boolean z = !str3.startsWith(ProxyConfig.MATCH_ALL_SCHEMES);
                boolean z2 = !str3.endsWith(ProxyConfig.MATCH_ALL_SCHEMES);
                String str4 = str3;
                if (!z) {
                    str4 = str3.substring(1);
                }
                if (!z2) {
                    str4 = str4.substring(i2, str4.length() - 1);
                }
                for (AccessibilityNodeInfo accessibilityNodeInfo : rootInActiveWindow.findAccessibilityNodeInfosByText(str4)) {
                    String trim = (((Object) accessibilityNodeInfo.getText()) + "").trim();
                    String trim2 = (((Object) accessibilityNodeInfo.getContentDescription()) + "").trim();
                    if (z && z2) {
                        if (str4.equals(trim) || str4.equals(trim2)) {
                            arrayList.add(accessibilityNodeInfo);
                        }
                    } else if (z) {
                        if (trim.startsWith(str4) || trim2.startsWith(str4)) {
                            arrayList.add(accessibilityNodeInfo);
                        }
                    } else if (z2) {
                        if (trim.endsWith(str4) || trim2.endsWith(str4)) {
                            arrayList.add(accessibilityNodeInfo);
                        }
                    } else if (trim.contains(str4) || trim2.contains(str4)) {
                        arrayList.add(accessibilityNodeInfo);
                    }
                }
            }
            i3++;
            i2 = 0;
        }
        if (arrayList.isEmpty()) {
            findNodeInfoByText(arrayList, rootInActiveWindow, str);
        }
        return arrayList;
    }

    public boolean findClick(String[] strArr) {
        for (String str : strArr) {
            AccessibilityNodeInfo findAccessibilityNodeInfoByText = findAccessibilityNodeInfoByText(str, 0);
            if (findAccessibilityNodeInfoByText != null && checkClick(findAccessibilityNodeInfoByText).performAction(16)) {
                return true;
            }
        }
        return false;
    }

    public ArrayList<AccessibilityNodeInfo> getAllEditTextList() {
        ArrayList<AccessibilityNodeInfo> arrayList = new ArrayList<>();
        getEditText(getRootInActiveWindow(), arrayList);
        return arrayList;
    }

    public String getAllText(int i2) {
        ArrayList<String> allTextList = getAllTextList();
        StringBuilder sb = new StringBuilder();
        Iterator<String> it2 = allTextList.iterator();
        while (it2.hasNext()) {
            String next = it2.next();
            if (next.length() > i2) {
                sb.append(next);
                sb.append("\n");
            }
        }
        return sb.toString();
    }

    public ArrayList<String> getAllTextList(AccessibilityNodeInfo accessibilityNodeInfo) {
        ArrayList<String> arrayList = new ArrayList<>();
        AccessibilityNodeInfo rootInActiveWindow = getRootInActiveWindow();
        this.mOk = !accessibilityNodeInfo.isVisibleToUser();
        getText(rootInActiveWindow, arrayList, accessibilityNodeInfo);
        return arrayList;
    }

    public String getAppName(AccessibilityNodeInfo accessibilityNodeInfo) {
        CharSequence packageName;
        if (accessibilityNodeInfo == null || (packageName = accessibilityNodeInfo.getPackageName()) == null) {
            return "";
        }
        String charSequence = packageName.toString();
        PackageManager packageManager = getPackageManager();
        try {
            return packageManager.getApplicationLabel(packageManager.getApplicationInfo(charSequence, 0)).toString();
        } catch (PackageManager.NameNotFoundException e2) {
            e2.printStackTrace();
            return "";
        }
    }

    public int getDensity() {
        if (this.mScreenDensity == 0) {
            init();
        }
        return this.mScreenDensity;
    }

    public AccessibilityNodeInfo getEditText() {
        ArrayList<AccessibilityNodeInfo> allEditTextList = getAllEditTextList();
        if (allEditTextList.isEmpty()) {
            return null;
        }
        AccessibilityNodeInfo accessibilityNodeInfo = allEditTextList.get(0);
        if (accessibilityNodeInfo != null) {
            accessibilityNodeInfo.performAction(64);
        }
        return accessibilityNodeInfo;
    }

    public AccessibilityNodeInfo getFocusView() {
        return getRootInActiveWindow();
    }

    public Handler getHandler() {
        return this.handler;
    }

    public int getHeight() {
        if (this.mScreenHeight == 0) {
            init();
        }
        return this.mScreenHeight;
    }

    public String getNodeInfoText(AccessibilityNodeInfo accessibilityNodeInfo) {
        if (accessibilityNodeInfo == null) {
            return null;
        }
        CharSequence contentDescription = accessibilityNodeInfo.getContentDescription();
        CharSequence text = accessibilityNodeInfo.getText();
        String charSequence = contentDescription != null ? contentDescription.toString() : null;
        if (charSequence != null && charSequence.trim().length() > 0 && (!accessibilityNodeInfo.isEditable() || text == null)) {
            return charSequence;
        }
        if (text == null || text.length() <= 0) {
            return null;
        }
        return text.toString();
    }

    public String getText(AccessibilityNodeInfo accessibilityNodeInfo) {
        return getNodeInfoText(accessibilityNodeInfo);
    }

    public int getWidth() {
        if (this.mScreenWidth == 0) {
            init();
        }
        return this.mScreenWidth;
    }

    public boolean insert(AccessibilityNodeInfo accessibilityNodeInfo, CharSequence charSequence) {
        if (accessibilityNodeInfo != null && charSequence != null && accessibilityNodeInfo.isEditable()) {
            if (!accessibilityNodeInfo.isFocused()) {
                accessibilityNodeInfo.performAction(1);
            }
            ClipboardManager clipboardManager = (ClipboardManager) getSystemService("clipboard");
            clipboardManager.setPrimaryClip(ClipData.newPlainText("label", charSequence));
            clipboardManager.setText(charSequence);
            if (accessibilityNodeInfo.performAction(32768)) {
                return true;
            }
        }
        return false;
    }

    public boolean installApp(String str) {
        if (str == null) {
            return false;
        }
        Intent intent = new Intent("android.intent.action.VIEW", Uri.parse("market://search?q=" + str));
        intent.setFlags(270532608);
        try {
            startActivity(intent);
            return true;
        } catch (Exception unused) {
            return false;
        }
    }

    public boolean isClickable(AccessibilityNodeInfo accessibilityNodeInfo) {
        if (accessibilityNodeInfo == null) {
            return false;
        }
        if (accessibilityNodeInfo.isClickable() || accessibilityNodeInfo.isCheckable()) {
            return true;
        }
        if (Build.VERSION.SDK_INT >= 21) {
            if (accessibilityNodeInfo.getActionList().contains(AccessibilityNodeInfo.AccessibilityAction.ACTION_CLICK)) {
                return true;
            }
        } else if ((accessibilityNodeInfo.getActions() & 16) != 0) {
            return true;
        }
        return false;
    }

    /* JADX WARN: Failed to restore switch over string. Please report as a decompilation issue */
    public boolean isListView2(AccessibilityNodeInfo accessibilityNodeInfo) {
        CharSequence className;
        if (accessibilityNodeInfo != null && (className = accessibilityNodeInfo.getClassName()) != null) {
            String charSequence = className.toString();
            charSequence.hashCode();
            char c = 65535;
            switch (charSequence.hashCode()) {
                case -1433025002:
                    if (charSequence.equals("android.widget.GridView")) {
                        c = 0;
                        break;
                    }
                    break;
                case -1154346071:
                    if (charSequence.equals("android.widget.AdapterView")) {
                        c = 1;
                        break;
                    }
                    break;
                case -1102376577:
                    if (charSequence.equals("com.tencent.widget.GridView")) {
                        c = 2;
                        break;
                    }
                    break;
                case -703660929:
                    if (charSequence.equals("android.support.v7.widget.RecyclerView")) {
                        c = 3;
                        break;
                    }
                    break;
                case -438596061:
                    if (charSequence.equals("flyme.support.v7.widget.RecyclerView")) {
                        c = 4;
                        break;
                    }
                    break;
                case -405438610:
                    if (charSequence.equals("android.widget.ListView")) {
                        c = 5;
                        break;
                    }
                    break;
                case 841510749:
                    if (charSequence.equals("android.widget.ScrollView")) {
                        c = 6;
                        break;
                    }
                    break;
                case 1799238850:
                    if (charSequence.equals("android.widget.ExpandableListView")) {
                        c = 7;
                        break;
                    }
                    break;
                case 1928354017:
                    if (charSequence.equals("android.widget.HorizontalScrollView")) {
                        c = '\b';
                        break;
                    }
                    break;
                case 1977625610:
                    if (charSequence.equals("android.widget.AbsListView")) {
                        c = '\t';
                        break;
                    }
                    break;
            }
            switch (c) {
                default:
                    if (!charSequence.endsWith("ScrollView") && !charSequence.endsWith("GridView") && !charSequence.endsWith("RecyclerView") && !charSequence.endsWith("ListView")) {
                    }
                    break;
                case 0:
                case 1:
                case 2:
                case 3:
                case 4:
                case 5:
                case 6:
                case 7:
                case '\b':
                case '\t':
                    return true;
            }
        }
        return false;
    }

    public boolean longClick(e.d.a aVar) {
        return longClick(aVar.a, aVar.b);
    }

    public ClickRunnable loopClick(final LuaTable luaTable) {
        ClickRunnable clickRunnable = new ClickRunnable(this, luaTable);
        clickRunnable.canClick(new ClickRunnable.ClickCallback() { // from class: com.androlua.LuaAccessibilityService.6
            @Override // com.androlua.util.ClickRunnable.ClickCallback
            public void onDone(boolean z, LuaTable luaTable2, String str, int i2) {
                LuaAccessibilityService.this.loopClick(luaTable);
            }
        });
        return clickRunnable;
    }

    @Override // android.accessibilityservice.AccessibilityService
    public void onAccessibilityEvent(AccessibilityEvent accessibilityEvent) {
        LuaTable luaTable;
        AccessibilityServiceCallbacks accessibilityServiceCallbacks = sAccessibilityServiceCallbacks;
        if (accessibilityServiceCallbacks != null) {
            accessibilityServiceCallbacks.onAccessibilityEvent(this, accessibilityEvent);
        }
        LuaFunction luaFunction = onAccessibilityEvent;
        if (luaFunction != null) {
            try {
                luaFunction.call(accessibilityEvent);
                return;
            } catch (LuaException e2) {
                Log.i("lua", "onAccessibilityEvent: " + e2.toString());
                return;
            }
        }
        if (this.mData.containsKey("LuaAccessibilityService") && (luaTable = (LuaTable) this.mData.get("LuaAccessibilityService")) != null) {
            try {
                ((LuaFunction) luaTable.get("onAccessibilityEvent")).call(accessibilityEvent);
            } catch (LuaException e3) {
                LuaFunction luaFunction2 = (LuaFunction) luaTable.get("onError");
                if (luaFunction2 == null) {
                    Log.i("onAccessibilityEvent", e3.getMessage());
                    return;
                }
                try {
                    luaFunction2.call(e3);
                } catch (LuaException unused) {
                    Log.i("onAccessibilityEvent", e3.getMessage());
                }
            }
        }
    }

    @Override // android.app.Service, android.content.ComponentCallbacks
    public void onConfigurationChanged(Configuration configuration) {
        AccessibilityServiceCallbacks accessibilityServiceCallbacks = sAccessibilityServiceCallbacks;
        if (accessibilityServiceCallbacks != null) {
            accessibilityServiceCallbacks.onConfigurationChanged(this, configuration);
        }
    }

    @Override // android.app.Service
    public void onCreate() {
        LuaTable luaTable;
        Log.i("lua", "onCreate");
        super.onCreate();
        this.handler = new Handler();
        mLuaAccessibilityService = this;
        if (Build.VERSION.SDK_INT >= 24) {
            GlobalActionAutomator globalActionAutomator = new GlobalActionAutomator(this, new Handler());
            this.mGlobalActionAutomator = globalActionAutomator;
            globalActionAutomator.setService(this);
        }
        AccessibilityServiceCallbacks accessibilityServiceCallbacks = sAccessibilityServiceCallbacks;
        if (accessibilityServiceCallbacks != null) {
            accessibilityServiceCallbacks.onCreate(this);
        }
        asyncGetAllApp();
        LuaApplication luaApplication = (LuaApplication) getApplication();
        this.mApplication = luaApplication;
        Map globalData = luaApplication.getGlobalData();
        this.mData = globalData;
        if (globalData.containsKey("LuaAccessibilityService") && (luaTable = (LuaTable) this.mData.get("LuaAccessibilityService")) != null) {
            try {
                ((LuaFunction) luaTable.get("onCreate")).call(this);
            } catch (LuaException e2) {
                LuaFunction luaFunction = (LuaFunction) luaTable.get("onError");
                if (luaFunction == null) {
                    Log.i("onCreate", e2.getMessage());
                    return;
                }
                try {
                    luaFunction.call(e2);
                } catch (LuaException unused) {
                    Log.i("onCreate", e2.getMessage());
                }
            }
        }
    }

    @Override // android.app.Service
    public void onDestroy() {
        AccessibilityServiceCallbacks accessibilityServiceCallbacks = sAccessibilityServiceCallbacks;
        if (accessibilityServiceCallbacks != null) {
            accessibilityServiceCallbacks.onDestroy(this);
        }
        super.onDestroy();
    }

    @Override // android.accessibilityservice.AccessibilityService
    public void onInterrupt() {
        AccessibilityServiceCallbacks accessibilityServiceCallbacks = sAccessibilityServiceCallbacks;
        if (accessibilityServiceCallbacks != null) {
            accessibilityServiceCallbacks.onInterrupt(this);
        }
    }

    @Override // android.accessibilityservice.AccessibilityService
    protected boolean onKeyEvent(KeyEvent keyEvent) {
        AccessibilityServiceCallbacks accessibilityServiceCallbacks = sAccessibilityServiceCallbacks;
        if (accessibilityServiceCallbacks == null || !accessibilityServiceCallbacks.onKeyEvent(this, keyEvent)) {
            return super.onKeyEvent(keyEvent);
        }
        return true;
    }

    @Override // android.accessibilityservice.AccessibilityService
    protected void onServiceConnected() {
        LuaTable luaTable;
        Log.i("lua", "onServiceConnected");
        super.onServiceConnected();
        AccessibilityServiceCallbacks accessibilityServiceCallbacks = sAccessibilityServiceCallbacks;
        if (accessibilityServiceCallbacks != null) {
            accessibilityServiceCallbacks.onServiceConnected(this);
        }
        if (this.mData.containsKey("LuaAccessibilityService") && (luaTable = (LuaTable) this.mData.get("LuaAccessibilityService")) != null) {
            try {
                ((LuaFunction) luaTable.get("onServiceConnected")).call(this);
            } catch (LuaException e2) {
                LuaFunction luaFunction = (LuaFunction) luaTable.get("onError");
                if (luaFunction == null) {
                    Log.i("onServiceConnected", e2.getMessage());
                    return;
                }
                try {
                    luaFunction.call(e2);
                } catch (LuaException unused) {
                    Log.i("onServiceConnected", e2.getMessage());
                }
            }
        }
    }

    public boolean paste(AccessibilityNodeInfo accessibilityNodeInfo, CharSequence charSequence) {
        if (accessibilityNodeInfo == null || charSequence == null) {
            return false;
        }
        if (accessibilityNodeInfo.isEditable()) {
            if (!accessibilityNodeInfo.isFocused()) {
                accessibilityNodeInfo.performAction(1);
            }
            ClipboardManager clipboardManager = (ClipboardManager) getSystemService("clipboard");
            clipboardManager.setPrimaryClip(ClipData.newPlainText("label", charSequence));
            clipboardManager.setText(charSequence);
            if (accessibilityNodeInfo.performAction(32768)) {
                return true;
            }
        }
        return paste(charSequence);
    }

    public void postClick(long j2, final LuaTable luaTable) {
        this.handler.postDelayed(new Runnable() { // from class: com.androlua.LuaAccessibilityService.3
            @Override // java.lang.Runnable
            public void run() {
                LuaAccessibilityService.this.click(luaTable);
            }
        }, j2);
    }

    public void postExecute(long j2, final String str, final AccessibilityNodeInfo accessibilityNodeInfo, final LuaFunction luaFunction) {
        this.handler.postDelayed(new Runnable() { // from class: com.androlua.LuaAccessibilityService.1
            @Override // java.lang.Runnable
            public void run() {
                try {
                    luaFunction.call(Boolean.valueOf(LuaAccessibilityService.this.execute(str, accessibilityNodeInfo)), str, accessibilityNodeInfo);
                } catch (LuaException e2) {
                    e2.printStackTrace();
                    LuaAccessibilityService.this.sendError("postExecute", e2);
                }
            }
        }, j2);
    }

    public boolean press(e.d.a aVar, int i2) {
        return press(aVar.a, aVar.b, i2);
    }

    public boolean scrollBackward(AccessibilityNodeInfo accessibilityNodeInfo) {
        if (accessibilityNodeInfo == null) {
            return false;
        }
        if (Build.VERSION.SDK_INT < 21) {
            if ((accessibilityNodeInfo.getActions() & 8192) == 0) {
                return false;
            }
        } else if (!accessibilityNodeInfo.getActionList().contains(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD)) {
            return false;
        }
        return accessibilityNodeInfo.performAction(8192);
    }

    public boolean scrollForward(AccessibilityNodeInfo accessibilityNodeInfo) {
        if (accessibilityNodeInfo == null) {
            return false;
        }
        if (Build.VERSION.SDK_INT < 21) {
            if ((accessibilityNodeInfo.getActions() & 4096) == 0) {
                return false;
            }
        } else if (!accessibilityNodeInfo.getActionList().contains(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD)) {
            return false;
        }
        return accessibilityNodeInfo.performAction(4096);
    }

    public boolean setText(String str) {
        return setText(getEditText(), str);
    }

    public boolean startApp(String str) {
        asyncGetAllApp();
        ComponentName componentName = this.appMap.get(str.toLowerCase());
        if (componentName == null) {
            return false;
        }
        Intent intent = new Intent("android.intent.action.MAIN");
        intent.addCategory("android.intent.category.DEFAULT");
        intent.setComponent(componentName);
        intent.setFlags(270532608);
        try {
            startActivity(intent);
            return true;
        } catch (Exception e2) {
            e2.printStackTrace();
            return false;
        }
    }

    public boolean swipe(e.d.a aVar, e.d.a aVar2, int i2) {
        return swipe(aVar.a, aVar.b, aVar2.a, aVar2.b, i2);
    }

    public void toBack() {
        performGlobalAction(1);
    }

    public boolean toClick(AccessibilityNodeInfo accessibilityNodeInfo) {
        if (accessibilityNodeInfo == null) {
            return false;
        }
        try {
            return accessibilityNodeInfo.performAction(16);
        } catch (Exception e2) {
            e2.printStackTrace();
            return false;
        }
    }

    public void toClick2(AccessibilityNodeInfo accessibilityNodeInfo) {
        toClick(checkClick(accessibilityNodeInfo));
    }

    public void toHome() {
        performGlobalAction(2);
    }

    public boolean toLongClick(AccessibilityNodeInfo accessibilityNodeInfo) {
        if (accessibilityNodeInfo == null) {
            return false;
        }
        try {
            return accessibilityNodeInfo.performAction(32);
        } catch (Exception e2) {
            e2.printStackTrace();
            return false;
        }
    }

    public void toNotifications() {
        performGlobalAction(4);
    }

    public void toRecents() {
        performGlobalAction(3);
    }

    private void getText(AccessibilityNodeInfo accessibilityNodeInfo, ArrayList<String> arrayList, AccessibilityNodeInfo accessibilityNodeInfo2) {
        if (accessibilityNodeInfo == null) {
            return;
        }
        if (!this.mOk) {
            this.mOk = accessibilityNodeInfo.equals(accessibilityNodeInfo2);
        }
        String nodeInfoText = getNodeInfoText(accessibilityNodeInfo);
        if (this.mOk && nodeInfoText != null) {
            arrayList.add(nodeInfoText.toString());
        }
        int childCount = accessibilityNodeInfo.getChildCount();
        if (childCount > 0) {
            for (int i2 = 0; i2 < childCount; i2++) {
                AccessibilityNodeInfo child = accessibilityNodeInfo.getChild(i2);
                if (child != null) {
                    if (!this.mOk) {
                        this.mOk = child.equals(accessibilityNodeInfo2);
                    }
                    getText(child, arrayList, accessibilityNodeInfo2);
                }
            }
        }
    }

    public boolean appendCopy(CharSequence charSequence) {
        if (charSequence == null) {
            return false;
        }
        ClipboardManager clipboardManager = (ClipboardManager) getSystemService("clipboard");
        CharSequence text = clipboardManager.getText();
        String charSequence2 = text != null ? text.toString() : "";
        if (charSequence2.length() > 1) {
            charSequence2 = charSequence2 + "\n";
        }
        clipboardManager.setPrimaryClip(ClipData.newPlainText("label", charSequence2 + ((Object) charSequence)));
        return true;
    }

    public boolean click(int i2, int i3) {
        GlobalActionAutomator globalActionAutomator = this.mGlobalActionAutomator;
        if (globalActionAutomator != null) {
            return globalActionAutomator.click(i2, i3);
        }
        return false;
    }

    public boolean copy(CharSequence charSequence) {
        if (charSequence == null) {
            return false;
        }
        ((ClipboardManager) getSystemService("clipboard")).setPrimaryClip(ClipData.newPlainText("label", charSequence.toString()));
        return true;
    }

    public boolean longClick(int i2, int i3) {
        GlobalActionAutomator globalActionAutomator = this.mGlobalActionAutomator;
        if (globalActionAutomator != null) {
            return globalActionAutomator.longClick(i2, i3);
        }
        return false;
    }

    public void postClick(long j2, final LuaTable luaTable, final LuaFunction luaFunction) {
        this.handler.postDelayed(new Runnable() { // from class: com.androlua.LuaAccessibilityService.4
            @Override // java.lang.Runnable
            public void run() {
                LuaAccessibilityService.this.click(luaTable, luaFunction);
            }
        }, j2);
    }

    public void postExecute(long j2, final String str, final AccessibilityNodeInfo accessibilityNodeInfo) {
        this.handler.postDelayed(new Runnable() { // from class: com.androlua.LuaAccessibilityService.2
            @Override // java.lang.Runnable
            public void run() {
                LuaAccessibilityService.this.execute(str, accessibilityNodeInfo);
            }
        }, j2);
    }

    public boolean press(int i2, int i3, int i4) {
        GlobalActionAutomator globalActionAutomator = this.mGlobalActionAutomator;
        if (globalActionAutomator != null) {
            return globalActionAutomator.press(i2, i3, i4);
        }
        return false;
    }

    public boolean setText(AccessibilityNodeInfo accessibilityNodeInfo, String str) {
        if (accessibilityNodeInfo == null || !accessibilityNodeInfo.isEditable()) {
            return false;
        }
        if (Build.VERSION.SDK_INT < 21) {
            return paste(accessibilityNodeInfo, str);
        }
        Bundle bundle = new Bundle();
        bundle.putCharSequence(AccessibilityNodeInfoCompat.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, str);
        return accessibilityNodeInfo.performAction(2097152, bundle);
    }

    public boolean swipe(int i2, int i3, int i4, int i5, int i6) {
        GlobalActionAutomator globalActionAutomator = this.mGlobalActionAutomator;
        if (globalActionAutomator != null) {
            return globalActionAutomator.swipe(i2, i3, i4, i5, i6);
        }
        return false;
    }

    public boolean click(LuaTable luaTable) {
        return new ClickRunnable(this, luaTable).canClick();
    }

    public AccessibilityNodeInfo findAccessibilityNodeInfoById(String str, int i2) {
        int size;
        List<AccessibilityNodeInfo> findAccessibilityNodeInfoById = findAccessibilityNodeInfoById(str);
        if (findAccessibilityNodeInfoById.isEmpty() || i2 + 1 > (size = findAccessibilityNodeInfoById.size()) || 0 - i2 > size) {
            return null;
        }
        if (i2 < 0) {
            return findAccessibilityNodeInfoById.get(findAccessibilityNodeInfoById.size() + i2);
        }
        return findAccessibilityNodeInfoById.get(i2);
    }

    public boolean swipe(Path path, int i2) {
        GlobalActionAutomator globalActionAutomator = this.mGlobalActionAutomator;
        if (globalActionAutomator != null) {
            return globalActionAutomator.gesture(0L, i2, path);
        }
        return false;
    }

    public boolean click(LuaTable luaTable, final LuaFunction luaFunction) {
        return new ClickRunnable(this, luaTable).canClick(new ClickRunnable.ClickCallback() { // from class: com.androlua.LuaAccessibilityService.5
            @Override // com.androlua.util.ClickRunnable.ClickCallback
            public void onDone(boolean z, LuaTable luaTable2, String str, int i2) {
                try {
                    luaFunction.call(Boolean.valueOf(z), luaTable2, str, Integer.valueOf(i2));
                } catch (LuaException e2) {
                    e2.printStackTrace();
                    LuaAccessibilityService.this.sendError("click", e2);
                }
            }
        });
    }

    public ArrayList<String> getAllTextList() {
        ArrayList<String> arrayList = new ArrayList<>();
        getText(getRootInActiveWindow(), arrayList);
        return arrayList;
    }

    public void getEditText(AccessibilityNodeInfo accessibilityNodeInfo, ArrayList<AccessibilityNodeInfo> arrayList) {
        if (accessibilityNodeInfo == null) {
            return;
        }
        if (accessibilityNodeInfo.isEditable()) {
            arrayList.add(accessibilityNodeInfo);
        }
        int childCount = accessibilityNodeInfo.getChildCount();
        if (childCount > 0) {
            for (int i2 = 0; i2 < childCount; i2++) {
                getEditText(accessibilityNodeInfo.getChild(i2), arrayList);
            }
        }
    }

    public boolean click(String str, String str2, int[] iArr) {
        AccessibilityNodeInfo rootInActiveWindow;
        if (str == null || str2 == null || !str.equals(getAppName(getFocusView())) || (rootInActiveWindow = getRootInActiveWindow()) == null || rootInActiveWindow.findAccessibilityNodeInfosByText(str2).isEmpty()) {
            return false;
        }
        for (int i2 : iArr) {
            if (rootInActiveWindow.getChildCount() <= i2 || (rootInActiveWindow = rootInActiveWindow.getChild(i2)) == null) {
                return false;
            }
        }
        return toClick(rootInActiveWindow);
    }

    public boolean paste(AccessibilityNodeInfo accessibilityNodeInfo) {
        return paste(accessibilityNodeInfo, ((ClipboardManager) getSystemService("clipboard")).getText());
    }

    public boolean paste() {
        return paste(getFocusView(), ((ClipboardManager) getSystemService("clipboard")).getText());
    }

    private void getText(AccessibilityNodeInfo accessibilityNodeInfo, ArrayList<String> arrayList) {
        if (accessibilityNodeInfo == null) {
            return;
        }
        getNodeInfoText(accessibilityNodeInfo);
        int childCount = accessibilityNodeInfo.getChildCount();
        if (childCount > 0) {
            for (int i2 = 0; i2 < childCount; i2++) {
                getText(accessibilityNodeInfo.getChild(i2), arrayList);
            }
        }
    }

    public boolean paste(CharSequence charSequence) {
        AccessibilityNodeInfo editText;
        if (charSequence == null || (editText = getEditText()) == null) {
            return false;
        }
        if (getFocusView().isEditable() && getFocusView().getText() != null) {
            charSequence = getFocusView().getText().toString() + ((Object) charSequence);
        }
        if (Build.VERSION.SDK_INT < 21) {
            return false;
        }
        Bundle bundle = new Bundle();
        bundle.putCharSequence(AccessibilityNodeInfoCompat.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, charSequence);
        return editText.performAction(2097152, bundle);
    }

    public AccessibilityNodeInfo findAccessibilityNodeInfoByText(String str, int i2) {
        int size;
        List<AccessibilityNodeInfo> findAccessibilityNodeInfoByText = findAccessibilityNodeInfoByText(str);
        if (findAccessibilityNodeInfoByText.isEmpty() || i2 + 1 > (size = findAccessibilityNodeInfoByText.size()) || 0 - i2 > size) {
            return null;
        }
        if (i2 < 0) {
            return findAccessibilityNodeInfoByText.get(findAccessibilityNodeInfoByText.size() + i2);
        }
        return findAccessibilityNodeInfoByText.get(i2);
    }
}
