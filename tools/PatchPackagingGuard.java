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
 * Inject the package-name guard into the project pages after ProjectBuilder has copied the
 * project into build_temp/assets, but before Lua encryption/compilation. Source project files
 * are never touched.
 */
public final class PatchPackagingGuard {

    private static final String TARGET = "net/fusionapp/project/c.class";
    private static final String OWNER = "net/fusionapp/project/c";
    private static final String HELPER = "net/fusionapp/project/ProjectPageGuard";

    public static void main(String[] args) throws Exception {
        if (args.length != 2) {
            System.err.println("usage: PatchPackagingGuard <in.jar> <out.jar>");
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
            if (!"h".equals(method.name) || !"()V".equals(method.desc)) {
                continue;
            }
            if (hasGuardCall(method)) {
                patched = true;
                continue;
            }
            MethodInsnNode projectCopy = findProjectCopy(method);
            if (projectCopy == null) {
                throw new IllegalStateException("project assets copy call not found in c.h()");
            }
            InsnList code = new InsnList();
            code.add(new VarInsnNode(Opcodes.ALOAD, 0));
            code.add(new FieldInsnNode(Opcodes.GETFIELD, OWNER, "e",
                    "Landroid/content/Context;"));
            code.add(new VarInsnNode(Opcodes.ALOAD, 5));
            code.add(new VarInsnNode(Opcodes.ALOAD, 0));
            code.add(new FieldInsnNode(Opcodes.GETFIELD, OWNER, "f",
                    "Lnet/fusionapp/project/g;"));
            code.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, "net/fusionapp/project/g", "b",
                    "()Lnet/fusionapp/core/config/AppConfig;", false));
            code.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER, "injectPages",
                    "(Landroid/content/Context;Ljava/io/File;"
                            + "Lnet/fusionapp/core/config/AppConfig;)V", false));
            method.instructions.insert(projectCopy, code);
            patched = true;
        }
        if (!patched) {
            throw new IllegalStateException("ProjectBuilder h() patch point not found");
        }
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static boolean hasGuardCall(MethodNode method) {
        for (AbstractInsnNode insn : method.instructions) {
            if (insn instanceof MethodInsnNode) {
                MethodInsnNode call = (MethodInsnNode) insn;
                if (HELPER.equals(call.owner) && "injectPages".equals(call.name)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static MethodInsnNode findProjectCopy(MethodNode method) {
        for (AbstractInsnNode insn : method.instructions) {
            if (insn instanceof MethodInsnNode) {
                MethodInsnNode call = (MethodInsnNode) insn;
                if ("org/apache/commons/io/b".equals(call.owner)
                        && "c".equals(call.name)
                        && "(Ljava/io/File;Ljava/io/File;)V".equals(call.desc)) {
                    return call;
                }
            }
        }
        return null;
    }

    private static byte[] readAll(InputStream in) throws Exception {
        try (InputStream input = in) {
            return input.readAllBytes();
        }
    }
}
