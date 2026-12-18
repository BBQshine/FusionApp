import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Enumeration;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/**
 * Insert an Android 11+ All Files Access request at the very beginning of
 * MainActivity.I() (the method that previously called AndPermission runtime
 * with READ/WRITE_EXTERNAL_STORAGE). If StorageAccessCompat handles the
 * request it returns true and we return early; on Android 10 and below it
 * returns false and the original bytecode runs unchanged. Also replace every
 * MainActivity AndPermission.isAllGranted(...READ/WRITE...) gate (startup and
 * import-source menu) with StorageAccessCompat.hasStorageAccess.
 */
public final class PatchStorageAccess {
    private static final String TARGET = "net/fusionapp/MainActivity.class";
    private static final String HELPER = "net/fusionapp/core/StorageAccessCompat";
    private static final String HELPER_METHOD = "requestIfNeeded";
    private static final String HELPER_DESC = "(Landroid/app/Activity;)Z";
    private static final String GATE_METHOD = "hasStorageAccess";
    private static final String GATE_DESC =
            "(Landroid/app/Activity;[[Ljava/lang/String;)Z";
    private static final String OLD_GATE_OWNER = "com/yanzhenjie/permission/b";
    private static final String OLD_GATE_NAME = "c";

    public static void main(String[] args) throws Exception {
        if (args.length != 2) {
            System.err.println("usage: PatchStorageAccess <in.jar> <out.jar>");
            System.exit(2);
        }
        int found = 0;
        int changed = 0;
        try (ZipFile zin = new ZipFile(args[0]);
             ZipOutputStream zout = new ZipOutputStream(Files.newOutputStream(Paths.get(args[1])))) {
            Enumeration<? extends ZipEntry> entries = zin.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                byte[] data;
                if (TARGET.equals(entry.getName())) {
                    found++;
                    data = readAll(zin.getInputStream(entry));
                    byte[] patched = patch(new ByteArrayInputStream(data));
                    if (patched != null) {
                        data = patched;
                        changed++;
                    }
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
        if (found != 1) {
            throw new IllegalStateException("MainActivity targets: " + found);
        }
        System.out.println("MainActivity storage request targets: " + found + ", changed: " + changed);
    }

    private static byte[] patch(InputStream in) throws Exception {
        ClassNode node = new ClassNode();
        new ClassReader(in).accept(node, 0);
        MethodNode target = null;
        for (MethodNode method : node.methods) {
            if ("I".equals(method.name) && "()V".equals(method.desc)) {
                if (target != null) {
                    throw new IllegalStateException("multiple MainActivity.I() methods");
                }
                target = method;
            }
        }
        if (target == null) {
            throw new IllegalStateException("MainActivity.I() not found");
        }
        boolean changed = false;
        boolean requestPatched = false;
        for (AbstractInsnNode insn = target.instructions.getFirst();
             insn != null; insn = insn.getNext()) {
            if (insn instanceof MethodInsnNode) {
                MethodInsnNode call = (MethodInsnNode) insn;
                if (call.getOpcode() == Opcodes.INVOKESTATIC
                        && HELPER.equals(call.owner)
                        && HELPER_METHOD.equals(call.name)
                        && HELPER_DESC.equals(call.desc)) {
                    requestPatched = true;
                }
            }
        }
        if (!requestPatched) {
            LabelNode original = new LabelNode();
            InsnList prefix = new InsnList();
            prefix.add(new VarInsnNode(Opcodes.ALOAD, 0));
            prefix.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER, HELPER_METHOD,
                    HELPER_DESC, false));
            prefix.add(new JumpInsnNode(Opcodes.IFEQ, original));
            prefix.add(new InsnNode(Opcodes.RETURN));
            prefix.add(original);
            // The branch target is the original method entry: locals=[this], stack=[].
            prefix.add(new FrameNode(Opcodes.F_SAME, 0, null, 0, null));
            target.instructions.insert(prefix);
            target.maxStack = Math.max(target.maxStack + 1, 2);
            changed = true;
        }
        int gateReplaced = 0;
        int gateAlready = 0;
        for (MethodNode method : node.methods) {
            for (AbstractInsnNode insn = method.instructions.getFirst();
                 insn != null; insn = insn.getNext()) {
                if (!(insn instanceof MethodInsnNode)) {
                    continue;
                }
                MethodInsnNode call = (MethodInsnNode) insn;
                if (call.getOpcode() == Opcodes.INVOKESTATIC
                        && HELPER.equals(call.owner)
                        && GATE_METHOD.equals(call.name)
                        && GATE_DESC.equals(call.desc)) {
                    gateAlready++;
                } else if (call.getOpcode() == Opcodes.INVOKESTATIC
                        && OLD_GATE_OWNER.equals(call.owner)
                        && OLD_GATE_NAME.equals(call.name)
                        && GATE_DESC.equals(call.desc)) {
                    call.owner = HELPER;
                    call.name = GATE_METHOD;
                    call.itf = false;
                    gateReplaced++;
                    changed = true;
                }
            }
        }
        if (gateReplaced + gateAlready == 0) {
            throw new IllegalStateException("no storage permission gate calls found in MainActivity");
        }
        if (!changed) {
            return null;
        }
        System.out.println("storage access patch: request=" + !requestPatched
                + ", gate replacements=" + gateReplaced + ", gate already=" + gateAlready);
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
