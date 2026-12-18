import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Enumeration;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/**
 * Android 14 / targetSdk 34 throws SecurityException when the old AndPermission
 * bridge registers its dynamic receiver with the two-argument
 * Context.registerReceiver. Replace that call with ReceiverCompat, which uses
 * RECEIVER_NOT_EXPORTED on Android 13+ and keeps the old call on older systems.
 */
public final class PatchPermissionReceiverFlags {
    private static final String TARGET = "com/yanzhenjie/permission/bridge/c.class";
    private static final String OLD_OWNER = "android/content/Context";
    private static final String HELPER = "net/fusionapp/core/ReceiverCompat";
    private static final String METHOD = "registerNotExported";
    private static final String OLD_DESC =
            "(Landroid/content/BroadcastReceiver;Landroid/content/IntentFilter;)Landroid/content/Intent;";
    private static final String NEW_DESC =
            "(Landroid/content/Context;Landroid/content/BroadcastReceiver;Landroid/content/IntentFilter;)Landroid/content/Intent;";

    public static void main(String[] args) throws Exception {
        if (args.length != 2) {
            System.err.println("usage: PatchPermissionReceiverFlags <in.jar> <out.jar>");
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
            throw new IllegalStateException("permission bridge targets: " + found);
        }
        if (changed != 1) {
            throw new IllegalStateException("permission bridge not patched; changed=" + changed);
        }
        System.out.println("permission bridge registerReceiver targets: " + found + ", changed: " + changed);
    }

    private static byte[] patch(InputStream in) throws Exception {
        ClassNode node = new ClassNode();
        new ClassReader(in).accept(node, 0);
        boolean found = false;
        boolean changed = false;
        for (MethodNode method : node.methods) {
            if (!"a".equals(method.name) || !"(Ljava/lang/String;)V".equals(method.desc)) {
                continue;
            }
            for (AbstractInsnNode insn = method.instructions.getFirst();
                 insn != null; insn = insn.getNext()) {
                if (!(insn instanceof MethodInsnNode)) {
                    continue;
                }
                MethodInsnNode call = (MethodInsnNode) insn;
                if (call.getOpcode() == Opcodes.INVOKEVIRTUAL
                        && OLD_OWNER.equals(call.owner)
                        && "registerReceiver".equals(call.name)
                        && OLD_DESC.equals(call.desc)) {
                    found = true;
                    call.setOpcode(Opcodes.INVOKESTATIC);
                    call.owner = HELPER;
                    call.name = METHOD;
                    call.desc = NEW_DESC;
                    call.itf = false;
                    changed = true;
                } else if (call.getOpcode() == Opcodes.INVOKESTATIC
                        && HELPER.equals(call.owner)
                        && METHOD.equals(call.name)
                        && NEW_DESC.equals(call.desc)) {
                    found = true;
                }
            }
        }
        if (!found) {
            throw new IllegalStateException("unsafe registerReceiver call not found in bridge c.a");
        }
        if (!changed) {
            return null;
        }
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
