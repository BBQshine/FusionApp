import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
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
 * Hides the system bars while AgentWeb's video custom view is active.
 *
 * o.onShowCustomView() delegates to IVideo.c(); insert WebVideoFullscreenHelper.enter()
 * immediately before that delegation. v0.b() exits fullscreen; insert exit() before its
 * final return so both the ChromeClient callback and the Back-key path restore the
 * previous system UI state and requested orientation.
 */
public final class PatchAgentWebVideoFullscreen {

    private static final String O_CLASS = "net/fusionapp/core/webcore/o.class";
    private static final String V0_CLASS = "net/fusionapp/core/webcore/v0.class";
    private static final String O_OWNER = "net/fusionapp/core/webcore/o";
    private static final String V0_OWNER = "net/fusionapp/core/webcore/v0";
    private static final String HELPER = "net/fusionapp/core/webcore/WebVideoFullscreenHelper";

    public static void main(String[] args) throws Exception {
        if (args.length != 2) {
            System.err.println("usage: PatchAgentWebVideoFullscreen <in.jar> <out.jar>");
            System.exit(2);
        }
        int patched = 0;
        try (ZipFile zin = new ZipFile(args[0]);
             ZipOutputStream zout = new ZipOutputStream(Files.newOutputStream(Paths.get(args[1])))) {
            Enumeration<? extends ZipEntry> entries = zin.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                byte[] data;
                if (O_CLASS.equals(entry.getName())) {
                    data = patchO(zin.getInputStream(entry));
                    patched++;
                } else if (V0_CLASS.equals(entry.getName())) {
                    data = patchV0(zin.getInputStream(entry));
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
        if (patched != 2) {
            throw new IllegalStateException("expected two target classes, patched " + patched);
        }
        System.out.println("patched classes: " + patched);
    }

    private static byte[] patchO(InputStream in) throws Exception {
        ClassNode node = new ClassNode();
        new ClassReader(in).accept(node, 0);
        boolean already = false;
        for (MethodNode method : node.methods) {
            if (!"onShowCustomView".equals(method.name)
                    || !"(Landroid/view/View;Landroid/webkit/WebChromeClient$CustomViewCallback;)V"
                    .equals(method.desc)) {
                continue;
            }
            for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null;
                 insn = insn.getNext()) {
                if (insn instanceof MethodInsnNode) {
                    MethodInsnNode call = (MethodInsnNode) insn;
                    if ("net/fusionapp/core/webcore/c0".equals(call.owner)
                            && "c".equals(call.name)) {
                        if (containsHelper(method)) {
                            already = true;
                            break;
                        }
                        AbstractInsnNode c0Load = previous(
                                previous(previous(call)));
                        if (c0Load == null || c0Load.getOpcode() != Opcodes.ALOAD
                                || ((VarInsnNode) c0Load).var != 3) {
                            // Fall back to before the first delegate call argument load.
                            AbstractInsnNode cursor = call.getPrevious();
                            while (cursor != null && cursor.getOpcode() < 0) {
                                cursor = cursor.getPrevious();
                            }
                            // call.getPrevious() is ALOAD 2, then ALOAD 1, then ALOAD 3
                            cursor = previous(previous(cursor));
                            c0Load = cursor;
                        }
                        if (c0Load == null || c0Load.getOpcode() != Opcodes.ALOAD
                                || ((VarInsnNode) c0Load).var != 3) {
                            throw new IllegalStateException(
                                    "o.onShowCustomView delegate load not found");
                        }
                        InsnList insert = new InsnList();
                        insert.add(new VarInsnNode(Opcodes.ALOAD, 0));
                        insert.add(new FieldInsnNode(Opcodes.GETFIELD, O_OWNER, "c",
                                "Ljava/lang/ref/WeakReference;"));
                        insert.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL,
                                "java/lang/ref/WeakReference", "get",
                                "()Ljava/lang/Object;", false));
                        insert.add(new TypeInsnNode(Opcodes.CHECKCAST, "android/app/Activity"));
                        insert.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER, "enter",
                                "(Landroid/app/Activity;)V", false));
                        method.instructions.insertBefore(c0Load, insert);
                        already = true;
                        break;
                    }
                }
            }
            break;
        }
        if (!already) {
            throw new IllegalStateException("o.onShowCustomView insertion point not found");
        }
        return write(node);
    }

    private static byte[] patchV0(InputStream in) throws Exception {
        ClassNode node = new ClassNode();
        new ClassReader(in).accept(node, 0);
        boolean patched = false;
        for (MethodNode method : node.methods) {
            if (!"b".equals(method.name) || !"()V".equals(method.desc)) {
                continue;
            }
            if (containsHelper(method)) {
                patched = true;
                break;
            }
            AbstractInsnNode lastReturn = null;
            for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null;
                 insn = insn.getNext()) {
                if (insn.getOpcode() == Opcodes.RETURN) {
                    lastReturn = insn;
                }
            }
            if (lastReturn == null) {
                throw new IllegalStateException("v0.b return not found");
            }
            InsnList insert = new InsnList();
            insert.add(new VarInsnNode(Opcodes.ALOAD, 0));
            insert.add(new FieldInsnNode(Opcodes.GETFIELD, V0_OWNER, "a",
                    "Landroid/app/Activity;"));
            insert.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER, "exit",
                    "(Landroid/app/Activity;)V", false));
            method.instructions.insertBefore(lastReturn, insert);
            patched = true;
            break;
        }
        if (!patched) {
            throw new IllegalStateException("v0.b insertion point not found");
        }
        return write(node);
    }

    private static boolean containsHelper(MethodNode method) {
        for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null;
             insn = insn.getNext()) {
            if (insn instanceof MethodInsnNode) {
                MethodInsnNode call = (MethodInsnNode) insn;
                if (HELPER.equals(call.owner)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static AbstractInsnNode previous(AbstractInsnNode node) {
        if (node == null) {
            return null;
        }
        AbstractInsnNode current = node.getPrevious();
        while (current != null && current.getOpcode() < 0) {
            current = current.getPrevious();
        }
        return current;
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
