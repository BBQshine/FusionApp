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
 * Adds the per-project signing-key feature to compiled classes:
 * - default-package class d (the project 清单 fragment): in onViewCreated bind the new
 *   signing_key_entry row from fragment_app_config_editor.xml to SigningKeyActivity.
 * - net.fusionapp.project.c.h(): after copying the source project into build_temp/assets,
 *   remove assets/.signing so neither JKS nor signing.json enters the generated APK.
 */
public final class PatchProjectSigningFeature {

    private static final String PROJECT_BUILDER = "net/fusionapp/project/c.class";
    private static final String FRAGMENT = "d.class";
    private static final String BINDER = "net/fusionapp/project/SigningKeyEntryBinder";
    private static final String CONFIG = "net/fusionapp/project/ProjectSigningConfig";
    private static final String BIND_DESC =
            "(Landroidx/fragment/app/Fragment;Landroid/view/View;Lnet/fusionapp/project/g;)V";
    private static final String REMOVE_DESC = "(Ljava/io/File;)V";

    public static void main(String[] args) throws Exception {
        if (args.length != 2) {
            System.err.println("usage: PatchProjectSigningFeature <in.jar> <out.jar>");
            System.exit(2);
        }
        boolean patchedFragment = false;
        boolean patchedBuilder = false;
        try (ZipFile zin = new ZipFile(args[0]);
             ZipOutputStream zout = new ZipOutputStream(Files.newOutputStream(Paths.get(args[1])))) {
            Enumeration<? extends ZipEntry> entries = zin.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                byte[] data;
                if (FRAGMENT.equals(entry.getName())) {
                    data = patchFragment(zin.getInputStream(entry));
                    patchedFragment = true;
                } else if (PROJECT_BUILDER.equals(entry.getName())) {
                    byte[] original = readAll(zin.getInputStream(entry));
                    data = patchBuilder(original);
                    patchedBuilder = true;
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
        if (!patchedFragment || !patchedBuilder) {
            throw new IllegalStateException("signing feature patch points not found: d="
                    + patchedFragment + ", c=" + patchedBuilder);
        }
        System.out.println("patched project signing entry + asset exclusion");
    }

    private static byte[] patchFragment(InputStream in) throws Exception {
        ClassNode node = new ClassNode();
        new ClassReader(in).accept(node, 0);
        boolean patched = false;
        for (MethodNode method : node.methods) {
            if (!"onViewCreated".equals(method.name)
                    || !"(Landroid/view/View;Landroid/os/Bundle;)V".equals(method.desc)) {
                continue;
            }
            if (containsCall(method, BINDER, "bind")) {
                patched = true;
                continue;
            }
            InsnList code = new InsnList();
            code.add(new VarInsnNode(Opcodes.ALOAD, 0));
            code.add(new VarInsnNode(Opcodes.ALOAD, 1));
            code.add(new VarInsnNode(Opcodes.ALOAD, 0));
            code.add(new FieldInsnNode(Opcodes.GETFIELD, "d", "d",
                    "Lnet/fusionapp/project/g;"));
            code.add(new MethodInsnNode(Opcodes.INVOKESTATIC, BINDER, "bind",
                    BIND_DESC, false));
            method.instructions.insert(code);
            patched = true;
        }
        if (!patched) {
            throw new IllegalStateException("d.onViewCreated not found");
        }
        return write(node);
    }

    private static byte[] patchBuilder(byte[] original) throws Exception {
        ClassNode node = new ClassNode();
        new ClassReader(original).accept(node, 0);
        boolean patched = false;
        for (MethodNode method : node.methods) {
            if (!"h".equals(method.name) || !"()V".equals(method.desc)) {
                continue;
            }
            if (containsCall(method, CONFIG, "removeFromPackagedAssets")) {
                patched = true;
                continue;
            }
            MethodInsnNode projectCopy = null;
            for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null;
                 insn = insn.getNext()) {
                if (insn instanceof MethodInsnNode) {
                    MethodInsnNode call = (MethodInsnNode) insn;
                    if ("org/apache/commons/io/b".equals(call.owner)
                            && "c".equals(call.name)
                            && "(Ljava/io/File;Ljava/io/File;)V".equals(call.desc)) {
                        projectCopy = call;
                        break;
                    }
                }
            }
            if (projectCopy == null) {
                throw new IllegalStateException("project assets copy call not found");
            }
            InsnList code = new InsnList();
            code.add(new VarInsnNode(Opcodes.ALOAD, 5));
            code.add(new MethodInsnNode(Opcodes.INVOKESTATIC, CONFIG,
                    "removeFromPackagedAssets", REMOVE_DESC, false));
            method.instructions.insert(projectCopy, code);
            patched = true;
        }
        if (!patched) {
            throw new IllegalStateException("ProjectBuilder.h not found");
        }
        return write(node);
    }

    private static boolean containsCall(MethodNode method, String owner, String name) {
        for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null;
             insn = insn.getNext()) {
            if (insn instanceof MethodInsnNode) {
                MethodInsnNode call = (MethodInsnNode) insn;
                if (owner.equals(call.owner) && name.equals(call.name)) {
                    return true;
                }
            }
        }
        return false;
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
