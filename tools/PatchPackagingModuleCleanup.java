import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.LdcInsnNode;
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
 * Packaging cleanup patch for the compiled ProjectBuilder (net.fusionapp.project.c):
 *
 * 1. The old "优化打包" (optimize_apk) switch is removed from the UI. Force its
 *    cached builder field d to false after the constructor's old pref read, so
 *    a previously-saved optimize_apk=true can never activate the old branch.
 * 2. Always remove config.json and README.md from every copied module directory
 *    in build_temp/lua/<module>, regardless of the removed optimize flag.
 */
public final class PatchPackagingModuleCleanup {

    private static final String OWNER = "net/fusionapp/project/c";
    private static final String HELPER = "net/fusionapp/project/ProjectModuleMetadata";
    private static final String HELPER_NAME = "removePackagingFiles";
    private static final String HELPER_DESC = "(Ljava/io/File;)V";

    public static void main(String[] args) throws Exception {
        if (args.length != 2) {
            System.err.println("usage: PatchPackagingModuleCleanup <in.jar> <out.jar>");
            System.exit(2);
        }
        boolean patched = false;
        try (ZipFile zin = new ZipFile(args[0]);
             ZipOutputStream zout = new ZipOutputStream(Files.newOutputStream(Paths.get(args[1])))) {
            Enumeration<? extends ZipEntry> entries = zin.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                byte[] data;
                if ((OWNER + ".class").equals(entry.getName())) {
                    data = patchBuilder(readAll(zin.getInputStream(entry)));
                    patched = true;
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
        if (!patched) {
            throw new IllegalStateException("net.fusionapp.project.c not found in jar");
        }
        System.out.println("patched packaging: optimize_apk disabled + module metadata always removed");
    }

    private static byte[] patchBuilder(byte[] original) throws Exception {
        ClassNode node = new ClassNode();
        new ClassReader(original).accept(node, 0);
        boolean constructorPatched = false;
        boolean cleanupPatched = false;
        for (MethodNode method : node.methods) {
            if ("<init>".equals(method.name)
                    && "(Landroid/content/Context;Lnet/fusionapp/project/g;Ljava/io/File;Ljava/io/File;Lnet/fusionapp/core/h;)V"
                    .equals(method.desc)) {
                FieldInsnNode lastD = null;
                int putCount = 0;
                for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null;
                     insn = insn.getNext()) {
                    if (insn instanceof FieldInsnNode) {
                        FieldInsnNode field = (FieldInsnNode) insn;
                        if (field.getOpcode() == Opcodes.PUTFIELD && OWNER.equals(field.owner)
                                && "d".equals(field.name) && "Z".equals(field.desc)) {
                            lastD = field;
                            putCount++;
                        }
                    }
                }
                if (lastD == null) {
                    throw new IllegalStateException("ProjectBuilder.d putfield not found");
                }
                if (putCount == 1) {
                    InsnList forceFalse = new InsnList();
                    forceFalse.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    forceFalse.add(new InsnNode(Opcodes.ICONST_0));
                    forceFalse.add(new FieldInsnNode(Opcodes.PUTFIELD, OWNER, "d", "Z"));
                    method.instructions.insert(lastD, forceFalse);
                }
                constructorPatched = true;
                continue;
            }
            if ("h".equals(method.name) && "()V".equals(method.desc)) {
                if (containsHelperCall(method)) {
                    cleanupPatched = true;
                    continue;
                }
                MethodInsnNode moduleCopy = findModuleCopyCall(method);
                if (moduleCopy == null) {
                    throw new IllegalStateException("module copy call (org.apache.commons.io.b.c) not found in h()");
                }
                InsnList remove = new InsnList();
                remove.add(new VarInsnNode(Opcodes.ALOAD, 7)); // dest module dir, set just before copy
                remove.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER, HELPER_NAME,
                        HELPER_DESC, false));
                method.instructions.insert(moduleCopy, remove);
                cleanupPatched = true;
            }
        }
        if (!constructorPatched || !cleanupPatched) {
            throw new IllegalStateException("packaging patch point missing: constructor="
                    + constructorPatched + ", h cleanup=" + cleanupPatched);
        }
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static boolean containsHelperCall(MethodNode method) {
        for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null;
             insn = insn.getNext()) {
            if (insn instanceof MethodInsnNode) {
                MethodInsnNode call = (MethodInsnNode) insn;
                if (HELPER.equals(call.owner) && HELPER_NAME.equals(call.name)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static MethodInsnNode findModuleCopyCall(MethodNode method) {
        for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null;
             insn = insn.getNext()) {
            if (!(insn instanceof MethodInsnNode)) {
                continue;
            }
            MethodInsnNode call = (MethodInsnNode) insn;
            if (!"org/apache/commons/io/b".equals(call.owner) || !"c".equals(call.name)
                    || !"(Ljava/io/File;Ljava/io/File;)V".equals(call.desc)) {
                continue;
            }
            // The module copy is immediately followed by the old if (this.d) block
            // that deletes config.json and README.md. Locate it by that nearby LDC.
            int inspected = 0;
            for (AbstractInsnNode next = call.getNext(); next != null && inspected < 18;
                 next = next.getNext()) {
                if (next.getOpcode() >= 0) {
                    inspected++;
                }
                if (next instanceof LdcInsnNode
                        && "config.json".equals(((LdcInsnNode) next).cst)) {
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
