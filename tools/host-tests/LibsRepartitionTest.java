import net.fusionapp.project.DexRepartitioner;

import com.android.tools.smali.dexlib2.DexFileFactory;
import com.android.tools.smali.dexlib2.dexbacked.DexBackedDexFile;
import com.android.tools.smali.dexlib2.iface.ClassDef;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Simulates: root classes*.dex (including template classes.dex) + assets/libs/*.dex,
 * runs the repartition (which supersedes the old DEX migration), and checks that every
 * class survives, libs dex files are absorbed+removed and progress lines are emitted.
 */
public final class LibsRepartitionTest {

    public static void main(String[] args) throws Exception {
        String apk = args[0];
        int limit = Integer.parseInt(args[1]);
        int libsCount = Integer.parseInt(args[2]);
        File work = new File(args[3]);
        deleteTree(work);
        if (!work.mkdirs()) {
            throw new IOException("cannot create " + work);
        }
        List<File> extracted = new ArrayList<>();
        ZipFile zip = new ZipFile(apk);
        try {
            java.util.Enumeration<? extends ZipEntry> entries = zip.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                if (entry.getName().matches("^classes\\d*\\.dex$")) {
                    File out = new File(work, entry.getName());
                    copy(zip.getInputStream(entry), out);
                    extracted.add(out);
                }
            }
        } finally {
            zip.close();
        }
        // Move the highest-numbered dex files into assets/libs to simulate project libs.
        List<File> libsFiles = new ArrayList<>();
        File libsDir = new File(new File(work, "assets"), "libs");
        if (libsCount > 0 && libsDir.mkdirs()) {
            List<File> sorted = new ArrayList<>(extracted);
            sorted.sort((a, b) -> index(b) - index(a));
            for (int i = 0; i < libsCount && i < sorted.size(); i++) {
                File src = sorted.get(i);
                File dst = new File(libsDir, src.getName());
                if (!src.renameTo(dst)) {
                    throw new IOException("cannot move " + src + " to " + dst);
                }
                libsFiles.add(dst);
            }
        }
        Set<String> before = new TreeSet<>();
        for (File f : extracted) {
            if (!f.exists()) {
                continue;
            }
            DexBackedDexFile dex = DexFileFactory.loadDexFile(f, null);
            for (ClassDef c : dex.getClasses()) {
                before.add(c.getType());
            }
        }
        for (File f : libsFiles) {
            DexBackedDexFile dex = DexFileFactory.loadDexFile(f, null);
            for (ClassDef c : dex.getClasses()) {
                before.add(c.getType());
            }
        }
        System.out.println("root=" + (extracted.size() - libsFiles.size()) + " libs="
                + libsFiles.size() + " uniqueClasses=" + before.size());

        long start = System.currentTimeMillis();
        DexRepartitioner.Result result = DexRepartitioner.run(work, limit,
                new DexRepartitioner.Listener() {
                    @Override
                    public void log(String message) {
                        System.out.println(message);
                    }
                });
        System.out.println("elapsed=" + (System.currentTimeMillis() - start) + "ms");
        System.out.println("result: inputDex=" + result.inputDexCount + " outputDex="
                + result.outputDexCount + " classes=" + result.classCount + " duplicates="
                + result.duplicateClassCount);

        boolean ok = true;
        Set<String> after = new TreeSet<>();
        List<File> outputs = new ArrayList<>();
        File[] rootFiles = work.listFiles();
        if (rootFiles != null) {
            for (File f : rootFiles) {
                if (f.isFile() && f.getName().matches("^classes\\d*\\.dex$")) {
                    outputs.add(f);
                }
            }
        }
        for (File f : outputs) {
            DexBackedDexFile dex = DexFileFactory.loadDexFile(f, null);
            int classes = 0;
            for (ClassDef c : dex.getClasses()) {
                if (!after.add(c.getType())) {
                    System.out.println("DUPLICATE in output: " + c.getType());
                    ok = false;
                }
                classes++;
            }
            int methods = methods(f);
            System.out.println(f.getName() + ": classes=" + classes + " methodIds=" + methods);
            if (methods > limit) {
                System.out.println("OVER LIMIT: " + f.getName());
                ok = false;
            }
        }
        if (!before.equals(after)) {
            Set<String> missing = new TreeSet<>(before);
            missing.removeAll(after);
            System.out.println("MISSING CLASSES: " + missing.size()
                    + (missing.isEmpty() ? "" : " " + missing.iterator().next()));
            ok = false;
        }
        for (File f : libsFiles) {
            if (f.exists()) {
                System.out.println("LIBS DEX NOT REMOVED: " + f);
                ok = false;
            }
        }
        if (libsDir.exists() && libsDir.listFiles() != null && libsDir.listFiles().length == 0) {
            System.out.println("EMPTY LIBS DIR NOT REMOVED");
            ok = false;
        }
        if (new File(work, ".dex_repartition_tmp").exists()) {
            System.out.println("TEMP DIR LEFT BEHIND");
            ok = false;
        }
        System.out.println(ok ? "RESULT: PASS" : "RESULT: FAIL");
        if (!ok) {
            System.exit(1);
        }
    }

    private static int index(File f) {
        String name = f.getName();
        if (name.equals("classes.dex")) {
            return 1;
        }
        try {
            return Integer.parseInt(name.substring("classes".length(),
                    name.length() - ".dex".length()));
        } catch (RuntimeException e) {
            return Integer.MAX_VALUE;
        }
    }

    private static int methods(File f) throws IOException {
        byte[] h = new byte[0x64];
        FileInputStream in = new FileInputStream(f);
        try {
            int off = 0;
            int r;
            while (off < h.length && (r = in.read(h, off, h.length - off)) > 0) {
                off += r;
            }
        } finally {
            in.close();
        }
        return (h[0x58] & 0xff) | ((h[0x59] & 0xff) << 8)
                | ((h[0x5a] & 0xff) << 16) | ((h[0x5b] & 0xff) << 24);
    }

    private static void copy(InputStream in, File dst) throws IOException {
        OutputStream out = new FileOutputStream(dst);
        try {
            byte[] buf = new byte[8192];
            int r;
            while ((r = in.read(buf)) > 0) {
                out.write(buf, 0, r);
            }
        } finally {
            in.close();
            out.close();
        }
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
