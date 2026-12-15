import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/**
 * Replace ProjectFragment.B(File)'s "append to the existing LiveData list" body with a call to
 * ProjectListRefresh.refresh(model), which reloads the project list from disk and keeps the
 * adapter's list object identity.
 */
public final class PatchProjectListRefresh {

    private static final String TARGET = "net/fusionapp/ui/f/e/b.class";
    private static final String OWNER = "net/fusionapp/ui/f/e/b";
    private static final String HELPER = "net/fusionapp/ui/f/e/ProjectListRefresh";

    public static void main(String[] args) throws Exception {
        if (args.length != 2) {
            System.err.println("usage: PatchProjectListRefresh <in.jar> <out.jar>");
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
        boolean patched = false;
        for (MethodNode method : node.methods) {
            if (!"B".equals(method.name) || !"(Ljava/io/File;)V".equals(method.desc)) {
                continue;
            }
            InsnList code = new InsnList();
            code.add(new VarInsnNode(Opcodes.ALOAD, 0));
            code.add(new FieldInsnNode(Opcodes.GETFIELD, OWNER,
                    "d", "Lnet/fusionapp/ui/f/e/c;"));
            code.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER, "refresh",
                    "(Lnet/fusionapp/ui/f/e/c;)V", false));
            code.add(new InsnNode(Opcodes.RETURN));
            method.instructions.clear();
            method.tryCatchBlocks = new ArrayList<>();
            method.localVariables = null;
            method.instructions.add(code);
            patched = true;
        }
        if (!patched) {
            throw new IllegalStateException("ProjectFragment.B patch point not found");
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
