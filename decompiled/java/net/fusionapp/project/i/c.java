package net.fusionapp.project.i;

import com.bumptech.glide.load.Key;
import java.io.ByteArrayOutputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.PrintStream;
import java.security.DigestOutputStream;
import java.security.KeyFactory;
import java.security.MessageDigest;
import java.security.PrivateKey;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.KeySpec;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.Map;
import java.util.TreeMap;
import java.util.jar.Attributes;
import java.util.jar.Manifest;
import java.util.regex.Pattern;
import javax.crypto.Cipher;
import javax.crypto.EncryptedPrivateKeyInfo;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import net.fusionapp.project.i.d.e;
import net.fusionapp.project.i.d.f;

/* compiled from: Signer.java */
/* loaded from: classes2.dex */
public class c {
    static PrivateKey b;
    static X509Certificate c;
    static byte[] d;
    private static Pattern a = Pattern.compile("^META-INF/(.*)[.](SF|RSA|DSA)$");

    /* renamed from: e, reason: collision with root package name */
    private static c f2651e = new c();

    private static Manifest a(Map<String, net.fusionapp.project.i.d.b> map) {
        Pattern pattern;
        map.get("META-INF/MANIFEST.MF");
        Manifest manifest = new Manifest();
        Attributes mainAttributes = manifest.getMainAttributes();
        mainAttributes.putValue("Manifest-Version", "1.0");
        mainAttributes.putValue("Created-By", "1.0 (Android SignApk)");
        MessageDigest messageDigest = MessageDigest.getInstance("SHA1");
        byte[] bArr = new byte[4096];
        TreeMap treeMap = new TreeMap();
        treeMap.putAll(map);
        for (net.fusionapp.project.i.d.b bVar : treeMap.values()) {
            String g2 = bVar.g();
            if (!bVar.k() && !g2.equals("META-INF/MANIFEST.MF") && !g2.equals("META-INF/CERT.SF") && !g2.equals("META-INF/CERT.RSA") && ((pattern = a) == null || !pattern.matcher(g2).matches())) {
                InputStream e2 = bVar.e();
                while (true) {
                    int read = e2.read(bArr);
                    if (read <= 0) {
                        break;
                    }
                    messageDigest.update(bArr, 0, read);
                }
                Attributes attributes = new Attributes();
                attributes.putValue("SHA1-Digest", a.a(messageDigest.digest()));
                manifest.getEntries().put(g2, attributes);
            }
        }
        return manifest;
    }

    private static void b(Manifest manifest, Map<String, net.fusionapp.project.i.d.b> map, f fVar, long j2) {
        ArrayList arrayList = new ArrayList(manifest.getEntries().keySet());
        Collections.sort(arrayList);
        Iterator it2 = arrayList.iterator();
        while (it2.hasNext()) {
            net.fusionapp.project.i.d.b bVar = map.get((String) it2.next());
            bVar.n(j2);
            fVar.c(bVar);
        }
    }

    private static KeySpec c(byte[] bArr, String str) {
        try {
            EncryptedPrivateKeyInfo encryptedPrivateKeyInfo = new EncryptedPrivateKeyInfo(bArr);
            SecretKey generateSecret = SecretKeyFactory.getInstance(encryptedPrivateKeyInfo.getAlgName()).generateSecret(new PBEKeySpec(str.toCharArray()));
            Cipher cipher = Cipher.getInstance(encryptedPrivateKeyInfo.getAlgName());
            cipher.init(2, generateSecret, encryptedPrivateKeyInfo.getAlgParameters());
            try {
                return encryptedPrivateKeyInfo.getKeySpec(cipher);
            } catch (InvalidKeySpecException e2) {
                System.err.println("PrivateKey may be bad.");
                throw e2;
            }
        } catch (IOException unused) {
            return null;
        }
    }

    private static void d(Manifest manifest, OutputStream outputStream) {
        outputStream.write("Signature-Version: 1.0\r\n".getBytes());
        outputStream.write("Created-By: 1.0 (Android SignApk)\r\n".getBytes());
        MessageDigest messageDigest = MessageDigest.getInstance("SHA1");
        PrintStream printStream = new PrintStream((OutputStream) new DigestOutputStream(new ByteArrayOutputStream(), messageDigest), true, Key.STRING_CHARSET_NAME);
        manifest.write(printStream);
        printStream.flush();
        outputStream.write(("SHA1-Digest-Manifest: " + a.a(messageDigest.digest()) + "\r\n\r\n").getBytes());
        for (Map.Entry<String, Attributes> entry : manifest.getEntries().entrySet()) {
            String str = "Name: " + entry.getKey() + "\r\n";
            printStream.print(str);
            for (Map.Entry<Object, Object> entry2 : entry.getValue().entrySet()) {
                printStream.print(entry2.getKey() + ": " + entry2.getValue() + "\r\n");
            }
            printStream.print("\r\n");
            printStream.flush();
            outputStream.write(str.getBytes());
            outputStream.write(("SHA1-Digest: " + a.a(messageDigest.digest()) + "\r\n\r\n").getBytes());
        }
    }

    private static byte[] f(InputStream inputStream) {
        byte[] bArr = new byte[1024];
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        while (true) {
            int read = inputStream.read(bArr, 0, 1024);
            if (read == -1) {
                return byteArrayOutputStream.toByteArray();
            }
            byteArrayOutputStream.write(bArr, 0, read);
        }
    }

    private static PrivateKey g(InputStream inputStream) {
        KeySpec c2;
        try {
            byte[] f2 = f(inputStream);
            c2 = c(f2, "");
            if (c2 == null) {
                c2 = new PKCS8EncodedKeySpec(f2);
            }
            return KeyFactory.getInstance("RSA").generatePrivate(c2);
        } catch (InvalidKeySpecException unused) {
            return KeyFactory.getInstance("DSA").generatePrivate(c2);
        } finally {
            inputStream.close();
        }
    }

    private static X509Certificate h(InputStream inputStream) {
        try {
            return (X509Certificate) CertificateFactory.getInstance("X.509").generateCertificate(inputStream);
        } finally {
            inputStream.close();
        }
    }

    public static void i(String str, String str2) {
        f fVar;
        e eVar = null;
        try {
            try {
                f2651e.e();
                e e2 = e.e(str);
                try {
                    Map<String, net.fusionapp.project.i.d.b> c2 = e2.c();
                    fVar = new f(new FileOutputStream(str2));
                    try {
                        long time = c.getNotBefore().getTime() + 3600000;
                        Manifest a2 = a(c2);
                        net.fusionapp.project.i.d.b bVar = new net.fusionapp.project.i.d.b("META-INF/MANIFEST.MF");
                        bVar.n(time);
                        a2.write(bVar.h());
                        fVar.c(bVar);
                        net.fusionapp.project.i.d.b bVar2 = new net.fusionapp.project.i.d.b("META-INF/CERT.SF");
                        bVar2.n(time);
                        b a3 = b.a();
                        a3.b(b);
                        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
                        d(a2, byteArrayOutputStream);
                        byte[] byteArray = byteArrayOutputStream.toByteArray();
                        bVar2.h().write(byteArray);
                        fVar.c(bVar2);
                        a3.d(byteArray);
                        net.fusionapp.project.i.d.b bVar3 = new net.fusionapp.project.i.d.b("META-INF/CERT.RSA");
                        bVar3.n(time);
                        j(a3, c, bVar3.h());
                        fVar.c(bVar3);
                        b(a2, c2, fVar, time);
                        if (e2 != null) {
                            e2.a();
                        }
                    } catch (Exception unused) {
                        eVar = e2;
                        if (eVar != null) {
                            eVar.a();
                        }
                        if (fVar == null) {
                            return;
                        }
                        fVar.a();
                    } catch (Throwable th) {
                        th = th;
                        eVar = e2;
                        if (eVar != null) {
                            try {
                                eVar.a();
                            } catch (IOException unused2) {
                                throw th;
                            }
                        }
                        if (fVar != null) {
                            fVar.a();
                        }
                        throw th;
                    }
                } catch (Exception unused3) {
                    fVar = null;
                } catch (Throwable th2) {
                    th = th2;
                    fVar = null;
                }
            } catch (IOException unused4) {
                return;
            }
        } catch (Exception unused5) {
            fVar = null;
        } catch (Throwable th3) {
            th = th3;
            fVar = null;
        }
        fVar.a();
    }

    private static void j(b bVar, X509Certificate x509Certificate, OutputStream outputStream) {
        outputStream.write(d);
        outputStream.write(bVar.c());
    }

    public void e() {
        b = g(net.fusionapp.project.i.e.a.a());
        c = h(net.fusionapp.project.i.e.c.a());
        d = f(net.fusionapp.project.i.e.b.a());
    }
}
