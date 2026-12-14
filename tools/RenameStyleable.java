import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.Remapper;
import org.objectweb.asm.commons.SimpleRemapper;

import java.io.FileOutputStream;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/**
 * Rewrites every reference to net/fusionapp/R$styleable to net/fusionapp/RStyleable.
 *
 * Reason: AGP generates an app-side net.fusionapp.R$styleable that contains only
 * styleables declared by the app + merged libraries (currently sora's CodeEditor).
 * That class shadows the full R$styleable carried by the decompiled jar, so custom
 * views such as AlertMessageView blow up with
 *   NoSuchFieldError: No static field AlertMessageView of type [I in Lnet/fusionapp/R$styleable
 * Renaming the jar copy to a private class name avoids the collision.
 */
public final class RenameStyleable {
    private static final String OLD = "net/fusionapp/R$styleable";
    private static final String NEW = "net/fusionapp/RStyleable";

    public static void main(String[] args) throws Exception {
        String in = args[0];
        String out = args[1];
        Map<String, String> map = new HashMap<>();
        map.put(OLD, NEW);
        Remapper remapper = new SimpleRemapper(map);
        int renamed = 0;
        try (ZipFile zf = new ZipFile(in);
             ZipOutputStream zo = new ZipOutputStream(new FileOutputStream(out))) {
            Enumeration<? extends ZipEntry> en = zf.entries();
            while (en.hasMoreElements()) {
                ZipEntry e = en.nextElement();
                String name = e.getName();
                byte[] data = zf.getInputStream(e).readAllBytes();
                if (name.endsWith(".class")) {
                    ClassReader cr = new ClassReader(data);
                    ClassWriter cw = new ClassWriter(0);
                    cr.accept(new ClassRemapper(cw, remapper), 0);
                    data = cw.toByteArray();
                    if (name.startsWith(OLD)) {
                        name = NEW + name.substring(OLD.length());
                        renamed++;
                    }
                }
                zo.putNextEntry(new ZipEntry(name));
                zo.write(data);
                zo.closeEntry();
            }
        }
        System.out.println("renamed " + OLD + " -> " + NEW + " (" + renamed + " entries)");
    }
}
