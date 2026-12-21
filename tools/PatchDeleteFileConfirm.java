import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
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
 * Replaces the IDE file browser's arithmetic "consciousness verification"
 * when deleting .lua/.aly files with the normal confirm-delete flow already
 * used for other files.
 *
 * Target: net.fusionapp.d.b.n$c.onMenuItemSelected(MenuBuilder, MenuItem)Z
 *  - the verification-mode flag (local 6) is forced false, so the dialog shows
 *    the normal message and the positive button invokes the plain delete path;
 *  - the normal message now includes an explicit irreversible-delete warning
 *    (DeleteFileConfirmText.message);
 *  - the positive button label changes from OK to the existing "删除" string.
 *
 * Only same-shape instruction substitutions are performed; no instruction is
 * inserted into existing legacy methods and max stack/locals are preserved.
 */
public final class PatchDeleteFileConfirm {

    private static final String OWNER = "net/fusionapp/d/b/n$c";
    private static final String HELPER = "net/fusionapp/ui/f/e/DeleteFileConfirmText";
    private static final int ANDROID_OK = 17039370;
    private static final int STRING_DELETE = 2131820656;

    public static void main(String[] args) throws Exception {
        if (args.length != 2) {
            System.err.println("usage: PatchDeleteFileConfirm <in.jar> <out.jar>");
            System.exit(2);
        }
        boolean found = false;
        try (ZipFile zin = new ZipFile(args[0]);
             ZipOutputStream zout = new ZipOutputStream(Files.newOutputStream(Paths.get(args[1])))) {
            Enumeration<? extends ZipEntry> entries = zin.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                byte[] data = readAll(zin.getInputStream(entry));
                if ((OWNER + ".class").equals(entry.getName())) {
                    data = patch(data);
                    found = true;
                }
                ZipEntry out = new ZipEntry(entry.getName());
                out.setTime(entry.getTime());
                zout.putNextEntry(out);
                zout.write(data);
                zout.closeEntry();
            }
        }
        if (!found) {
            throw new IllegalStateException("file browser menu class not found");
        }
        System.out.println("patched IDE delete-file confirmation dialog");
    }

    private static byte[] patch(byte[] original) {
        ClassNode node = new ClassNode();
        new ClassReader(original).accept(node, 0);
        MethodNode target = null;
        for (MethodNode method : node.methods) {
            if ("onMenuItemSelected".equals(method.name)
                    && ("(Landroidx/appcompat/view/menu/MenuBuilder;"
                    + "Landroid/view/MenuItem;)Z").equals(method.desc)) {
                target = method;
                break;
            }
        }
        if (target == null) {
            throw new IllegalStateException("n$c.onMenuItemSelected not found");
        }

        boolean bypassedVerification = false;
        int deleteLabels = 0;
        int messages = 0;
        final String builderOwner =
                "com/google/android/material/dialog/MaterialAlertDialogBuilder";
        final String setMessageDesc =
                "(Ljava/lang/CharSequence;)L" + builderOwner + ";";
        for (AbstractInsnNode insn = target.instructions.getFirst(); insn != null;
             insn = insn.getNext()) {
            if (!(insn instanceof LdcInsnNode)) {
                continue;
            }
            Object value = ((LdcInsnNode) insn).cst;
            if (value instanceof Integer && ((Integer) value).intValue() == ANDROID_OK) {
                ((LdcInsnNode) insn).cst = Integer.valueOf(STRING_DELETE);
                deleteLabels++;
            }
        }

        for (AbstractInsnNode insn = target.instructions.getFirst(); insn != null;
             insn = insn.getNext()) {
            if (!(insn instanceof MethodInsnNode)) {
                continue;
            }
            MethodInsnNode call = (MethodInsnNode) insn;
            if (!"setMessage".equals(call.name) || !setMessageDesc.equals(call.desc)
                    || !builderOwner.equals(call.owner)) {
                continue;
            }
            AbstractInsnNode previous = previousReal(insn);
            if (previous instanceof MethodInsnNode) {
                MethodInsnNode source = (MethodInsnNode) previous;
                if ("java/io/File".equals(source.owner)
                        && "getAbsolutePath".equals(source.name)
                        && "()Ljava/lang/String;".equals(source.desc)) {
                    target.instructions.set(source, new MethodInsnNode(Opcodes.INVOKESTATIC,
                            HELPER, "message", "(Ljava/io/File;)Ljava/lang/String;", false));
                    messages++;
                }
            }
        }

        /*
         * The original code computes z (local 6): 1 for .lua/.aly project
         * sources, 0 otherwise. z controls BOTH the dialog's input view and
         * its onShow listener, so change the value where it is stored rather
         * than only one branch load. Every path then uses the ordinary
         * confirmation dialog and the plain positive-click delete.
         */
        for (AbstractInsnNode insn = target.instructions.getFirst(); insn != null;
             insn = insn.getNext()) {
            if (insn instanceof VarInsnNode && insn.getOpcode() == Opcodes.ISTORE
                    && ((VarInsnNode) insn).var == 6) {
                AbstractInsnNode previous = previousReal(insn);
                if (previous != null && previous.getOpcode() == Opcodes.ICONST_1) {
                    target.instructions.set(previous, new InsnNode(Opcodes.ICONST_0));
                    bypassedVerification = true;
                    break;
                }
            }
        }

        if (!bypassedVerification || deleteLabels != 1 || messages != 1) {
            throw new IllegalStateException("delete confirm hook mismatch: verification="
                    + bypassedVerification + ", labels=" + deleteLabels
                    + ", messages=" + messages);
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static AbstractInsnNode previousReal(AbstractInsnNode node) {
        AbstractInsnNode previous = node.getPrevious();
        while (previous != null && previous.getOpcode() < 0) {
            previous = previous.getPrevious();
        }
        return previous;
    }

    private static byte[] readAll(InputStream input) throws Exception {
        try (InputStream in = input) {
            return in.readAllBytes();
        }
    }
}
