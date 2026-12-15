import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Enumeration;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/**
 * Hooks the DEX migration into the IDE packager.
 *
 * <p>Target: net/fusionapp/project/c#h()V, right after the project directory has been copied
 * into the extracted APK's assets ({@code org.apache.commons.io.b#c(File,File)}). The inserted
 * call passes the packager's Context and the assets directory to
 * {@code net.fusionapp.project.DexMigration#migrate(Context,File)}; the helper itself checks the
 * "dex_migration" preference and does nothing when the setting is off.</p>
 */
public final class PatchDexMigration {

    private static final String TARGET = "net/fusionapp/project/c.class";
    private static final String OWNER = "net/fusionapp/project/c";
    private static final String HELPER = "net/fusionapp/project/DexMigration";

    public static void main(String[] args) throws Exception {
        if (args.length != 2) {
            System.err.println("usage: PatchDexMigration <in.jar> <out.jar>");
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
        boolean done = false;
        for (MethodNode method : node.methods) {
            if (!"h".equals(method.name) || !"()V".equals(method.desc)) {
                continue;
            }
            MethodInsnNode projectCopy = null;
            for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null;
                 insn = insn.getNext()) {
                if (!(insn instanceof MethodInsnNode)) {
                    continue;
                }
                MethodInsnNode call = (MethodInsnNode) insn;
                if ("org/apache/commons/io/b".equals(call.owner)
                        && "c".equals(call.name)
                        && "(Ljava/io/File;Ljava/io/File;)V".equals(call.desc)
                        && isProjectCopy(call)) {
                    projectCopy = call;
                    break;
                }
            }
            if (projectCopy == null) {
                throw new IllegalStateException("project assets copy call not found");
            }
            // ...g.j() (the project directory) then ALOAD 5 (the APK assets directory);
            // the packager's Context field is "e".
            InsnList code = new InsnList();
            code.add(new VarInsnNode(Opcodes.ALOAD, 0));
            code.add(new FieldInsnNode(Opcodes.GETFIELD, OWNER, "e",
                    "Landroid/content/Context;"));
            code.add(new VarInsnNode(Opcodes.ALOAD, 5));
            code.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER, "migrate",
                    "(Landroid/content/Context;Ljava/io/File;)V", false));
            method.instructions.insert(projectCopy, code);
            method.maxStack = Math.max(method.maxStack, 4);
            done = true;
            break;
        }
        if (!done) {
            throw new IllegalStateException("packaging method h()V not found");
        }
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }

    /**
     * Checks that {@code call} is the project-directory copy:
     * {@code aload_0; getfield c.f (g); invokevirtual g.j(); aload 5; invokestatic b.c}.
     */
    private static boolean isProjectCopy(MethodInsnNode call) {
        AbstractInsnNode p1 = call.getPrevious();
        AbstractInsnNode p2 = p1 == null ? null : p1.getPrevious();
        AbstractInsnNode p3 = p2 == null ? null : p2.getPrevious();
        AbstractInsnNode p4 = p3 == null ? null : p3.getPrevious();
        if (!(p1 instanceof VarInsnNode) || p1.getOpcode() != Opcodes.ALOAD
                || ((VarInsnNode) p1).var != 5) {
            return false;
        }
        if (!(p2 instanceof MethodInsnNode)) {
            return false;
        }
        MethodInsnNode getProjectDir = (MethodInsnNode) p2;
        if (!"net/fusionapp/project/g".equals(getProjectDir.owner)
                || !"j".equals(getProjectDir.name)
                || !"()Ljava/io/File;".equals(getProjectDir.desc)) {
            return false;
        }
        if (!(p3 instanceof FieldInsnNode)) {
            return false;
        }
        FieldInsnNode infoField = (FieldInsnNode) p3;
        if (!"net/fusionapp/project/c".equals(infoField.owner)
                || !"f".equals(infoField.name)
                || !"Lnet/fusionapp/project/g;".equals(infoField.desc)) {
            return false;
        }
        return p4 instanceof VarInsnNode && p4.getOpcode() == Opcodes.ALOAD
                && ((VarInsnNode) p4).var == 0;
    }

    private static byte[] readAll(InputStream in) throws Exception {
        try (InputStream input = in) {
            return input.readAllBytes();
        }
    }
}
