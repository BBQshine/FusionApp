package com.androlua.util;

import com.androlua.LuaApplication;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.security.Key;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.SecureRandom;
import javax.crypto.Cipher;

/* loaded from: classes.dex */
public class RSASecurity {
    private static final String ALGORITHM = "RSA";
    private static final int KEY_SIZE = 1024;
    private static String PUBLIC_KEY_FILE = LuaApplication.getInstance().getLuaExtDir("PublicKey");
    private static String PRIVATE_KEY_FILE = LuaApplication.getInstance().getLuaExtDir("PrivateKey");

    public static byte[] decrypt(byte[] bArr) {
        ObjectInputStream objectInputStream;
        ObjectInputStream objectInputStream2 = null;
        try {
            try {
                objectInputStream = new ObjectInputStream(new FileInputStream(PRIVATE_KEY_FILE));
            } catch (Exception e2) {
                throw e2;
            }
        } catch (Throwable th) {
            th = th;
        }
        try {
            Key key = (Key) objectInputStream.readObject();
            objectInputStream.close();
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(2, key);
            return cipher.doFinal(bArr);
        } catch (Exception e3) {
            throw e3;
        } catch (Throwable th2) {
            th = th2;
            objectInputStream2 = objectInputStream;
            objectInputStream2.close();
            throw th;
        }
    }

    public static byte[] encrypt(String str) {
        ObjectInputStream objectInputStream;
        generateKeyPair();
        ObjectInputStream objectInputStream2 = null;
        try {
            try {
                objectInputStream = new ObjectInputStream(new FileInputStream(PUBLIC_KEY_FILE));
            } catch (Throwable th) {
                th = th;
            }
            try {
                Key key = (Key) objectInputStream.readObject();
                objectInputStream.close();
                Cipher cipher = Cipher.getInstance(ALGORITHM);
                cipher.init(1, key);
                return cipher.doFinal(str.getBytes());
            } catch (Exception e2) {
                throw e2;
            } catch (Throwable th2) {
                th = th2;
                objectInputStream2 = objectInputStream;
                objectInputStream2.close();
                throw th;
            }
        } catch (Exception e3) {
            throw e3;
        }
    }

    public static void generateKeyPair() {
        ObjectOutputStream objectOutputStream;
        ObjectOutputStream objectOutputStream2;
        SecureRandom secureRandom = new SecureRandom();
        KeyPairGenerator keyPairGenerator = KeyPairGenerator.getInstance(ALGORITHM);
        keyPairGenerator.initialize(1024, secureRandom);
        keyPairGenerator.initialize(1024);
        KeyPair generateKeyPair = keyPairGenerator.generateKeyPair();
        PublicKey publicKey = generateKeyPair.getPublic();
        PrivateKey privateKey = generateKeyPair.getPrivate();
        ObjectOutputStream objectOutputStream3 = null;
        try {
            objectOutputStream2 = new ObjectOutputStream(new FileOutputStream(PUBLIC_KEY_FILE));
            try {
                objectOutputStream = new ObjectOutputStream(new FileOutputStream(PRIVATE_KEY_FILE));
            } catch (Exception e2) {
                e = e2;
                objectOutputStream = null;
            } catch (Throwable th) {
                th = th;
                objectOutputStream = null;
            }
        } catch (Exception e3) {
            e = e3;
            objectOutputStream = null;
        } catch (Throwable th2) {
            th = th2;
            objectOutputStream = null;
        }
        try {
            objectOutputStream2.writeObject(publicKey);
            objectOutputStream.writeObject(privateKey);
            objectOutputStream2.close();
            objectOutputStream.close();
        } catch (Exception e4) {
            e = e4;
            objectOutputStream3 = objectOutputStream2;
            try {
                throw e;
            } catch (Throwable th3) {
                th = th3;
                objectOutputStream3.close();
                objectOutputStream.close();
                throw th;
            }
        } catch (Throwable th4) {
            th = th4;
            objectOutputStream3 = objectOutputStream2;
            objectOutputStream3.close();
            objectOutputStream.close();
            throw th;
        }
    }
}
