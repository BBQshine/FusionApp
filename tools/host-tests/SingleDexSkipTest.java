import net.fusionapp.project.DexRepartitioner;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.security.MessageDigest;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** Single classes.dex in the project must not be rewritten by DEX repartition. */
public final class SingleDexSkipTest {

    public static void main(String[] args) throws Exception {
        String apk = args[0];
        File work = new File(args[1]);
        deleteTree(work);
        if (!work.mkdirs()) {
            throw new RuntimeException("cannot create " + work);
        }
        File dex = new File(work, "classes.dex");
        ZipFile zip = new ZipFile(apk);
        try {
            ZipEntry entry = zip.getEntry("classes.dex");
            InputStream in = zip.getInputStream(entry);
            OutputStream out = new FileOutputStream(dex);
            byte[] buf = new byte[8192];
            int r;
            while ((r = in.read(buf)) > 0) {
                out.write(buf, 0, r);
            }
            in.close();
            out.close();
        } finally {
            zip.close();
        }
        String before = hash(dex);
        final StringBuilder logs = new StringBuilder();
        DexRepartitioner.Result result = DexRepartitioner.run(work, 65536,
                new DexRepartitioner.Listener() {
                    @Override
                    public void log(String message) {
                        logs.append(message).append('\n');
                        System.out.println(message);
                    }
                });
        String after = hash(dex);
        boolean ok = before.equals(after)
                && logs.toString().contains("只有 1 个 DEX")
                && !new File(work, ".dex_repartition_tmp").exists()
                && result.inputDexCount == 1
                && result.outputDexCount == 0;
        System.out.println("inputDex=" + result.inputDexCount + " outputDex=" + result.outputDexCount
                + " hashUnchanged=" + before.equals(after));
        System.out.println(ok ? "RESULT: PASS" : "RESULT: FAIL");
        if (!ok) {
            System.exit(1);
        }
    }

    private static String hash(File f) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        FileInputStream in = new FileInputStream(f);
        byte[] buf = new byte[8192];
        int r;
        while ((r = in.read(buf)) > 0) {
            md.update(buf, 0, r);
        }
        in.close();
        StringBuilder sb = new StringBuilder();
        for (byte b : md.digest()) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }

    private static void deleteTree(File f) {
        if (!f.exists()) {
            return;
        }
        if (f.isDirectory()) {
            File[] children = f.listFiles();
            if (children != null) {
                for (File c : children) {
                    deleteTree(c);
                }
            }
        }
        f.delete();
    }
}
