import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Enumeration;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/**
 * Retargets ProjectBuilder's JAR-only signer call
 * net/fusionapp/project/i/c.i(String,String) to ProjectApkSigner.i(String,String),
 * which uses Android apksig to write both v1 and v2 signatures and preserve UTF-8
 * entry names for files whose paths contain Chinese characters.
 */
public final class PatchApkV2Signing {

    private static final String TARGET = "net/fusionapp/project/c.class";
    private static final String OLD_OWNER = "net/fusionapp/project/i/c";
    private static final String NEW_OWNER = "net/fusionapp/project/ProjectApkSigner";
    private static final String NAME = "i";
    private static final String DESC = "(Ljava/lang/String;Ljava/lang/String;)V";

    public static void main(String[] args) throws Exception {
        if (args.length != 2) {
            System.err.println("usage: PatchApkV2Signing <in.jar> <out.jar>");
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
        boolean found = false;
        for (MethodNode method : node.methods) {
            if (!"h".equals(method.name) || !"()V".equals(method.desc)) {
                continue;
            }
            for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null;
                 insn = insn.getNext()) {
                if (!(insn instanceof MethodInsnNode) || insn.getOpcode() != Opcodes.INVOKESTATIC) {
                    continue;
                }
                MethodInsnNode call = (MethodInsnNode) insn;
                if (!NAME.equals(call.name) || !DESC.equals(call.desc)) {
                    continue;
                }
                if (NEW_OWNER.equals(call.owner)) {
                    found = true;
                } else if (OLD_OWNER.equals(call.owner)) {
                    call.owner = NEW_OWNER;
                    found = true;
                }
            }
            if (!found) {
                throw new IllegalStateException("ProjectBuilder signer call not found");
            }
        }
        if (!found) {
            throw new IllegalStateException("ProjectBuilder.h() not found");
        }
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static byte[] readAll(InputStream in) throws Exception {
        try (InputStream input = in) {
            return input.readAllBytes();
        }
    }
}
