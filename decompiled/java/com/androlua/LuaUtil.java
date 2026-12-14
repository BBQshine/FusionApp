package com.androlua;

import android.app.Activity;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.BitmapDrawable;
import android.util.DisplayMetrics;
import android.util.Log;
import android.view.Display;
import android.view.WindowManager;
import androidx.core.os.EnvironmentCompat;
import com.luajava.LuaFunction;
import com.luajava.LuaString;
import dalvik.system.DexFile;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.reflect.Array;
import java.math.BigInteger;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.zip.Adler32;
import java.util.zip.CheckedOutputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/* loaded from: classes.dex */
public class LuaUtil {
    private static final byte[] BUFFER = new byte[8192];
    public static final HashMap<String, String> mFileTypes;

    static {
        HashMap<String, String> hashMap = new HashMap<>();
        mFileTypes = hashMap;
        hashMap.put("FFD8FF", "jpg");
        hashMap.put("89504E47", "png");
        hashMap.put("47494638", "gif");
        hashMap.put("49492A00", "tif");
        hashMap.put("424D", "bmp");
        hashMap.put("41433130", "dwg");
        hashMap.put("38425053", "psd");
        hashMap.put("7B5C727466", "rtf");
        hashMap.put("3C3F786D6C", "xml");
        hashMap.put("68746D6C3E", "html");
        hashMap.put("44656C69766572792D646174653A", "eml");
        hashMap.put("D0CF11E0", "doc");
        hashMap.put("5374616E64617264204A", "mdb");
        hashMap.put("252150532D41646F6265", "ps");
        hashMap.put("255044462D312E", "pdf");
        hashMap.put("504B0304", "docx");
        hashMap.put("52617221", "rar");
        hashMap.put("57415645", "wav");
        hashMap.put("41564920", "avi");
        hashMap.put("2E524D46", "rm");
        hashMap.put("000001BA", "mpg");
        hashMap.put("000001B3", "mpg");
        hashMap.put("6D6F6F76", "mov");
        hashMap.put("3026B2758E66CF11", "asf");
        hashMap.put("4D546864", "mid");
        hashMap.put("1F8B08", "gz");
    }

    public static void assetsToSD(Context context, String str, String str2) {
        FileOutputStream fileOutputStream = new FileOutputStream(str2);
        InputStream open = context.getAssets().open(str);
        byte[] bArr = new byte[8192];
        for (int read = open.read(bArr); read > 0; read = open.read(bArr)) {
            fileOutputStream.write(bArr, 0, read);
        }
        fileOutputStream.flush();
        open.close();
        fileOutputStream.close();
    }

    private static String bytesToHexString(byte[] bArr) {
        StringBuilder sb = new StringBuilder();
        if (bArr == null || bArr.length <= 0) {
            return null;
        }
        for (byte b : bArr) {
            String upperCase = Integer.toHexString(b & 255).toUpperCase();
            if (upperCase.length() < 2) {
                sb.append(0);
            }
            sb.append(upperCase);
        }
        return sb.toString();
    }

    public static Bitmap captureScreen(Activity activity) {
        DisplayMetrics displayMetrics = new DisplayMetrics();
        Display defaultDisplay = ((WindowManager) activity.getSystemService("window")).getDefaultDisplay();
        defaultDisplay.getMetrics(displayMetrics);
        int i2 = displayMetrics.heightPixels;
        int i3 = displayMetrics.widthPixels;
        int pixelFormat = defaultDisplay.getPixelFormat();
        PixelFormat pixelFormat2 = new PixelFormat();
        PixelFormat.getPixelFormatInfo(pixelFormat, pixelFormat2);
        int i4 = pixelFormat2.bytesPerPixel;
        int i5 = i2 * i3;
        byte[] bArr = new byte[i4 * i5];
        try {
            Runtime.getRuntime().exec(new String[]{"/system/bin/su", "-c", "chmod 777 /dev/graphics/fb0"});
        } catch (IOException e2) {
            e2.printStackTrace();
        }
        try {
            new DataInputStream(new FileInputStream(new File("/dev/graphics/fb0"))).readFully(bArr);
        } catch (Exception e3) {
            e3.printStackTrace();
        }
        int[] iArr = new int[i5];
        for (int i6 = 0; i6 < i5; i6++) {
            int i7 = i6 * 4;
            int i8 = bArr[i7] & 255;
            int i9 = bArr[i7 + 1] & 255;
            iArr[i6] = ((bArr[i7 + 3] & 255) << 24) + (i8 << 16) + (i9 << 8) + (bArr[i7 + 2] & 255);
        }
        return Bitmap.createBitmap(iArr, i3, i2, Bitmap.Config.ARGB_8888);
    }

    private boolean check(int i2, int i3, int[][] iArr, int i4, int i5) {
        for (int i6 = 0; i6 < i4; i6++) {
            int i7 = i3 + i6;
            if (iArr[i2][i7] != 1 || iArr[i2 + i5][i7] != 0) {
                return false;
            }
        }
        return true;
    }

    private static int compare(String str, String str2) {
        int length = str.length();
        int length2 = str2.length();
        if (length == 0) {
            return length2;
        }
        if (length2 == 0) {
            return length;
        }
        int[][] iArr = (int[][]) Array.newInstance((Class<?>) int.class, length + 1, length2 + 1);
        for (int i2 = 0; i2 <= length; i2++) {
            iArr[i2][0] = i2;
        }
        for (int i3 = 0; i3 <= length2; i3++) {
            iArr[0][i3] = i3;
        }
        for (int i4 = 1; i4 <= length; i4++) {
            int i5 = i4 - 1;
            char charAt = str.charAt(i5);
            for (int i6 = 1; i6 <= length2; i6++) {
                int i7 = i6 - 1;
                char charAt2 = str2.charAt(i7);
                iArr[i4][i6] = min(iArr[i5][i6] + 1, iArr[i4][i7] + 1, iArr[i5][i7] + ((charAt == charAt2 || charAt == charAt2 + ' ' || charAt + ' ' == charAt2) ? 0 : 1));
            }
        }
        return iArr[length][length2];
    }

    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Type inference failed for: r0v11 */
    /* JADX WARN: Type inference failed for: r0v15 */
    /* JADX WARN: Type inference failed for: r0v16 */
    /* JADX WARN: Type inference failed for: r0v19 */
    /* JADX WARN: Type inference failed for: r0v20 */
    /* JADX WARN: Type inference failed for: r0v21 */
    /* JADX WARN: Type inference failed for: r0v22 */
    /* JADX WARN: Type inference failed for: r0v23 */
    /* JADX WARN: Type inference failed for: r0v4 */
    /* JADX WARN: Type inference failed for: r0v5 */
    /* JADX WARN: Type inference failed for: r0v6 */
    /* JADX WARN: Type inference failed for: r0v7, types: [java.io.BufferedInputStream] */
    /* JADX WARN: Type inference failed for: r0v8 */
    /* JADX WARN: Unsupported multi-entry loop pattern (BACK_EDGE: B:44:0x0068 -> B:14:0x00b3). Please report as a decompilation issue!!! */
    private static void compress(File file, ZipOutputStream zipOutputStream, String str) {
        File[] listFiles;
        BufferedInputStream bufferedInputStream;
        if (!file.isFile()) {
            if (!file.isDirectory() || (listFiles = file.listFiles()) == null || listFiles.length <= 0) {
                return;
            }
            for (File file2 : listFiles) {
                if (file2.isFile()) {
                    compress(file2, zipOutputStream, str);
                } else {
                    compress(file2, zipOutputStream, str + file2.getName() + "/");
                }
            }
            return;
        }
        BufferedInputStream bufferedInputStream2 = null;
        BufferedInputStream bufferedInputStream3 = null;
        r0 = 0;
        try {
            try {
                try {
                    bufferedInputStream = new BufferedInputStream(new FileInputStream(file), BUFFER.length);
                } catch (Throwable th) {
                    th = th;
                }
            } catch (FileNotFoundException e2) {
                e = e2;
            } catch (IOException e3) {
                e = e3;
            }
        } catch (IOException e4) {
            e4.printStackTrace();
            r0 = r0;
        }
        try {
            String str2 = str + file.getName();
            System.out.println(str2);
            zipOutputStream.putNextEntry(new ZipEntry(str2));
            while (true) {
                byte[] bArr = BUFFER;
                int read = bufferedInputStream.read(bArr, 0, bArr.length);
                r0 = -1;
                if (read == -1) {
                    break;
                } else {
                    zipOutputStream.write(bArr, 0, read);
                }
            }
            bufferedInputStream.close();
        } catch (FileNotFoundException e5) {
            e = e5;
            bufferedInputStream2 = bufferedInputStream;
            e.printStackTrace();
            r0 = bufferedInputStream2;
            if (bufferedInputStream2 != null) {
                bufferedInputStream2.close();
                r0 = bufferedInputStream2;
            }
        } catch (IOException e6) {
            e = e6;
            bufferedInputStream3 = bufferedInputStream;
            e.printStackTrace();
            r0 = bufferedInputStream3;
            if (bufferedInputStream3 != null) {
                bufferedInputStream3.close();
                r0 = bufferedInputStream3;
            }
        } catch (Throwable th2) {
            th = th2;
            r0 = bufferedInputStream;
            if (r0 != 0) {
                try {
                    r0.close();
                } catch (IOException e7) {
                    e7.printStackTrace();
                }
            }
            throw th;
        }
    }

    public static boolean copyDir(String str, String str2) {
        return copyDir(new File(str), new File(str2));
    }

    public static void copyFile(File file, File file2) {
        try {
            copyFile(new FileInputStream(file), new FileOutputStream(file2));
        } catch (IOException e2) {
            Log.i("lua", e2.getMessage());
        }
    }

    public static Object dump(LuaFunction luaFunction) {
        try {
            byte[] dump = luaFunction.dump();
            int sqrt = (int) Math.sqrt(dump.length);
            int i2 = sqrt + 1;
            int[] iArr = new int[sqrt * i2];
            int length = dump.length / 4;
            for (int i3 = 0; i3 < length; i3++) {
                int i4 = i3 * 4;
                iArr[i3] = Color.argb((int) dump[i4], (int) dump[i4 + 1], (int) dump[i4 + 2], (int) dump[i4 + 3]);
            }
            Bitmap createBitmap = Bitmap.createBitmap(iArr, sqrt, i2, Bitmap.Config.ARGB_8888);
            FileOutputStream fileOutputStream = new FileOutputStream("/sdcard/a.png");
            createBitmap.compress(Bitmap.CompressFormat.PNG, 100, fileOutputStream);
            fileOutputStream.close();
            return createBitmap;
        } catch (Exception e2) {
            e2.printStackTrace();
            return e2;
        }
    }

    public static String[] getAllName(Context context, String str) {
        ArrayList arrayList = new ArrayList();
        try {
            Enumeration<String> entries = new DexFile(context.getPackageCodePath()).entries();
            while (entries.hasMoreElements()) {
                arrayList.add(entries.nextElement());
            }
        } catch (IOException e2) {
            e2.printStackTrace();
        }
        try {
            Enumeration<? extends ZipEntry> entries2 = new ZipFile(str).entries();
            while (entries2.hasMoreElements()) {
                arrayList.add(entries2.nextElement().getName().replaceAll("/", ".").replace(".class", ""));
            }
        } catch (Exception e3) {
            e3.printStackTrace();
        }
        String[] strArr = new String[arrayList.size()];
        arrayList.toArray(strArr);
        return strArr;
    }

    public static String getFileHeader(InputStream inputStream) {
        try {
            byte[] bArr = new byte[4];
            inputStream.read(bArr, 0, 4);
            String bytesToHexString = bytesToHexString(bArr);
            if (inputStream == null) {
                return bytesToHexString;
            }
            try {
                inputStream.close();
                return bytesToHexString;
            } catch (IOException unused) {
                return bytesToHexString;
            }
        } catch (Exception unused2) {
            if (inputStream != null) {
                try {
                    inputStream.close();
                } catch (IOException unused3) {
                }
            }
            return null;
        } catch (Throwable th) {
            if (inputStream != null) {
                try {
                    inputStream.close();
                } catch (IOException unused4) {
                }
            }
            throw th;
        }
    }

    public static String getFileMD5(String str) {
        return getFileMD5(new File(str));
    }

    public static String getFileSha1(String str) {
        return getFileMD5(new File(str));
    }

    public static String getFileType(String str) {
        try {
            return mFileTypes.get(getFileHeader(new FileInputStream(str)));
        } catch (FileNotFoundException e2) {
            e2.printStackTrace();
            return EnvironmentCompat.MEDIA_UNKNOWN;
        }
    }

    public static float getSimilarityRatio(String str, String str2) {
        return 1.0f - (compare(str, str2) / Math.max(str.length(), str2.length()));
    }

    private static int min(int i2, int i3, int i4) {
        if (i2 >= i3) {
            i2 = i3;
        }
        return i2 < i4 ? i2 : i4;
    }

    public static byte[] readAll(InputStream inputStream) {
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream(8192);
        byte[] bArr = new byte[8192];
        while (true) {
            int read = inputStream.read(bArr);
            if (-1 == read) {
                byte[] byteArray = byteArrayOutputStream.toByteArray();
                byteArrayOutputStream.close();
                return byteArray;
            }
            byteArrayOutputStream.write(bArr, 0, read);
        }
    }

    public static LuaString readApkFile(String str) {
        ZipFile zipFile = new ZipFile(LuaApplication.getInstance().getPackageCodePath());
        return new LuaString(readAll(zipFile.getInputStream(zipFile.getEntry(str))));
    }

    public static byte[] readAsset(Context context, String str) {
        InputStream open = context.getAssets().open(str);
        byte[] readAll = readAll(open);
        open.close();
        return readAll;
    }

    public static byte[] readZip(String str, String str2) {
        ZipFile zipFile = new ZipFile(str);
        return readAll(zipFile.getInputStream(zipFile.getEntry(str2)));
    }

    public static LuaString readZipFile(String str, String str2) {
        ZipFile zipFile = new ZipFile(str);
        return new LuaString(readAll(zipFile.getInputStream(zipFile.getEntry(str2))));
    }

    public static boolean rmDir(File file) {
        if (file.isDirectory()) {
            for (File file2 : file.listFiles()) {
                rmDir(file2);
            }
        }
        return file.delete();
    }

    public static void unZip(String str) {
        unZip(str, new File(str).getParent(), "");
    }

    public static boolean zip(String str) {
        return zip(str, new File(str).getParent());
    }

    public int checkPixel(int i2, int i3, int[][] iArr) {
        int i4 = iArr[i2][i3];
        if (i3 + 30 < iArr[i2].length) {
            int i5 = 0;
            for (int i6 = 1; i6 <= 30; i6++) {
                if (iArr[i2][i3 + i6] == 0) {
                    i5++;
                }
            }
            if (i5 > 15) {
                return 0;
            }
        }
        return i4;
    }

    public int getDifferenceValue(String str, String str2) {
        new File(str);
        new File(str2);
        try {
            Bitmap decodeFile = BitmapFactory.decodeFile(str);
            Bitmap decodeFile2 = BitmapFactory.decodeFile(str2);
            int width = decodeFile.getWidth();
            int height = decodeFile.getHeight();
            int[][] iArr = (int[][]) Array.newInstance((Class<?>) int.class, width, height);
            for (int i2 = 1; i2 < width; i2++) {
                for (int i3 = 1; i3 < height; i3++) {
                    if (decodeFile.getPixel(i2, i3) == decodeFile2.getPixel(i2, i3)) {
                        iArr[i2 - 1][i3 - 1] = 0;
                    } else {
                        iArr[i2 - 1][i3 - 1] = 1;
                    }
                }
            }
            int i4 = 999;
            int i5 = -1;
            for (int i6 = 0; i6 < iArr.length; i6++) {
                for (int i7 = 0; i7 < iArr[i6].length; i7++) {
                    if (iArr[i6][i7] == 1) {
                        iArr[i6][i7] = checkPixel(i6, i7, iArr);
                        if (iArr[i6][i7] == 1) {
                            if (i6 > i5) {
                                i5 = i6;
                            } else if (i6 < i4) {
                                i4 = i6;
                            }
                        }
                    }
                }
            }
            return (i5 + i4) / 2;
        } catch (Exception e2) {
            e2.printStackTrace();
            return 0;
        }
    }

    public BitmapDrawable toBlack(String str, float f2, int i2, int i3) {
        Bitmap decodeFile = BitmapFactory.decodeFile(str);
        int width = decodeFile.getWidth();
        int height = decodeFile.getHeight();
        Bitmap.createBitmap(width, height, Bitmap.Config.RGB_565);
        int i4 = width * height;
        int[] iArr = new int[i4];
        float[] fArr = new float[i4];
        float[] fArr2 = new float[3];
        float f3 = 0.0f;
        for (int i5 = 0; i5 < height; i5++) {
            for (int i6 = 0; i6 < width; i6++) {
                Color.colorToHSV(decodeFile.getPixel(i6, i5), fArr2);
                fArr[(width * i5) + i6] = fArr2[2];
                f3 += fArr2[2];
            }
        }
        float f4 = (f3 / i4) * f2;
        int[][] iArr2 = (int[][]) Array.newInstance((Class<?>) int.class, width, height);
        for (int i7 = 0; i7 < height; i7++) {
            for (int i8 = 0; i8 < width; i8++) {
                int i9 = (width * i7) + i8;
                if (fArr[i9] > f4) {
                    iArr[i9] = -1;
                    iArr2[i8][i7] = 1;
                } else {
                    iArr[i9] = -16777216;
                    iArr2[i8][i7] = 0;
                }
            }
        }
        for (int i10 = width / 2; i10 < width - 10; i10++) {
            int i11 = width / 3;
            while (true) {
                if (i11 >= width) {
                    break;
                }
                if (check(i10, i11, iArr2, i2, i3)) {
                    Log.i("find_color", i10 + "");
                    break;
                }
                i11++;
            }
        }
        return new BitmapDrawable(Bitmap.createBitmap(iArr, width, height, Bitmap.Config.RGB_565));
    }

    public static boolean copyDir(File file, File file2) {
        File parentFile = file2.getParentFile();
        if (!parentFile.exists()) {
            parentFile.mkdirs();
        }
        if (!file.isDirectory()) {
            try {
                if (!file2.exists()) {
                    file2.createNewFile();
                }
                return copyFile(new FileInputStream(file), new FileOutputStream(file2));
            } catch (IOException e2) {
                Log.i("lua", e2.getMessage());
                return false;
            }
        }
        File[] listFiles = file.listFiles();
        boolean z = true;
        if (listFiles != null && listFiles.length != 0) {
            for (File file3 : listFiles) {
                z = copyDir(file3, new File(file2, file3.getName()));
            }
        } else if (!file2.exists()) {
            return file2.mkdirs();
        }
        return z;
    }

    public static String getFileMD5(File file) {
        try {
            return getFileMD5(new FileInputStream(file));
        } catch (FileNotFoundException unused) {
            return null;
        }
    }

    public static String getFileSha1(File file) {
        try {
            return getFileSha1(new FileInputStream(file));
        } catch (FileNotFoundException unused) {
            return null;
        }
    }

    public static void unZip(String str, boolean z) {
        if (!z) {
            unZip(str);
            return;
        }
        String name = new File(str).getName();
        int lastIndexOf = name.lastIndexOf(".");
        if (lastIndexOf > 0) {
            name = name.substring(0, lastIndexOf);
        }
        int indexOf = name.indexOf("_");
        if (indexOf > 0) {
            name = name.substring(0, indexOf);
        }
        int indexOf2 = name.indexOf("(");
        if (indexOf2 > 0) {
            name = name.substring(0, indexOf2);
        }
        unZip(str, new File(str).getParent() + File.separator + name, "");
    }

    public static boolean zip(String str, String str2) {
        return zip(str, str2, new File(str).getName() + ".zip");
    }

    public static void copyFile(String str, String str2) {
        try {
            copyFile(new FileInputStream(str), new FileOutputStream(str2));
        } catch (IOException e2) {
            Log.i("lua", e2.getMessage());
        }
    }

    public static String getFileMD5(InputStream inputStream) {
        byte[] bArr = new byte[8192];
        try {
            try {
                MessageDigest messageDigest = MessageDigest.getInstance("MD5");
                while (true) {
                    int read = inputStream.read(bArr);
                    if (read == -1) {
                        break;
                    }
                    messageDigest.update(bArr, 0, read);
                }
                return new BigInteger(1, messageDigest.digest()).toString(16);
            } catch (Exception e2) {
                e2.printStackTrace();
                try {
                    inputStream.close();
                } catch (Exception e3) {
                    e3.printStackTrace();
                }
                return null;
            }
        } finally {
            try {
                inputStream.close();
            } catch (Exception e4) {
                e4.printStackTrace();
            }
        }
    }

    public static String getFileSha1(InputStream inputStream) {
        byte[] bArr = new byte[8192];
        try {
            try {
                MessageDigest messageDigest = MessageDigest.getInstance("SHA-1");
                while (true) {
                    int read = inputStream.read(bArr);
                    if (read == -1) {
                        break;
                    }
                    messageDigest.update(bArr, 0, read);
                }
                return new BigInteger(1, messageDigest.digest()).toString(16);
            } catch (Exception e2) {
                e2.printStackTrace();
                try {
                    inputStream.close();
                } catch (Exception e3) {
                    e3.printStackTrace();
                }
                return null;
            }
        } finally {
            try {
                inputStream.close();
            } catch (Exception e4) {
                e4.printStackTrace();
            }
        }
    }

    public static String getFileType(File file) {
        try {
            return mFileTypes.get(getFileHeader(new FileInputStream(file)));
        } catch (FileNotFoundException e2) {
            e2.printStackTrace();
            return EnvironmentCompat.MEDIA_UNKNOWN;
        }
    }

    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Type inference failed for: r4v13, types: [java.lang.String] */
    /* JADX WARN: Unsupported multi-entry loop pattern (BACK_EDGE: B:56:0x005f -> B:20:0x007c). Please report as a decompilation issue!!! */
    public static boolean zip(String str, String str2, String str3) {
        CheckedOutputStream checkedOutputStream;
        ZipOutputStream zipOutputStream;
        File file = new File(str);
        File file2 = new File(str2, str3);
        boolean z = false;
        if (!file2.getParentFile().exists() && !file2.getParentFile().mkdirs()) {
            return false;
        }
        if (file2.exists()) {
            try {
                file2.createNewFile();
            } catch (IOException unused) {
                return false;
            }
        }
        ZipOutputStream zipOutputStream2 = null;
        ZipOutputStream zipOutputStream3 = null;
        zipOutputStream2 = null;
        try {
            try {
                try {
                    checkedOutputStream = new CheckedOutputStream(new FileOutputStream(file2), new Adler32());
                    zipOutputStream = new ZipOutputStream(new BufferedOutputStream(checkedOutputStream));
                } catch (Throwable th) {
                    th = th;
                }
            } catch (FileNotFoundException e2) {
                e = e2;
            }
        } catch (IOException e3) {
            e3.printStackTrace();
            zipOutputStream2 = zipOutputStream2;
        }
        try {
            compress(file, zipOutputStream, "");
            checkedOutputStream.getChecksum().getValue();
            z = true;
            try {
                zipOutputStream.closeEntry();
            } catch (IOException e4) {
                e4.printStackTrace();
            }
            zipOutputStream.close();
            zipOutputStream2 = r4;
        } catch (FileNotFoundException e5) {
            e = e5;
            zipOutputStream3 = zipOutputStream;
            e.printStackTrace();
            zipOutputStream2 = zipOutputStream3;
            if (zipOutputStream3 != null) {
                try {
                    zipOutputStream3.closeEntry();
                } catch (IOException e6) {
                    e6.printStackTrace();
                }
                zipOutputStream3.close();
                zipOutputStream2 = zipOutputStream3;
            }
            return z;
        } catch (Throwable th2) {
            th = th2;
            zipOutputStream2 = zipOutputStream;
            if (zipOutputStream2 != null) {
                try {
                    zipOutputStream2.closeEntry();
                } catch (IOException e7) {
                    e7.printStackTrace();
                }
                try {
                    zipOutputStream2.close();
                } catch (IOException e8) {
                    e8.printStackTrace();
                }
            }
            throw th;
        }
        return z;
    }

    public static boolean copyFile(InputStream inputStream, OutputStream outputStream) {
        try {
            byte[] bArr = new byte[8192];
            while (true) {
                int read = inputStream.read(bArr);
                if (read == -1) {
                    return true;
                }
                outputStream.write(bArr, 0, read);
            }
        } catch (Exception e2) {
            Log.i("lua", e2.getMessage());
            return false;
        }
    }

    public static String getFileType(InputStream inputStream) {
        return mFileTypes.get(getFileHeader(inputStream));
    }

    public static void rmDir(File file, String str) {
        if (file.isDirectory()) {
            for (File file2 : file.listFiles()) {
                rmDir(file2, str);
            }
            file.delete();
        }
        if (file.getName().endsWith(str)) {
            file.delete();
        }
    }

    public static void unZip(String str, String str2) {
        unZip(str, str2, "");
    }

    public static void unZip(String str, String str2, String str3) {
        ZipFile zipFile = new ZipFile(str);
        Enumeration<? extends ZipEntry> entries = zipFile.entries();
        while (entries.hasMoreElements()) {
            ZipEntry nextElement = entries.nextElement();
            String name = nextElement.getName();
            if (name.startsWith(str3)) {
                if (nextElement.isDirectory()) {
                    File file = new File(str2 + File.separator + name);
                    if (!file.exists()) {
                        file.mkdirs();
                    }
                } else {
                    StringBuilder sb = new StringBuilder();
                    sb.append(str2);
                    String str4 = File.separator;
                    sb.append(str4);
                    sb.append(name);
                    File parentFile = new File(sb.toString()).getParentFile();
                    if (!parentFile.exists() && !parentFile.mkdirs()) {
                        throw new RuntimeException("create file " + parentFile.getName() + " fail");
                    }
                    FileOutputStream fileOutputStream = new FileOutputStream(str2 + str4 + name);
                    InputStream inputStream = zipFile.getInputStream(nextElement);
                    byte[] bArr = new byte[8192];
                    while (true) {
                        int read = inputStream.read(bArr);
                        if (read == -1) {
                            break;
                        } else {
                            fileOutputStream.write(bArr, 0, read);
                        }
                    }
                    fileOutputStream.close();
                    inputStream.close();
                }
            }
        }
        zipFile.close();
    }
}
