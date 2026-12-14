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
 * Patch EditorActivity.C(ProjectPageInfo) so that changing project pages snapshots the editor
 * model's file list/current file for the old page and restores or clears state for the new page.
 *
 * <p>Inserted before "this.pageName = pageName":</p>
 * <pre>
 * EditorPageState.onPageChanged(this.model, this.pageName, pageName);
 * </pre>
 */
public final class PatchEditorPageState {

    private static final String TARGET = "net/fusionapp/editor/ui/activity/EditorActivity.class";
    private static final String HELPER = "net/fusionapp/editor/ui/activity/EditorPageState";

    public static void main(String[] args) throws Exception {
        if (args.length != 2) {
            System.err.println("usage: PatchEditorPageState <in.jar> <out.jar>");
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
            if (!"C".equals(method.name)
                    || !"(Lnet/fusionapp/project/ProjectPageInfo;)V".equals(method.desc)) {
                continue;
            }
            FieldInsnNode putPage = null;
            for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null;
                 insn = insn.getNext()) {
                if (insn instanceof FieldInsnNode) {
                    FieldInsnNode field = (FieldInsnNode) insn;
                    if (field.getOpcode() == Opcodes.PUTFIELD
                            && "i".equals(field.name)
                            && "Ljava/lang/String;".equals(field.desc)) {
                        putPage = field;
                        break;
                    }
                }
            }
            if (putPage == null) {
                continue;
            }
            AbstractInsnNode loadPage = previousInstruction(putPage);
            AbstractInsnNode loadThis = previousInstruction(loadPage);
            if (loadThis == null
                    || loadThis.getOpcode() != Opcodes.ALOAD
                    || ((VarInsnNode) loadThis).var != 0
                    || loadPage == null
                    || loadPage.getOpcode() != Opcodes.ALOAD
                    || ((VarInsnNode) loadPage).var != 1) {
                throw new IllegalStateException("unexpected PUTFIELD page sequence");
            }
            InsnList injection = new InsnList();
            injection.add(new VarInsnNode(Opcodes.ALOAD, 0));
            injection.add(new FieldInsnNode(Opcodes.GETFIELD, "net/fusionapp/editor/ui/activity/EditorActivity",
                    "m", "Lnet/fusionapp/e/c/a;"));
            injection.add(new VarInsnNode(Opcodes.ALOAD, 0));
            injection.add(new FieldInsnNode(Opcodes.GETFIELD, "net/fusionapp/editor/ui/activity/EditorActivity",
                    "i", "Ljava/lang/String;"));
            injection.add(new VarInsnNode(Opcodes.ALOAD, 1));
            injection.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER, "onPageChanged",
                    "(Lnet/fusionapp/e/c/a;Ljava/lang/String;Ljava/lang/String;)V", false));
            method.instructions.insertBefore(loadThis, injection);
            patched = true;
        }
        if (!patched) {
            throw new IllegalStateException("EditorActivity.C patch point not found");
        }
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static AbstractInsnNode previousInstruction(AbstractInsnNode node) {
        if (node == null) {
            return null;
        }
        AbstractInsnNode prev = node.getPrevious();
        while (prev != null && prev.getOpcode() < 0) {
            prev = prev.getPrevious();
        }
        return prev;
    }

    private static byte[] readAll(InputStream in) throws Exception {
        try (InputStream input = in) {
            return input.readAllBytes();
        }
    }
}
