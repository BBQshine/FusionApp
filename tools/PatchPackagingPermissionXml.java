import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Enumeration;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/**
 * Makes permission.xml authoritative for the generated APK:
 * - In project/c.f(File), the XML permission list replaces app.json's old userPermission
 *   list just before it is written to the manifest.
 * - In project/c.h(), the copied project's permission.xml is deleted from the temporary
 *   assets directory before the APK is zipped.
 */
public final class PatchPackagingPermissionXml {

    private static final String TARGET = "net/fusionapp/project/c.class";
    private static final String OWNER = "net/fusionapp/project/c";
    private static final String HELPER = "net/fusionapp/permission/PermissionXml";

    public static void main(String[] args) throws Exception {
        if (args.length != 2) {
            System.err.println("usage: PatchPackagingPermissionXml <in.jar> <out.jar>");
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
        boolean patchedF = false;
        boolean patchedH = false;
        for (MethodNode method : node.methods) {
            if ("f".equals(method.name) && "(Ljava/io/File;)V".equals(method.desc)) {
                patchManifestPermissions(method);
                patchedF = true;
            } else if ("h".equals(method.name) && "()V".equals(method.desc)) {
                patchRemoveAsset(method);
                patchedH = true;
            }
        }
        if (!patchedF || !patchedH) {
            throw new IllegalStateException("packaging patch points not found: f="
                    + patchedF + ", h=" + patchedH);
        }
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static void patchManifestPermissions(MethodNode method) {
        MethodInsnNode setPermissions = null;
        for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null;
             insn = insn.getNext()) {
            if (insn instanceof MethodInsnNode) {
                MethodInsnNode call = (MethodInsnNode) insn;
                if ("e/e/a/i".equals(call.owner) && "B".equals(call.name)
                        && "([Ljava/lang/String;)V".equals(call.desc)) {
                    setPermissions = call;
                    break;
                }
            }
        }
        if (setPermissions == null) {
            throw new IllegalStateException("manifest writer B(String[]) call not found");
        }
        VarInsnNode writerLoad = null;
        for (AbstractInsnNode insn = setPermissions.getPrevious(); insn != null;
             insn = insn.getPrevious()) {
            if (insn instanceof VarInsnNode && insn.getOpcode() == Opcodes.ALOAD
                    && ((VarInsnNode) insn).var == 2) {
                writerLoad = (VarInsnNode) insn;
                break;
            }
        }
        if (writerLoad == null) {
            throw new IllegalStateException("manifest writer local load not found");
        }
        InsnList code = new InsnList();
        code.add(new VarInsnNode(Opcodes.ALOAD, 0));
        code.add(new FieldInsnNode(Opcodes.GETFIELD, OWNER, "f",
                "Lnet/fusionapp/project/g;"));
        code.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, "net/fusionapp/project/g", "j",
                "()Ljava/io/File;", false));
        code.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER, "manifestPermissions",
                "(Ljava/io/File;)[Ljava/lang/String;", false));
        code.add(new VarInsnNode(Opcodes.ASTORE, 4));
        method.instructions.insertBefore(writerLoad, code);
    }

    private static void patchRemoveAsset(MethodNode method) {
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
        code.add(new TypeInsnNode(Opcodes.NEW, "java/io/File"));
        code.add(new InsnNode(Opcodes.DUP));
        code.add(new VarInsnNode(Opcodes.ALOAD, 5));
        code.add(new LdcInsnNode("permission.xml"));
        code.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, "java/io/File", "<init>",
                "(Ljava/io/File;Ljava/lang/String;)V", false));
        code.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, "java/io/File", "delete",
                "()Z", false));
        code.add(new InsnNode(Opcodes.POP));
        method.instructions.insert(projectCopy, code);
    }

    private static byte[] readAll(InputStream in) throws Exception {
        try (InputStream input = in) {
            return input.readAllBytes();
        }
    }
}
