import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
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
import java.util.Enumeration;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/**
 * Ensures every project has a permission.xml:
 * - ProjectInfo(File) creates/migrates the file when a project is loaded.
 * - Creator.c(...) seeds a brand-new project from assets/pm/permission.xml.
 */
public final class PatchProjectPermissionBootstrap {

    private static final String HELPER = "net/fusionapp/permission/PermissionXml";

    public static void main(String[] args) throws Exception {
        if (args.length != 2) {
            System.err.println("usage: PatchProjectPermissionBootstrap <in.jar> <out.jar>");
            System.exit(2);
        }
        int patched = 0;
        try (ZipFile zin = new ZipFile(args[0]);
             ZipOutputStream zout = new ZipOutputStream(Files.newOutputStream(Paths.get(args[1])))) {
            Enumeration<? extends ZipEntry> entries = zin.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                byte[] data;
                if ("net/fusionapp/project/g.class".equals(entry.getName())) {
                    data = patchProjectInfo(zin.getInputStream(entry));
                    patched++;
                } else if ("net/fusionapp/project/b.class".equals(entry.getName())) {
                    data = patchCreator(zin.getInputStream(entry));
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
        if (patched != 2) {
            throw new IllegalStateException("expected 2 patched classes, got " + patched);
        }
        System.out.println("patched classes: " + patched);
    }

    private static byte[] patchProjectInfo(InputStream in) throws Exception {
        ClassNode node = new ClassNode();
        new ClassReader(in).accept(node, 0);
        boolean patched = false;
        for (MethodNode method : node.methods) {
            if (!"<init>".equals(method.name) || !"(Ljava/io/File;)V".equals(method.desc)) {
                continue;
            }
            AbstractInsnNode superCall = null;
            for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null;
                 insn = insn.getNext()) {
                if (insn instanceof MethodInsnNode) {
                    MethodInsnNode call = (MethodInsnNode) insn;
                    if (call.getOpcode() == Opcodes.INVOKESPECIAL
                            && "java/lang/Object".equals(call.owner)
                            && "<init>".equals(call.name)
                            && "()V".equals(call.desc)) {
                        superCall = insn;
                        break;
                    }
                }
            }
            if (superCall == null) {
                continue;
            }
            InsnList code = new InsnList();
            code.add(new VarInsnNode(Opcodes.ALOAD, 1));
            code.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER, "ensure",
                    "(Ljava/io/File;)V", false));
            method.instructions.insert(superCall, code);
            patched = true;
        }
        if (!patched) {
            throw new IllegalStateException("ProjectInfo constructor not found");
        }
        return write(node);
    }

    private static byte[] patchCreator(InputStream in) throws Exception {
        ClassNode node = new ClassNode();
        new ClassReader(in).accept(node, 0);
        boolean patched = false;
        for (MethodNode method : node.methods) {
            if (!"c".equals(method.name)
                    || !"(Landroid/content/Context;Ljava/lang/String;Ljava/lang/String;Ljava/io/File;)Z"
                    .equals(method.desc)) {
                continue;
            }
            AbstractInsnNode lastReturn = null;
            for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null;
                 insn = insn.getNext()) {
                if (insn.getOpcode() == Opcodes.IRETURN) {
                    lastReturn = insn;
                }
            }
            if (lastReturn == null) {
                continue;
            }
            AbstractInsnNode insertBefore = lastReturn;
            AbstractInsnNode previous = lastReturn.getPrevious();
            while (previous != null && previous.getOpcode() < 0) {
                previous = previous.getPrevious();
            }
            if (previous != null && previous.getOpcode() == Opcodes.ICONST_1) {
                insertBefore = previous;
            }
            InsnList code = new InsnList();
            code.add(new VarInsnNode(Opcodes.ALOAD, 0));
            code.add(new FieldInsnNode(Opcodes.GETFIELD, "net/fusionapp/project/b", "a",
                    "Ljava/io/File;"));
            code.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER, "ensureDefault",
                    "(Ljava/io/File;)V", false));
            method.instructions.insertBefore(insertBefore, code);
            patched = true;
        }
        if (!patched) {
            throw new IllegalStateException("Creator.c(...) not found");
        }
        return write(node);
    }

    private static byte[] write(ClassNode node) {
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
