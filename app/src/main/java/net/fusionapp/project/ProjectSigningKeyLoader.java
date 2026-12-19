package net.fusionapp.project;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.KeyStore;
import java.security.MessageDigest;
import java.security.PrivateKey;
import java.security.cert.Certificate;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Enumeration;
import java.util.List;
import java.util.Locale;

import javax.crypto.EncryptedPrivateKeyInfo;

/**
 * Loads a project's selected signing key without relying on the desktop JDK's
 * "JKS" KeyStore provider (Android 15's providers only expose BKS/PKCS12).
 *
 * <p>The JKS parser follows the public JKS file layout and the legacy
 * KeyProtector SHA-1 XOR private-key protection used by keytool/storetype JKS.
 * Modern keytool defaults to PKCS#12 even for a .jks filename, so PKCS#12 is
 * also accepted via Android's native PKCS12 KeyStore.</p>
 */
public final class ProjectSigningKeyLoader {

    private static final int JKS_MAGIC = 0xFEEDFEED;
    private static final int JKS_VERSION_1 = 1;
    private static final int JKS_VERSION_2 = 2;
    private static final int DIGEST_LEN = 20;
    private static final int SALT_LEN = 20;
    private static final String JKS_MAC_SEED = "Mighty Aphrodite";

    private ProjectSigningKeyLoader() {
    }

    public static final class LoadedKey {
        public final PrivateKey privateKey;
        public final List<X509Certificate> certificates;

        LoadedKey(PrivateKey privateKey, List<X509Certificate> certificates) {
            this.privateKey = privateKey;
            this.certificates = certificates;
        }
    }

    public static final class AliasInfo {
        public final String alias;
        public final List<String> privateKeyAliases;

        AliasInfo(String alias, List<String> privateKeyAliases) {
            this.alias = alias;
            this.privateKeyAliases = privateKeyAliases;
        }
    }

    /**
     * Loads and validates the private key + certificate chain.
     * Throws IOException with a user-readable message for wrong passwords, alias
     * mismatches, malformed files, or unsupported key algorithms.
     */
    public static LoadedKey load(byte[] fileBytes, String storePassword,
                                 String alias, String keyPassword) throws Exception {
        if (fileBytes == null || fileBytes.length < 20) {
            throw new IOException("密钥库文件为空或已损坏");
        }
        if (storePassword == null) {
            storePassword = "";
        }
        if (keyPassword == null) {
            keyPassword = "";
        }
        if (alias == null || alias.trim().isEmpty()) {
            throw new IOException("请填写密钥别名（alias）");
        }
        alias = alias.trim();
        if (isJks(fileBytes)) {
            return loadJks(fileBytes, storePassword, alias, keyPassword);
        }
        return loadPkcs12(fileBytes, storePassword, alias, keyPassword);
    }

    private static boolean isJks(byte[] data) {
        return data.length >= 4
                && (data[0] & 0xff) == 0xfe && (data[1] & 0xff) == 0xed
                && (data[2] & 0xff) == 0xfe && (data[3] & 0xff) == 0xed;
    }

    private static LoadedKey loadJks(byte[] data, String storePassword,
                                     String alias, String keyPassword) throws Exception {
        if (data.length <= 32) {
            throw new IOException("JKS 文件已损坏（长度不足）");
        }
        // The trailing 20 bytes are the keyed SHA-1. Verify it with the store
        // password before attempting to decrypt the private key.
        MessageDigest mac = MessageDigest.getInstance("SHA-1");
        mac.update(utf16be(storePassword));
        mac.update(JKS_MAC_SEED.getBytes(StandardCharsets.UTF_8));
        mac.update(data, 0, data.length - DIGEST_LEN);
        byte[] computedMac = mac.digest();
        byte[] actualMac = Arrays.copyOfRange(data, data.length - DIGEST_LEN, data.length);
        if (!MessageDigest.isEqual(computedMac, actualMac)) {
            throw new IOException("密钥库密码错误，或 JKS 文件已损坏");
        }

        DataInputStream in = new DataInputStream(
                new ByteArrayInputStream(data, 0, data.length - DIGEST_LEN));
        int magic = in.readInt();
        int version = in.readInt();
        if (magic != JKS_MAGIC || (version != JKS_VERSION_1 && version != JKS_VERSION_2)) {
            throw new IOException("不是有效的 JKS 密钥库文件");
        }
        int count = in.readInt();
        if (count < 0 || count > 100000) {
            throw new IOException("JKS 条目数量异常");
        }
        CertificateFactory certificateFactory = CertificateFactory.getInstance("X.509");
        int keyEntryCount = 0;
        byte[] matchedProtectedKey = null;
        List<X509Certificate> matchedChain = null;
        String matchedAlias = null;
        List<String> keyAliases = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            int tag = in.readInt();
            if (tag != 1 && tag != 2) {
                throw new IOException("JKS 包含无法识别的条目类型: " + tag);
            }
            String entryAlias = in.readUTF();
            in.readLong(); // entry timestamp
            if (tag == 1) {
                keyEntryCount++;
                keyAliases.add(entryAlias);
                byte[] protectedKey = readBytes(in);
                int chainLength = in.readInt();
                if (chainLength < 0 || chainLength > 1000) {
                    throw new IOException("JKS 证书链数量异常");
                }
                List<X509Certificate> chain = new ArrayList<>();
                for (int c = 0; c < chainLength; c++) {
                    if (version == JKS_VERSION_2) {
                        in.readUTF(); // certificate type, normally X.509
                    }
                    byte[] encoded = readBytes(in);
                    chain.add((X509Certificate) certificateFactory.generateCertificate(
                            new ByteArrayInputStream(encoded)));
                }
                if (matchedProtectedKey == null && entryAlias.equalsIgnoreCase(alias)) {
                    matchedProtectedKey = protectedKey;
                    matchedChain = chain;
                    matchedAlias = entryAlias;
                }
            } else {
                if (version == JKS_VERSION_2) {
                    in.readUTF();
                }
                readBytes(in); // trusted certificate entry only
            }
        }
        if (keyEntryCount == 0) {
            throw new IOException("JKS 中没有可用的私钥条目");
        }
        if (matchedProtectedKey == null) {
            throw new IOException("未找到私钥别名“" + alias + "”。可用别名："
                    + join(keyAliases));
        }
        if (matchedChain == null || matchedChain.isEmpty()) {
            throw new IOException("别名“" + matchedAlias + "”没有证书链，无法签名");
        }
        byte[] pkcs8 = recoverJksPrivateKey(matchedProtectedKey, keyPassword);
        PrivateKey privateKey = parsePrivateKey(pkcs8);
        return new LoadedKey(privateKey, matchedChain);
    }

    private static LoadedKey loadPkcs12(byte[] data, String storePassword,
                                        String alias, String keyPassword) throws Exception {
        KeyStore keyStore = KeyStore.getInstance("PKCS12");
        try {
            keyStore.load(new ByteArrayInputStream(data), storePassword.toCharArray());
        } catch (Throwable t) {
            throw new IOException("密钥库密码错误，或文件不是有效的 JKS/PKCS12 密钥库", t);
        }
        String actualAlias = findAlias(keyStore, alias);
        if (actualAlias == null) {
            List<String> aliases = listPrivateKeyAliases(keyStore);
            throw new IOException("未找到私钥别名“" + alias + "”。可用别名：" + join(aliases));
        }
        try {
            if (!keyStore.isKeyEntry(actualAlias)) {
                throw new IOException("别名“" + actualAlias + "”不是私钥条目");
            }
            java.security.Key key = keyStore.getKey(actualAlias, keyPassword.toCharArray());
            if (!(key instanceof PrivateKey)) {
                throw new IOException("别名“" + actualAlias + "”不包含私钥");
            }
            Certificate[] chain = keyStore.getCertificateChain(actualAlias);
            if (chain == null || chain.length == 0) {
                throw new IOException("别名“" + actualAlias + "”没有证书链，无法签名");
            }
            List<X509Certificate> certificates = new ArrayList<>();
            for (Certificate certificate : chain) {
                if (!(certificate instanceof X509Certificate)) {
                    throw new IOException("证书链中有非 X.509 证书");
                }
                certificates.add((X509Certificate) certificate);
            }
            return new LoadedKey((PrivateKey) key, certificates);
        } catch (IOException e) {
            throw e;
        } catch (Throwable t) {
            throw new IOException("密钥密码错误，或无法读取别名“" + actualAlias + "”的私钥", t);
        }
    }

    private static String findAlias(KeyStore keyStore, String wanted) throws Exception {
        if (keyStore.containsAlias(wanted)) {
            return wanted;
        }
        Enumeration<String> aliases = keyStore.aliases();
        while (aliases.hasMoreElements()) {
            String candidate = aliases.nextElement();
            if (candidate.equalsIgnoreCase(wanted)) {
                return candidate;
            }
        }
        return null;
    }

    private static List<String> listPrivateKeyAliases(KeyStore keyStore) throws Exception {
        List<String> result = new ArrayList<>();
        Enumeration<String> aliases = keyStore.aliases();
        while (aliases.hasMoreElements()) {
            String candidate = aliases.nextElement();
            if (keyStore.isKeyEntry(candidate)) {
                result.add(candidate);
            }
        }
        return result;
    }

    private static String join(List<String> items) {
        StringBuilder out = new StringBuilder();
        for (String item : items) {
            if (out.length() > 0) {
                out.append(", ");
            }
            out.append(item);
        }
        return out.length() == 0 ? "（无私钥条目）" : out.toString();
    }

    private static byte[] readBytes(DataInputStream in) throws IOException {
        int length = in.readInt();
        if (length < 0 || length > 64 * 1024 * 1024) {
            throw new IOException("JKS 条目长度异常");
        }
        byte[] data = new byte[length];
        in.readFully(data);
        return data;
    }

    /** Recover the PKCS#8 bytes from JKS's proprietary protected-key blob. */
    private static byte[] recoverJksPrivateKey(byte[] protectedKeyBytes, String password)
            throws Exception {
        EncryptedPrivateKeyInfo info = new EncryptedPrivateKeyInfo(protectedKeyBytes);
        byte[] protectedKey = info.getEncryptedData();
        if (protectedKey == null || protectedKey.length <= SALT_LEN + DIGEST_LEN) {
            throw new IOException("JKS 私钥数据已损坏");
        }
        int encryptedLength = protectedKey.length - SALT_LEN - DIGEST_LEN;
        byte[] salt = Arrays.copyOfRange(protectedKey, 0, SALT_LEN);
        byte[] encrypted = Arrays.copyOfRange(protectedKey, SALT_LEN,
                SALT_LEN + encryptedLength);
        byte[] storedDigest = Arrays.copyOfRange(protectedKey,
                SALT_LEN + encryptedLength, protectedKey.length);
        byte[] passwordBytes = utf16be(password);
        MessageDigest digest = MessageDigest.getInstance("SHA-1");
        byte[] previous = salt;
        byte[] xorKey = new byte[encryptedLength];
        int offset = 0;
        while (offset < encryptedLength) {
            digest.update(passwordBytes);
            digest.update(previous);
            previous = digest.digest();
            int copy = Math.min(DIGEST_LEN, encryptedLength - offset);
            System.arraycopy(previous, 0, xorKey, offset, copy);
            offset += copy;
        }
        byte[] plainKey = new byte[encryptedLength];
        for (int i = 0; i < encryptedLength; i++) {
            plainKey[i] = (byte) (encrypted[i] ^ xorKey[i]);
        }
        digest.update(passwordBytes);
        digest.update(plainKey);
        byte[] check = digest.digest();
        if (!MessageDigest.isEqual(check, storedDigest)) {
            throw new IOException("密钥密码错误，无法解密该别名对应的私钥");
        }
        return plainKey;
    }

    private static PrivateKey parsePrivateKey(byte[] pkcs8) throws IOException {
        PKCS8EncodedKeySpec spec = new PKCS8EncodedKeySpec(pkcs8);
        String[] algorithms = {"RSA", "EC", "DSA"};
        Throwable last = null;
        for (String algorithm : algorithms) {
            try {
                return KeyFactory.getInstance(algorithm).generatePrivate(spec);
            } catch (Throwable t) {
                last = t;
            }
        }
        throw new IOException("无法识别私钥算法（支持 RSA / EC / DSA）", last);
    }

    private static byte[] utf16be(String value) {
        byte[] out = new byte[value.length() * 2];
        for (int i = 0, j = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            out[j++] = (byte) (c >>> 8);
            out[j++] = (byte) c;
        }
        return out;
    }
}
