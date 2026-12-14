package com.androlua;

import android.util.Log;
import androidx.browser.trusted.sharing.ShareTarget;
import com.androlua.util.AsyncTaskX;
import com.bumptech.glide.load.Key;
import com.luajava.LuaException;
import com.luajava.LuaObject;
import com.luajava.LuaString;
import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.Charset;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/* loaded from: classes.dex */
public class Http {
    private static final String boundary = "----q1w2e3r4t5y6u7i8o9p0a1s2d3f4g5h6j7k8l9z0x1c2v3b4n5m6";
    private static HashMap<String, String> sHeader;

    public static HttpTask delete(String str, LuaObject luaObject) {
        HttpTask httpTask = new HttpTask(str, "DELETE", null, null, null, luaObject);
        httpTask.execute(new Object[0]);
        return httpTask;
    }

    public static HttpTask download(String str, String str2, LuaObject luaObject) {
        HttpTask httpTask = new HttpTask(str, ShareTarget.METHOD_GET, null, null, null, luaObject);
        httpTask.execute(str2);
        return httpTask;
    }

    private static String formatMap(HashMap<String, String> hashMap) {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> entry : hashMap.entrySet()) {
            sb.append(entry.getKey());
            sb.append("=");
            sb.append(entry.getValue());
            sb.append("&");
        }
        if (!hashMap.isEmpty()) {
            sb.deleteCharAt(sb.length() - 1);
        }
        return sb.toString();
    }

    private static byte[] formatMultiDate(HashMap<String, String> hashMap, HashMap<String, String> hashMap2, String str) {
        if (str == null) {
            str = Key.STRING_CHARSET_NAME;
        }
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        for (Map.Entry<String, String> entry : hashMap.entrySet()) {
            try {
                byteArrayOutputStream.write(String.format("--%s\r\nContent-Disposition:form-data;name=\"%s\"\r\n\r\n%s\r\n", boundary, entry.getKey(), entry.getValue()).getBytes(str));
            } catch (IOException e2) {
                e2.printStackTrace();
            }
        }
        for (Map.Entry<String, String> entry2 : hashMap2.entrySet()) {
            try {
                byteArrayOutputStream.write(String.format("--%s\r\nContent-Disposition:form-data;name=\"%s\";filename=\"%s\"\r\nContent-Type:application/octet-stream\r\n\r\n", boundary, entry2.getKey(), entry2.getValue()).getBytes(str));
                byteArrayOutputStream.write(LuaUtil.readAll(new FileInputStream(entry2.getValue())));
                byteArrayOutputStream.write("\r\n".getBytes(str));
            } catch (IOException e3) {
                e3.printStackTrace();
            }
        }
        try {
            byteArrayOutputStream.write(String.format("--%s--\r\n", boundary).getBytes(str));
        } catch (IOException e4) {
            e4.printStackTrace();
        }
        return byteArrayOutputStream.toByteArray();
    }

    public static HttpTask get(String str, LuaObject luaObject) {
        HttpTask httpTask = new HttpTask(str, ShareTarget.METHOD_GET, null, null, null, luaObject);
        httpTask.execute(new Object[0]);
        return httpTask;
    }

    public static HashMap<String, String> getHeader() {
        return sHeader;
    }

    public static HttpTask post(String str, String str2, LuaObject luaObject) {
        HttpTask httpTask = new HttpTask(str, ShareTarget.METHOD_POST, null, null, null, luaObject);
        httpTask.execute(str2);
        return httpTask;
    }

    public static HttpTask put(String str, String str2, LuaObject luaObject) {
        HttpTask httpTask = new HttpTask(str, "PUT", null, null, null, luaObject);
        httpTask.execute(str2);
        return httpTask;
    }

    public static void setHeader(HashMap<String, String> hashMap) {
        sHeader = hashMap;
    }

    public static void setUserAgent(String str) {
        if (sHeader == null) {
            sHeader = new HashMap<>();
        }
        sHeader.put("User-Agent", str);
    }

    public static HttpTask delete(String str, HashMap<String, String> hashMap, LuaObject luaObject) {
        HttpTask httpTask = new HttpTask(str, "DELETE", null, null, hashMap, luaObject);
        httpTask.execute(new Object[0]);
        return httpTask;
    }

    public static HttpTask download(String str, String str2, HashMap<String, String> hashMap, LuaObject luaObject) {
        HttpTask httpTask = new HttpTask(str, ShareTarget.METHOD_GET, null, null, hashMap, luaObject);
        httpTask.execute(str2);
        return httpTask;
    }

    public static HttpTask get(String str, HashMap<String, String> hashMap, LuaObject luaObject) {
        HttpTask httpTask = new HttpTask(str, ShareTarget.METHOD_GET, null, null, hashMap, luaObject);
        httpTask.execute(new Object[0]);
        return httpTask;
    }

    public static HttpTask post(String str, String str2, HashMap<String, String> hashMap, LuaObject luaObject) {
        HttpTask httpTask = new HttpTask(str, ShareTarget.METHOD_POST, null, null, hashMap, luaObject);
        httpTask.execute(str2);
        return httpTask;
    }

    public static HttpTask put(String str, String str2, HashMap<String, String> hashMap, LuaObject luaObject) {
        HttpTask httpTask = new HttpTask(str, "PUT", null, null, hashMap, luaObject);
        httpTask.execute(str2);
        return httpTask;
    }

    public static HttpTask delete(String str, String str2, HashMap<String, String> hashMap, LuaObject luaObject) {
        HttpTask httpTask = (str2.matches("[\\w\\-\\.:]+") && Charset.isSupported(str2)) ? new HttpTask(str, "DELETE", null, str2, hashMap, luaObject) : new HttpTask(str, "DELETE", str2, null, hashMap, luaObject);
        httpTask.execute(new Object[0]);
        return httpTask;
    }

    public static HttpTask download(String str, String str2, String str3, LuaObject luaObject) {
        HttpTask httpTask = new HttpTask(str, ShareTarget.METHOD_GET, str3, null, null, luaObject);
        httpTask.execute(str2);
        return httpTask;
    }

    public static HttpTask get(String str, String str2, HashMap<String, String> hashMap, LuaObject luaObject) {
        HttpTask httpTask = (str2.matches("[\\w\\-\\.:]+") && Charset.isSupported(str2)) ? new HttpTask(str, ShareTarget.METHOD_GET, null, str2, hashMap, luaObject) : new HttpTask(str, ShareTarget.METHOD_GET, str2, null, hashMap, luaObject);
        httpTask.execute(new Object[0]);
        return httpTask;
    }

    public static HttpTask post(String str, String str2, String str3, LuaObject luaObject) {
        HttpTask httpTask = (str3.matches("[\\w\\-.:]+") && Charset.isSupported(str3)) ? new HttpTask(str, ShareTarget.METHOD_POST, null, str3, null, luaObject) : new HttpTask(str, ShareTarget.METHOD_POST, str3, null, null, luaObject);
        httpTask.execute(str2);
        return httpTask;
    }

    public static HttpTask put(String str, String str2, String str3, LuaObject luaObject) {
        HttpTask httpTask = (str3.matches("[\\w\\-\\.:]+") && Charset.isSupported(str3)) ? new HttpTask(str, "PUT", null, str3, null, luaObject) : new HttpTask(str, "PUT", str3, null, null, luaObject);
        httpTask.execute(str2);
        return httpTask;
    }

    public static HttpTask delete(String str, String str2, LuaObject luaObject) {
        HttpTask httpTask = (str2.matches("[\\w\\-\\.:]+") && Charset.isSupported(str2)) ? new HttpTask(str, "DELETE", null, str2, null, luaObject) : new HttpTask(str, "DELETE", str2, null, null, luaObject);
        httpTask.execute(new Object[0]);
        return httpTask;
    }

    public static HttpTask download(String str, String str2, String str3, HashMap<String, String> hashMap, LuaObject luaObject) {
        HttpTask httpTask = new HttpTask(str, ShareTarget.METHOD_GET, str3, null, hashMap, luaObject);
        httpTask.execute(str2);
        return httpTask;
    }

    public static HttpTask get(String str, String str2, LuaObject luaObject) {
        HttpTask httpTask = (str2.matches("[\\w\\-\\.:]+") && Charset.isSupported(str2)) ? new HttpTask(str, ShareTarget.METHOD_GET, null, str2, null, luaObject) : new HttpTask(str, ShareTarget.METHOD_GET, str2, null, null, luaObject);
        httpTask.execute(new Object[0]);
        return httpTask;
    }

    public static HttpTask post(String str, String str2, String str3, HashMap<String, String> hashMap, LuaObject luaObject) {
        HttpTask httpTask = (str3.matches("[\\w\\-.:]+") && Charset.isSupported(str3)) ? new HttpTask(str, ShareTarget.METHOD_POST, null, str3, hashMap, luaObject) : new HttpTask(str, ShareTarget.METHOD_POST, str3, null, hashMap, luaObject);
        httpTask.execute(str2);
        return httpTask;
    }

    public static HttpTask put(String str, String str2, String str3, HashMap<String, String> hashMap, LuaObject luaObject) {
        HttpTask httpTask = (str3.matches("[\\w\\-\\.:]+") && Charset.isSupported(str3)) ? new HttpTask(str, "PUT", null, str3, hashMap, luaObject) : new HttpTask(str, "PUT", str3, null, hashMap, luaObject);
        httpTask.execute(str2);
        return httpTask;
    }

    public static HttpTask delete(String str, String str2, String str3, LuaObject luaObject) {
        HttpTask httpTask = new HttpTask(str, "DELETE", str2, str3, null, luaObject);
        httpTask.execute(new Object[0]);
        return httpTask;
    }

    public static HttpTask get(String str, String str2, String str3, LuaObject luaObject) {
        HttpTask httpTask = new HttpTask(str, ShareTarget.METHOD_GET, str2, str3, null, luaObject);
        httpTask.execute(new Object[0]);
        return httpTask;
    }

    public static HttpTask post(String str, String str2, String str3, String str4, LuaObject luaObject) {
        HttpTask httpTask = new HttpTask(str, ShareTarget.METHOD_POST, str3, str4, null, luaObject);
        httpTask.execute(str2);
        return httpTask;
    }

    public static HttpTask put(String str, String str2, String str3, String str4, LuaObject luaObject) {
        HttpTask httpTask = new HttpTask(str, "PUT", str3, str4, null, luaObject);
        httpTask.execute(str2);
        return httpTask;
    }

    public static class HttpTask extends AsyncTaskX<Object, Object, Object> {
        private LuaObject mCallback;
        private String mCharset;
        private String mCookie;
        private byte[] mData;
        private HashMap<String, String> mHeader;
        private String mMethod;
        private String mOutCharset;
        private String mUrl;

        public HttpTask(String str, String str2, String str3, String str4, HashMap<String, String> hashMap, LuaObject luaObject) {
            this.mUrl = str;
            this.mMethod = str2;
            this.mCookie = str3;
            this.mCharset = str4;
            this.mOutCharset = str4;
            this.mHeader = hashMap;
            this.mCallback = luaObject;
        }

        private byte[] formatData(Object[] objArr) {
            if (objArr.length == 1) {
                Object obj = objArr[0];
                if (obj instanceof String) {
                    return ((String) obj).getBytes(this.mCharset);
                }
                if (obj.getClass().getComponentType() == Byte.TYPE) {
                    return (byte[]) obj;
                }
                if (obj instanceof File) {
                    return LuaUtil.readAll(new FileInputStream((File) obj));
                }
                if (obj instanceof Map) {
                    return formatData((Map<String, String>) obj);
                }
            }
            return null;
        }

        public boolean cancel() {
            return super.cancel(true);
        }

        @Override // com.androlua.util.AsyncTaskX
        protected Object doInBackground(Object[] objArr) {
            int indexOf;
            try {
                HttpURLConnection httpURLConnection = (HttpURLConnection) new URL(this.mUrl).openConnection();
                httpURLConnection.setConnectTimeout(6000);
                HttpURLConnection.setFollowRedirects(true);
                httpURLConnection.setDoInput(true);
                httpURLConnection.setRequestProperty("Accept-Language", "zh-cn,zh;q=0.5");
                if (this.mCharset == null) {
                    this.mCharset = Key.STRING_CHARSET_NAME;
                }
                httpURLConnection.setRequestProperty("Accept-Charset", this.mCharset);
                if (Http.sHeader != null) {
                    for (Map.Entry entry : Http.sHeader.entrySet()) {
                        httpURLConnection.setRequestProperty((String) entry.getKey(), (String) entry.getValue());
                    }
                }
                HashMap<String, String> hashMap = this.mHeader;
                if (hashMap != null) {
                    for (Map.Entry<String, String> entry2 : hashMap.entrySet()) {
                        httpURLConnection.setRequestProperty(entry2.getKey(), entry2.getValue());
                    }
                }
                String str = this.mCookie;
                if (str != null) {
                    httpURLConnection.setRequestProperty("Cookie", str);
                }
                String str2 = this.mMethod;
                if (str2 != null) {
                    httpURLConnection.setRequestMethod(str2);
                }
                if (!ShareTarget.METHOD_GET.equals(this.mMethod) && objArr.length != 0) {
                    this.mData = formatData(objArr);
                    httpURLConnection.setDoOutput(true);
                    httpURLConnection.setRequestProperty("Content-length", "" + this.mData.length);
                }
                httpURLConnection.connect();
                if (ShareTarget.METHOD_GET.equals(this.mMethod) && objArr.length != 0) {
                    File file = new File((String) objArr[0]);
                    if (!file.getParentFile().exists()) {
                        file.getParentFile().mkdirs();
                    }
                    LuaUtil.copyFile(httpURLConnection.getInputStream(), new FileOutputStream(file));
                    return new Object[]{Integer.valueOf(httpURLConnection.getResponseCode()), objArr[0], httpURLConnection.getHeaderFields()};
                }
                if (objArr.length != 0) {
                    httpURLConnection.getOutputStream().write(this.mData);
                }
                int responseCode = httpURLConnection.getResponseCode();
                Map<String, List<String>> headerFields = httpURLConnection.getHeaderFields();
                httpURLConnection.getContentEncoding();
                List<String> list = headerFields.get("Set-Cookie");
                StringBuilder sb = new StringBuilder();
                if (list != null) {
                    Iterator<String> it2 = list.iterator();
                    while (it2.hasNext()) {
                        sb.append(it2.next());
                        sb.append(";");
                    }
                }
                List<String> list2 = headerFields.get("Content-Type");
                if (list2 != null) {
                    Iterator<String> it3 = list2.iterator();
                    while (true) {
                        if (!it3.hasNext()) {
                            break;
                        }
                        String next = it3.next();
                        int indexOf2 = next.indexOf("charset");
                        if (indexOf2 != -1 && (indexOf = next.indexOf("=", indexOf2)) != -1) {
                            int indexOf3 = next.indexOf(";", indexOf);
                            if (indexOf3 == -1) {
                                indexOf3 = next.length();
                            }
                            String substring = next.substring(indexOf + 1, indexOf3);
                            this.mCharset = substring;
                            this.mOutCharset = substring;
                        }
                    }
                }
                if (this.mOutCharset == null) {
                    try {
                        InputStream inputStream = httpURLConnection.getInputStream();
                        byte[] readAll = LuaUtil.readAll(inputStream);
                        inputStream.close();
                        return new Object[]{Integer.valueOf(responseCode), new LuaString(readAll), sb.toString(), headerFields};
                    } catch (Exception e2) {
                        e2.printStackTrace();
                    }
                }
                StringBuilder sb2 = new StringBuilder();
                try {
                    InputStream inputStream2 = httpURLConnection.getInputStream();
                    BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(inputStream2, this.mCharset));
                    while (true) {
                        String readLine = bufferedReader.readLine();
                        if (readLine == null || isCancelled()) {
                            break;
                        }
                        sb2.append(readLine);
                        sb2.append('\n');
                    }
                    inputStream2.close();
                } catch (Exception e3) {
                    e3.printStackTrace();
                }
                InputStream errorStream = httpURLConnection.getErrorStream();
                if (errorStream != null) {
                    BufferedReader bufferedReader2 = new BufferedReader(new InputStreamReader(errorStream, this.mCharset));
                    while (true) {
                        String readLine2 = bufferedReader2.readLine();
                        if (readLine2 == null || isCancelled()) {
                            break;
                        }
                        sb2.append(readLine2);
                        sb2.append('\n');
                    }
                    errorStream.close();
                }
                return new Object[]{Integer.valueOf(responseCode), new String(sb2), sb.toString(), headerFields};
            } catch (Exception e4) {
                e4.printStackTrace();
                return new Object[]{-1, e4.getMessage()};
            }
        }

        @Override // com.androlua.util.AsyncTaskX
        protected void onPostExecute(Object obj) {
            if (isCancelled()) {
                return;
            }
            try {
                this.mCallback.call((Object[]) obj);
            } catch (LuaException e2) {
                try {
                    this.mCallback.getLuaState().getLuaObject("print").call(e2.getMessage());
                } catch (LuaException unused) {
                }
                Log.i("lua", e2.getMessage());
            }
        }

        private byte[] formatData(Map<String, String> map) {
            StringBuilder sb = new StringBuilder();
            for (Map.Entry<String, String> entry : map.entrySet()) {
                sb.append(entry.getKey());
                sb.append("=");
                sb.append(entry.getValue());
                sb.append("&");
            }
            return sb.toString().getBytes(this.mCharset);
        }
    }

    public static HttpTask delete(String str, String str2, String str3, HashMap<String, String> hashMap, LuaObject luaObject) {
        HttpTask httpTask = new HttpTask(str, "DELETE", str2, str3, hashMap, luaObject);
        httpTask.execute(new Object[0]);
        return httpTask;
    }

    public static HttpTask get(String str, String str2, String str3, HashMap<String, String> hashMap, LuaObject luaObject) {
        HttpTask httpTask = new HttpTask(str, ShareTarget.METHOD_GET, str2, str3, hashMap, luaObject);
        httpTask.execute(new Object[0]);
        return httpTask;
    }

    public static HttpTask post(String str, String str2, String str3, String str4, HashMap<String, String> hashMap, LuaObject luaObject) {
        HttpTask httpTask = new HttpTask(str, ShareTarget.METHOD_POST, str3, str4, hashMap, luaObject);
        httpTask.execute(str2);
        return httpTask;
    }

    public static HttpTask put(String str, String str2, String str3, String str4, HashMap<String, String> hashMap, LuaObject luaObject) {
        HttpTask httpTask = new HttpTask(str, "PUT", str3, str4, hashMap, luaObject);
        httpTask.execute(str2);
        return httpTask;
    }

    public static HttpTask post(String str, HashMap<String, String> hashMap, LuaObject luaObject) {
        return post(str, formatMap(hashMap), luaObject);
    }

    public static HttpTask post(String str, HashMap<String, String> hashMap, String str2, LuaObject luaObject) {
        return post(str, formatMap(hashMap), str2, luaObject);
    }

    public static HttpTask post(String str, HashMap<String, String> hashMap, String str2, HashMap<String, String> hashMap2, LuaObject luaObject) {
        return post(str, formatMap(hashMap), str2, hashMap2, luaObject);
    }

    public static HttpTask post(String str, HashMap<String, String> hashMap, String str2, String str3, LuaObject luaObject) {
        return post(str, formatMap(hashMap), str2, str3, luaObject);
    }

    public static HttpTask post(String str, HashMap<String, String> hashMap, String str2, String str3, HashMap<String, String> hashMap2, LuaObject luaObject) {
        return post(str, formatMap(hashMap), str2, str3, hashMap2, luaObject);
    }

    public static HttpTask post(String str, HashMap<String, String> hashMap, HashMap<String, String> hashMap2, LuaObject luaObject) {
        return post(str, hashMap, hashMap2, null, null, null, luaObject);
    }

    public static HttpTask post(String str, HashMap<String, String> hashMap, HashMap<String, String> hashMap2, String str2, LuaObject luaObject) {
        return post(str, hashMap, hashMap2, str2, (HashMap<String, String>) new HashMap(), luaObject);
    }

    public static HttpTask post(String str, HashMap<String, String> hashMap, HashMap<String, String> hashMap2, HashMap<String, String> hashMap3, LuaObject luaObject) {
        return post(str, hashMap, hashMap2, (String) null, hashMap3, luaObject);
    }

    public static HttpTask post(String str, HashMap<String, String> hashMap, HashMap<String, String> hashMap2, String str2, HashMap<String, String> hashMap3, LuaObject luaObject) {
        return (str2.matches("[\\w\\-.:]+") && Charset.isSupported(str2)) ? post(str, hashMap, hashMap2, str2, null, hashMap3, luaObject) : post(str, hashMap, hashMap2, null, str2, hashMap3, luaObject);
    }

    public static HttpTask post(String str, HashMap<String, String> hashMap, HashMap<String, String> hashMap2, String str2, String str3, LuaObject luaObject) {
        return post(str, hashMap, hashMap2, str2, str3, null, luaObject);
    }

    public static HttpTask post(String str, HashMap<String, String> hashMap, HashMap<String, String> hashMap2, String str2, String str3, HashMap<String, String> hashMap3, LuaObject luaObject) {
        if (hashMap3 == null) {
            hashMap3 = new HashMap<>();
        }
        HashMap<String, String> hashMap4 = hashMap3;
        hashMap4.put("Content-Type", "multipart/form-data;boundary=----q1w2e3r4t5y6u7i8o9p0a1s2d3f4g5h6j7k8l9z0x1c2v3b4n5m6");
        HttpTask httpTask = new HttpTask(str, ShareTarget.METHOD_POST, str2, str3, hashMap4, luaObject);
        httpTask.execute(formatMultiDate(hashMap, hashMap2, str3));
        return httpTask;
    }
}
