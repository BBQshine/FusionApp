package net.fusionapp.project;

import android.util.Log;

import com.android.apksig.ApkSigner;
import com.androlua.LuaApplication;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.ArrayList;
import java.util.List;

/**
 * Replaces the old custom JAR-only Signer used by ProjectBuilder.
 *
 * <p>Uses Android's official apksig implementation so the rebuilt APK is signed with
 * both JAR (v1) and APK Signature Scheme v2 while keeping ZIP entry names in their
 * original UTF-8 form. The old in-house zip writer wrote character counts instead of
 * UTF-8 byte counts for name lengths, which corrupted APKs containing Chinese paths.</p>
 */
public final class ProjectApkSigner {

    private static final String TAG = "FusionBuild";
    private static final String SIGNER_NAME = "CERT";

    private ProjectApkSigner() {
    }

    /**
     * Same name/signature as the old {@code net.fusionapp.project.i.c.i(String,String)}
     * call, so the ProjectBuilder bytecode hook can simply retarget that invocation.
     */
    public static void i(String inputPath, String outputPath) {
        i(inputPath, outputPath, null);
    }

    /**
     * @param projectDir when non-null, .signing/signing.json in this project selects
     *                   either the IDE default key or a project-local JKS plus the
     *                   requested V1/V2/V3 signature scheme.
     */
    public static void i(String inputPath, String outputPath, File projectDir) {
        File input = new File(inputPath);
        File output = new File(outputPath);
        File alignedInput = new File(inputPath + ".aligned");
        try {
            boolean optimizePerformance = false;
            try {
                optimizePerformance = ApkPerformanceOptimizer.isEnabled(
                        LuaApplication.getInstance());
            } catch (Throwable preferenceError) {
                Log.w(TAG, "APK optimization setting could not be read; using off",
                        preferenceError);
            }
            // LuaUtil.zip deflates every entry. Android 11+ / targetSdk 30+
            // rejects a packaged APK with compressed or unaligned
            // resources.arsc (-124), so rewrite/store/align it before signing.
            // When the "APK优化" setting is on, images/audio/etc are also stored
            // uncompressed at 4K boundaries in the same rewrite pass.
            ApkAligner.alignForTarget34(input, alignedInput, optimizePerformance);
            Log.i(TAG, "APK aligned for targetSdk34: resources.arsc STORED + 4-byte aligned; "
                    + "APK performance mode " + (optimizePerformance ? "ON" : "OFF"));
            ProjectBuildEvents.log("APK 对齐完成：resources.arsc 4 字节对齐；性能优化"
                    + (optimizePerformance ? "已开启" : "未开启"));
            ProjectSigningConfig.Data signing = ProjectSigningConfig.load(projectDir);
            boolean projectJks = signing.isJks();
            // Both signing modes honor the project's selected scheme. The IDE's
            // built-in certificate can sign V1, V2 and V3 just like a project JKS.
            ProjectSigningConfig.Scheme scheme = signing.schemeEnum();
            PrivateKey privateKey;
            List<X509Certificate> certificates;
            if (projectJks) {
                if (projectDir == null) {
                    throw new IOException("项目签名配置需要工程目录");
                }
                ProjectSigningKeyLoader.LoadedKey loaded = ProjectSigningKeyLoader.load(
                        ProjectSigningConfig.readKeystore(projectDir),
                        signing.storePassword, signing.keyAlias, signing.keyPassword);
                privateKey = loaded.privateKey;
                certificates = loaded.certificates;
                Log.i(TAG, "APK signing key: project JKS, alias=" + signing.keyAlias);
                ProjectBuildEvents.log("APK 签名：使用项目专属密钥 " + signing.keyAlias
                        + "（" + signing.schemeEnum().label + "）");
            } else {
                privateKey = loadPrivateKey();
                certificates = new ArrayList<>();
                certificates.add(loadCertificate());
                Log.i(TAG, "APK signing key: IDE default");
                ProjectBuildEvents.log("APK 签名：使用 IDE 默认密钥（"
                        + scheme.label + "）");
            }

            ApkSigner.SignerConfig.Builder signerBuilder =
                    new ApkSigner.SignerConfig.Builder(SIGNER_NAME, privateKey, certificates);
            List<ApkSigner.SignerConfig> signerConfigs = new ArrayList<>();
            signerConfigs.add(signerBuilder.build());

            ApkSigner signer = new ApkSigner.Builder(signerConfigs)
                    .setInputApk(alignedInput)
                    .setOutputApk(output)
                    .setMinSdkVersion(23)
                    .setV1SigningEnabled(scheme.v1)
                    .setV2SigningEnabled(scheme.v2)
                    .setV3SigningEnabled(scheme.v3)
                    .setV4SigningEnabled(false)
                    // Keep ApkAligner's boundaries (resources.arsc 4-byte and, in
                    // performance mode, 4K for media) while the signer adds v1 JAR
                    // entries and the v2 signing block.
                    .setAlignmentPreserved(true)
                    .setCreatedBy("1.0 (Android SignApk)")
                    .build();
            signer.sign();
            Log.i(TAG, "APK signed: " + schemeText(scheme)
                    + (projectJks ? " (project JKS)" : " (IDE default)"));
            ProjectBuildEvents.log("APK 签名完成：" + scheme.label);
        } catch (Throwable error) {
            Log.e(TAG, "APK signing failed", error);
            ProjectBuildEvents.log("APK 签名失败：" + error.getMessage());
            // Do not leave a half-written file where the caller expects the finished APK.
            if (output.exists()) {
                //noinspection ResultOfMethodCallIgnored
                output.delete();
            }
        } finally {
            if (alignedInput.exists()) {
                //noinspection ResultOfMethodCallIgnored
                alignedInput.delete();
            }
        }
    }

    private static String schemeText(ProjectSigningConfig.Scheme scheme) {
        StringBuilder out = new StringBuilder();
        if (scheme.v1) {
            out.append("v1");
        }
        if (scheme.v2) {
            if (out.length() > 0) {
                out.append(" + ");
            }
            out.append("v2");
        }
        if (scheme.v3) {
            if (out.length() > 0) {
                out.append(" + ");
            }
            out.append("v3");
        }
        return out.toString();
    }

    private static PrivateKey loadPrivateKey() throws Exception {
        byte[] encoded = readAll(net.fusionapp.project.i.e.a.a());
        return KeyFactory.getInstance("RSA")
                .generatePrivate(new PKCS8EncodedKeySpec(encoded));
    }

    private static X509Certificate loadCertificate() throws Exception {
        CertificateFactory factory = CertificateFactory.getInstance("X.509");
        return (X509Certificate) factory.generateCertificate(
                net.fusionapp.project.i.e.c.a());
    }

    private static byte[] readAll(InputStream in) throws Exception {
        try (InputStream input = in) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            int read;
            while ((read = input.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            return out.toByteArray();
        }
    }
}
