import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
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
 * When a Lua-implemented Java callback throws, LuaInvocationHandler catches the exception and
 * returns the default value for the method's return type. For non-primitive types that default is
 * null. Some Android callbacks require a non-null object; in particular
 * View.OnApplyWindowInsetsListener must return the WindowInsets, otherwise ViewGroup NPEs on
 * WindowInsets.isConsumed().
 *
 * <p>Replace the "return null" assignment in the catch path with a call to
 * LuaCallbackFallback.fallback(returnType, args). For WindowInsets/WindowInsetsCompat it returns
 * the matching argument that was passed into the callback.</p>
 */
public final class PatchLuaCallbackFallback {

    private static final String TARGET = "com/luajava/LuaInvocationHandler.class";
    private static final String HELPER = "com/luajava/LuaCallbackFallback";

    public static void main(String[] args) throws Exception {
        if (args.length != 2) {
            System.err.println("usage: PatchLuaCallbackFallback <in.jar> <out.jar>");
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
            if (!"invoke".equals(method.name)
                    || !"(Ljava/lang/Object;Ljava/lang/reflect/Method;[Ljava/lang/Object;)Ljava/lang/Object;"
                    .equals(method.desc)) {
                continue;
            }
            for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null;
                 insn = insn.getNext()) {
                if (!(insn instanceof MethodInsnNode)) {
                    continue;
                }
                MethodInsnNode call = (MethodInsnNode) insn;
                if (!"com/androlua/LuaContext".equals(call.owner)
                        || !"sendError".equals(call.name)) {
                    continue;
                }
                AbstractInsnNode loadNull = nextInstruction(insn.getNext());
                AbstractInsnNode storeResult = nextInstruction(
                        loadNull == null ? null : loadNull.getNext());
                if (loadNull instanceof VarInsnNode && loadNull.getOpcode() == Opcodes.ALOAD
                        && ((VarInsnNode) loadNull).var == 2
                        && storeResult instanceof VarInsnNode
                        && storeResult.getOpcode() == Opcodes.ASTORE
                        && ((VarInsnNode) storeResult).var == 1) {
                    InsnList replacement = new InsnList();
                    replacement.add(new VarInsnNode(Opcodes.ALOAD, 9));
                    replacement.add(new VarInsnNode(Opcodes.ALOAD, 3));
                    replacement.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER,
                            "fallback",
                            "(Ljava/lang/Class;Ljava/lang/Object;)Ljava/lang/Object;", false));
                    replacement.add(new VarInsnNode(Opcodes.ASTORE, 1));
                    method.instructions.insertBefore(loadNull, replacement);
                    method.instructions.remove(loadNull);
                    method.instructions.remove(storeResult);
                    patched = true;
                    break;
                }
            }
        }
        if (!patched) {
            throw new IllegalStateException("LuaInvocationHandler catch pattern not found");
        }
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static AbstractInsnNode nextInstruction(AbstractInsnNode node) {
        while (node != null && node.getOpcode() < 0) {
            node = node.getNext();
        }
        return node;
    }

    private static byte[] readAll(InputStream in) throws Exception {
        try (InputStream input = in) {
            return input.readAllBytes();
        }
    }
}
