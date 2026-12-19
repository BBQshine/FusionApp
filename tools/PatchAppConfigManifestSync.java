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
 * App config 清单 fragment (default package d):
 * - u()V saves its EditTexts into the in-memory AppConfig. Hook before return so
 *   the project's AndroidManifest.xml follows via ProjectManifestSync.sync.
 * - v()V writes app.json in onDestroy when leaving the editor. Hook after it so the
 *   home page reloads its project models from disk and shows the new name/version.
 */
public final class PatchAppConfigManifestSync {

    private static final String OWNER = "d";
    private static final String HELPER = "net/fusionapp/permission/ProjectManifestSync";
    private static final String HELPER_METHOD = "sync";
    private static final String REFRESH_HELPER = "net/fusionapp/ui/f/e/ProjectListRefresh";
    private static final String REFRESH_METHOD = "refreshHome";

    public static void main(String[] args) throws Exception {
        if (args.length != 2) {
            System.err.println("usage: PatchAppConfigManifestSync <in.jar> <out.jar>");
            System.exit(2);
        }
        boolean patched = false;
        try (ZipFile zin = new ZipFile(args[0]);
             ZipOutputStream zout = new ZipOutputStream(Files.newOutputStream(Paths.get(args[1])))) {
            Enumeration<? extends ZipEntry> entries = zin.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                byte[] data;
                if ("d.class".equals(entry.getName())) {
                    data = patch(readAll(zin.getInputStream(entry)));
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
            throw new IllegalStateException("d.class not found");
        }
        System.out.println("patched app config save -> AndroidManifest sync");
    }

    private static byte[] patch(byte[] original) throws Exception {
        ClassNode node = new ClassNode();
        new ClassReader(original).accept(node, 0);
        boolean found = false;
        boolean refreshPatched = false;
        for (MethodNode method : node.methods) {
            if (!"()V".equals(method.desc)) {
                continue;
            }
            if ("u".equals(method.name)) {
                if (containsHelperCall(method, HELPER, HELPER_METHOD)) {
                    found = true;
                    continue;
                }
                AbstractInsnNode returnNode = lastReturn(method);
                InsnList sync = new InsnList();
                sync.add(new VarInsnNode(Opcodes.ALOAD, 0));
                sync.add(new FieldInsnNode(Opcodes.GETFIELD, OWNER, "d",
                        "Lnet/fusionapp/project/g;"));
                sync.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL,
                        "net/fusionapp/project/g", "j", "()Ljava/io/File;", false));
                sync.add(new VarInsnNode(Opcodes.ALOAD, 0));
                sync.add(new FieldInsnNode(Opcodes.GETFIELD, OWNER, "l",
                        "Lnet/fusionapp/core/config/AppConfig;"));
                sync.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER, HELPER_METHOD,
                        "(Ljava/io/File;Lnet/fusionapp/core/config/AppConfig;)V", false));
                method.instructions.insertBefore(returnNode, sync);
                found = true;
                continue;
            }
            if ("v".equals(method.name)) {
                if (containsHelperCall(method, REFRESH_HELPER, REFRESH_METHOD)) {
                    refreshPatched = true;
                    continue;
                }
                AbstractInsnNode returnNode = lastReturn(method);
                InsnList refresh = new InsnList();
                refresh.add(new MethodInsnNode(Opcodes.INVOKESTATIC, REFRESH_HELPER,
                        REFRESH_METHOD, "()V", false));
                method.instructions.insertBefore(returnNode, refresh);
                refreshPatched = true;
            }
        }
        if (!found || !refreshPatched) {
            throw new IllegalStateException("d hooks missing: manifestSync=" + found
                    + ", listRefresh=" + refreshPatched);
        }
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static AbstractInsnNode lastReturn(MethodNode method) {
        AbstractInsnNode returnNode = null;
        for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null;
             insn = insn.getNext()) {
            if (insn.getOpcode() == Opcodes.RETURN) {
                returnNode = insn;
            }
        }
        if (returnNode == null) {
            throw new IllegalStateException(method.name + "() has no RETURN");
        }
        return returnNode;
    }

    private static boolean containsHelperCall(MethodNode method, String owner, String name) {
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

    private static byte[] readAll(InputStream in) throws Exception {
        try (InputStream input = in) {
            return input.readAllBytes();
        }
    }
}
