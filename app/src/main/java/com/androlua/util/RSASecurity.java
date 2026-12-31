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
import java.security.SecureRandom;

import javax.crypto.Cipher;

/**
 * Dead AndroLua RSA helper, restored from fusionapp-libs.jar (formerly
 * com.androlua.util.RSASecurity). The class has no callers in the IDE; its static
 * paths use the no-arg getLuaExtDir() plus concat (the behaviour that
 * PatchRsaSecurity used to inject) so merely loading the class no longer creates
 * PublicKey / PrivateKey directories.
 */
public class RSASecurity {

    private static final String ALGORITHM = "RSA";
    private static final int KEY_SIZE = 1024;
    private static final String PRIVATE_KEY_FILE;
    private static final String PUBLIC_KEY_FILE;

    static {
        PUBLIC_KEY_FILE = LuaApplication.getInstance().getLuaExtDir().concat("/PublicKey");
        PRIVATE_KEY_FILE = LuaApplication.getInstance().getLuaExtDir().concat("/PrivateKey");
    }

    public static byte[] decrypt(byte[] data) {
        try {
            try (ObjectInputStream input =
                         new ObjectInputStream(new FileInputStream(PRIVATE_KEY_FILE))) {
                Key key = (Key) input.readObject();
                Cipher cipher = Cipher.getInstance(ALGORITHM);
                cipher.init(Cipher.DECRYPT_MODE, key);
                return cipher.doFinal(data);
            }
        } catch (Exception error) {
            throw new RuntimeException(error);
        }
    }

    public static byte[] encrypt(String text) {
        try {
            generateKeyPair();
            try (ObjectInputStream input =
                         new ObjectInputStream(new FileInputStream(PUBLIC_KEY_FILE))) {
                Key key = (Key) input.readObject();
                Cipher cipher = Cipher.getInstance(ALGORITHM);
                cipher.init(Cipher.ENCRYPT_MODE, key);
                return cipher.doFinal(text.getBytes());
            }
        } catch (Exception error) {
            throw new RuntimeException(error);
        }
    }

    public static void generateKeyPair() {
        try {
            SecureRandom random = new SecureRandom();
            KeyPairGenerator generator = KeyPairGenerator.getInstance(ALGORITHM);
            generator.initialize(KEY_SIZE, random);
            KeyPair pair = generator.generateKeyPair();
            try (ObjectOutputStream publicOut =
                         new ObjectOutputStream(new FileOutputStream(PUBLIC_KEY_FILE));
                 ObjectOutputStream privateOut =
                         new ObjectOutputStream(new FileOutputStream(PRIVATE_KEY_FILE))) {
                publicOut.writeObject(pair.getPublic());
                privateOut.writeObject(pair.getPrivate());
            }
        } catch (Exception error) {
            throw new RuntimeException(error);
        }
    }
}
