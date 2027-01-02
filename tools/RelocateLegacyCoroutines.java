import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.Remapper;

import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Enumeration;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/**
 * Relocate the legacy (R8-obfuscated, kotlin 1.3 era) kotlinx.coroutines package
 * shipped inside fusionapp-libs-full.jar into a private namespace so it can
 * coexist with the modern kotlinx-coroutines 1.6.4 resolved by Gradle for
 * Material 1.13.
 *
 * <p>Legacy jar classes compiled against the old obfuscated coroutines names
 * (kotlinx/coroutines/a0, c, d0, z0, ...) are rewritten to the relocated
 * package as well. Without this, MD3 stripping the old package makes those
 * classes fail at runtime with NoClassDefFoundError (icon warehouse, API
 * reader, import activity, editor fragments...).</p>
 *
 * <p>Usage: RelocateLegacyCoroutines &lt;in.jar&gt; &lt;out.jar&gt;</p>
 */
public final class RelocateLegacyCoroutines {

    private static final String OLD_PREFIX = "kotlinx/coroutines/";
    private static final String NEW_PREFIX = "legacy/kotlinx/coroutines/";
    private static final byte[] OLD_BYTES = OLD_PREFIX.getBytes(StandardCharsets.US_ASCII);

    private RelocateLegacyCoroutines() {
    }

    public static void main(String[] args) throws Exception {
        if (args.length != 2) {
            throw new IllegalArgumentException("usage: RelocateLegacyCoroutines <in.jar> <out.jar>");
        }
        File in = new File(args[0]);
        File out = new File(args[1]);
        int remappedClasses = 0;
        int copied = 0;
        try (ZipFile zf = new ZipFile(in);
             ZipOutputStream zos = new ZipOutputStream(
                     new BufferedOutputStream(new FileOutputStream(out)))) {
            Enumeration<? extends ZipEntry> entries = zf.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                if (entry.isDirectory()) {
                    continue;
                }
                byte[] data = readAll(zf.getInputStream(entry));
                String name = entry.getName();
                boolean relocate = name.endsWith(".class")
                        && (name.startsWith(OLD_PREFIX) || contains(data, OLD_BYTES));
                if (relocate) {
                    data = remap(data);
                    if (name.startsWith(OLD_PREFIX)) {
                        name = NEW_PREFIX + name.substring(OLD_PREFIX.length());
                    }
                    remappedClasses++;
                } else {
                    copied++;
                }
                ZipEntry target = new ZipEntry(name);
                target.setTime(entry.getTime());
                zos.putNextEntry(target);
                zos.write(data);
                zos.closeEntry();
            }
        }
        System.out.println("relocated legacy coroutines: remapped=" + remappedClasses
                + ", copied=" + copied);
    }

    private static byte[] remap(byte[] classBytes) {
        ClassReader reader = new ClassReader(classBytes);
        ClassWriter writer = new ClassWriter(0);
        reader.accept(new ClassRemapper(writer, new Remapper() {
            @Override
            public String map(String internalName) {
                if (internalName.startsWith(OLD_PREFIX)) {
                    return NEW_PREFIX + internalName.substring(OLD_PREFIX.length());
                }
                if (internalName.equals("kotlinx/coroutines")) {
                    return "legacy/kotlinx/coroutines";
                }
                return internalName;
            }
        }), 0);
        return writer.toByteArray();
    }

    private static boolean contains(byte[] data, byte[] needle) {
        outer:
        for (int i = 0; i <= data.length - needle.length; i++) {
            for (int j = 0; j < needle.length; j++) {
                if (data[i + j] != needle[j]) {
                    continue outer;
                }
            }
            return true;
        }
        return false;
    }

    private static byte[] readAll(InputStream in) throws Exception {
        try (InputStream stream = in; ByteArrayOutputStream buffer = new ByteArrayOutputStream()) {
            byte[] chunk = new byte[8192];
            int read;
            while ((read = stream.read(chunk)) != -1) {
                buffer.write(chunk, 0, read);
            }
            return buffer.toByteArray();
        }
    }
}
