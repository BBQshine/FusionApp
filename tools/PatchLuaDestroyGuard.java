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
 * Guards the ON_DESTROY cleanup in net.fusionapp.core.h (implements the
 * lifecycle observer through net.fusionapp.core.c).
 *
 * The original k(owner,event) does:
 *   for (LuaGcable c : p) if (!c.isGc()) c.gc();
 *   System.gc();
 *   this.j.gc(2, 1);                         // j == null if h was never initialized
 *
 * Replace the virtual calls by equal-stack static helpers:
 *   LuaGcable.gc()  -> LuaStateGcGuard.gcGcableIfPresent(LuaGcable)V
 *   LuaState.gc(II)I -> LuaStateGcGuard.gcIfPresent(LuaState;II)I
 * No instructions are inserted; the legacy class's max stack/locals and all
 * control-flow edges stay unchanged.
 */
public final class PatchLuaDestroyGuard {

    private static final String OWNER = "net/fusionapp/core/h";
    private static final String HELPER = "net/fusionapp/core/LuaStateGcGuard";

    public static void main(String[] args) throws Exception {
        if (args.length != 2) {
            System.err.println("usage: PatchLuaDestroyGuard <in.jar> <out.jar>");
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
            throw new IllegalStateException("net.fusionapp.core.h not found");
        }
        System.out.println("patched LuaState/LuaGcable destroy cleanup guard");
    }

    private static byte[] patch(byte[] original) {
        ClassNode node = new ClassNode();
        new ClassReader(original).accept(node, 0);
        MethodNode target = null;
        for (MethodNode method : node.methods) {
            if ("k".equals(method.name)
                    && ("(Landroidx/lifecycle/LifecycleOwner;"
                    + "Landroidx/lifecycle/Lifecycle$Event;)V").equals(method.desc)) {
                target = method;
                break;
            }
        }
        if (target == null) {
            throw new IllegalStateException("core.h.k lifecycle cleanup method missing");
        }
        int stateGcPatched = 0;
        int gcablePatched = 0;
        for (AbstractInsnNode insn = target.instructions.getFirst(); insn != null; ) {
            AbstractInsnNode next = insn.getNext();
            if (!(insn instanceof MethodInsnNode)) {
                insn = next;
                continue;
            }
            MethodInsnNode call = (MethodInsnNode) insn;
            if ("com/luajava/LuaState".equals(call.owner) && "gc".equals(call.name)
                    && "(II)I".equals(call.desc)) {
                target.instructions.set(insn, new MethodInsnNode(Opcodes.INVOKESTATIC,
                        HELPER, "gcIfPresent",
                        "(Lcom/luajava/LuaState;II)I", false));
                stateGcPatched++;
            } else if ("com/androlua/LuaGcable".equals(call.owner)
                    && "gc".equals(call.name) && "()V".equals(call.desc)) {
                target.instructions.set(insn, new MethodInsnNode(Opcodes.INVOKESTATIC,
                        HELPER, "gcGcableIfPresent",
                        "(Lcom/androlua/LuaGcable;)V", false));
                gcablePatched++;
            }
            insn = next;
        }
        if (stateGcPatched != 1 || gcablePatched != 1) {
            throw new IllegalStateException("core.h.k cleanup call mismatch: state="
                    + stateGcPatched + ", gcable=" + gcablePatched);
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static byte[] readAll(InputStream input) throws Exception {
        try (InputStream in = input) {
            return in.readAllBytes();
        }
    }
}
