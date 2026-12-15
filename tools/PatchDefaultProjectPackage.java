import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.LdcInsnNode;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Enumeration;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/**
 * Changes the new-project dialog's default package prefix from myapp to com.example.
 * The value is a string field initialized in the constructor of ProjectFragment's
 * new-project bottom sheet (net.fusionapp.ui.f.e.a).
 */
public final class PatchDefaultProjectPackage {

    private static final String TARGET = "net/fusionapp/ui/f/e/a.class";
    private static final String OLD = "myapp.%s";
    private static final String NEW = "com.example.%s";

    public static void main(String[] args) throws Exception {
        if (args.length != 2) {
            System.err.println("usage: PatchDefaultProjectPackage <in.jar> <out.jar>");
            System.exit(2);
        }
        int patched = 0;
        try (ZipFile zin = new ZipFile(args[0]);
             ZipOutputStream zout = new ZipOutputStream(Files.newOutputStream(Paths.get(args[1])))) {
            Enumeration<? extends ZipEntry> entries = zin.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                byte[] data;
                if (TARGET.equals(entry.getName())) {
                    data = patch(zin.getInputStream(entry));
                    patched++;
                } else {
                    data = readAll(zin.getInputStream(entry));
                }
                ZipEntry out = new ZipEntry(entry.getName());
                out.setTime(entry.getTime());
                zout.putNextEntry(out);
                zout.write(data);
                zout.closeEntry();
            }
        }
        if (patched == 0) {
            throw new IllegalStateException("target class not found: " + TARGET);
        }
        System.out.println("patched classes: " + patched);
    }

    private static byte[] patch(InputStream in) throws Exception {
        ClassNode node = new ClassNode();
        new ClassReader(in).accept(node, 0);
        int changed = 0;
        for (org.objectweb.asm.tree.MethodNode method : node.methods) {
            for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null;
                 insn = insn.getNext()) {
                if (insn instanceof LdcInsnNode) {
                    LdcInsnNode ldc = (LdcInsnNode) insn;
                    if (OLD.equals(ldc.cst)) {
                        ldc.cst = NEW;
                        changed++;
                    }
                }
            }
        }
        if (changed == 0) {
            throw new IllegalStateException("default package string not found: " + OLD);
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static byte[] readAll(InputStream in) throws Exception {
        try (InputStream input = in) {
            return input.readAllBytes();
        }
    }
}
