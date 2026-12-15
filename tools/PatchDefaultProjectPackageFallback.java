import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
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
 * The new-project dialog formats the package name from the app name. When the app name is
 * empty (or produces no usable English name), String.format yields exactly "com.example.".
 * Fall back to com.example.app instead of showing a dangling-dot package.
 *
 * Target: the anonymous TextWatcher net.fusionapp.ui.f.e.a$a, right before it calls
 * packageEditText.setText(generatedPackage).
 */
public final class PatchDefaultProjectPackageFallback {

    private static final String TARGET = "net/fusionapp/ui/f/e/a$a.class";
    private static final String BAD = "com.example.";
    private static final String FALLBACK = "com.example.app";

    public static void main(String[] args) throws Exception {
        if (args.length != 2) {
            System.err.println("usage: PatchDefaultProjectPackageFallback <in.jar> <out.jar>");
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
            if (!"onTextChanged".equals(method.name)
                    || !"(Ljava/lang/CharSequence;III)V".equals(method.desc)) {
                continue;
            }
            MethodInsnNode setText = null;
            for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null;
                 insn = insn.getNext()) {
                if (insn instanceof MethodInsnNode) {
                    MethodInsnNode call = (MethodInsnNode) insn;
                    if ("android/widget/EditText".equals(call.owner)
                            && "setText".equals(call.name)
                            && "(Ljava/lang/CharSequence;)V".equals(call.desc)) {
                        setText = call;
                        break;
                    }
                }
            }
            if (setText == null) {
                continue;
            }
            // The sequence before setText is: ALOAD editText, ALOAD packageString.
            AbstractInsnNode argLoad = previousReal(setText);
            AbstractInsnNode receiverLoad = previousReal(argLoad);
            if (argLoad == null || receiverLoad == null) {
                continue;
            }
            LabelNode continueLabel = new LabelNode();
            InsnList code = new InsnList();
            code.add(new LdcInsnNode(BAD));
            code.add(new VarInsnNode(Opcodes.ALOAD, 5));
            code.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, "java/lang/String", "equals",
                    "(Ljava/lang/Object;)Z", false));
            code.add(new JumpInsnNode(Opcodes.IFEQ, continueLabel));
            code.add(new LdcInsnNode(FALLBACK));
            code.add(new VarInsnNode(Opcodes.ASTORE, 5));
            code.add(continueLabel);
            method.instructions.insertBefore(receiverLoad, code);
            patched = true;
            break;
        }
        if (!patched) {
            throw new IllegalStateException("TextWatcher.setPkgText call not found");
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static AbstractInsnNode previousReal(AbstractInsnNode node) {
        AbstractInsnNode cursor = node == null ? null : node.getPrevious();
        while (cursor != null && cursor.getOpcode() < 0) {
            cursor = cursor.getPrevious();
        }
        return cursor;
    }

    private static byte[] readAll(InputStream in) throws Exception {
        try (InputStream input = in) {
            return input.readAllBytes();
        }
    }
}
