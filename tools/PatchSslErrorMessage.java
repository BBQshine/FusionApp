import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Enumeration;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/**
 * Fixes the SSL-error dialog crash.
 *
 * <p>The engine calls {@code setMessage(sslError.getPrimaryError())}. That resolves to
 * {@code AlertDialog.Builder.setMessage(int)}, which treats the error code (0-5) as a string
 * resource id; resource id 4 does not exist and {@code Resources.getText()} throws
 * {@code Resources$NotFoundException} when the dialog is shown. Convert the code to a String and
 * call the CharSequence overload instead.</p>
 *
 * <p>Target: {@code net/fusionapp/core/ui/fragment/m$c} in the IDE jar. The template engine has
 * the same bug in {@code c/a/a/k/v/m$c} and is patched separately by
 * {@code tools/patch_template_ssl.py}.</p>
 */
public final class PatchSslErrorMessage {

    private static final String TARGET = "net/fusionapp/core/ui/fragment/m$c.class";
    private static final String DIALOG =
            "com/google/android/material/dialog/MaterialAlertDialogBuilder";
    private static final String OLD_DESC =
            "(I)Lcom/google/android/material/dialog/MaterialAlertDialogBuilder;";
    private static final String NEW_DESC =
            "(Ljava/lang/CharSequence;)Lcom/google/android/material/dialog/MaterialAlertDialogBuilder;";

    public static void main(String[] args) throws Exception {
        if (args.length != 2) {
            System.err.println("usage: PatchSslErrorMessage <in.jar> <out.jar>");
            System.exit(2);
        }
        int patchedClasses = 0;
        int patchedCalls = 0;
        try (ZipFile zin = new ZipFile(args[0]);
             ZipOutputStream zout = new ZipOutputStream(Files.newOutputStream(Paths.get(args[1])))) {
            Enumeration<? extends ZipEntry> entries = zin.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                byte[] data;
                if (TARGET.equals(entry.getName())) {
                    int[] count = new int[1];
                    data = patch(zin.getInputStream(entry), count);
                    patchedCalls += count[0];
                    patchedClasses++;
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
        if (patchedClasses == 0 || patchedCalls == 0) {
            throw new IllegalStateException("SSL message patch target not found in " + args[0]);
        }
        System.out.println("patched classes: " + patchedClasses + ", calls: " + patchedCalls);
    }

    private static byte[] patch(InputStream in, int[] countOut) throws Exception {
        ClassNode node = new ClassNode();
        new ClassReader(in).accept(node, 0);
        int count = 0;
        for (MethodNode method : node.methods) {
            if (!"onReceivedSslError".equals(method.name)) {
                continue;
            }
            for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null;
                 insn = insn.getNext()) {
                if (!(insn instanceof MethodInsnNode)) {
                    continue;
                }
                MethodInsnNode call = (MethodInsnNode) insn;
                if (!DIALOG.equals(call.owner) || !"setMessage".equals(call.name)
                        || !OLD_DESC.equals(call.desc)) {
                    continue;
                }
                method.instructions.insertBefore(call, new MethodInsnNode(
                        Opcodes.INVOKESTATIC, "java/lang/String", "valueOf",
                        "(I)Ljava/lang/String;", false));
                call.desc = NEW_DESC;
                count++;
            }
        }
        if (count == 0) {
            throw new IllegalStateException("setMessage(int) call not found in " + TARGET);
        }
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        countOut[0] = count;
        return writer.toByteArray();
    }

    private static byte[] readAll(InputStream in) throws Exception {
        try (InputStream input = in) {
            return input.readAllBytes();
        }
    }
}
