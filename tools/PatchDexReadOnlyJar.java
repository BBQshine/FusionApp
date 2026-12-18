import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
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
 * Android 14 / targetSdk 34 refuses to create a DexClassLoader for a writable
 * DEX file.  LuaDexLoader.loadDex builds its classloader from the project's
 * external libs/*.dex file, so pass that path through DexReadOnlyCompat first.
 */
public final class PatchDexReadOnlyJar {
    private static final String TARGET = "com/androlua/LuaDexLoader.class";
    private static final String OWNER = "com/androlua/LuaDexLoader";
    private static final String HELPER = "net/fusionapp/core/DexReadOnlyCompat";

    public static void main(String[] args) throws Exception {
        if (args.length != 2) {
            System.err.println("usage: PatchDexReadOnlyJar <in.jar> <out.jar>");
            System.exit(2);
        }
        int changed = 0;
        int found = 0;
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
        if (found == 0) {
            throw new IllegalStateException("target class not found: " + TARGET);
        }
        System.out.println("LuaDexLoader targets: " + found + ", changed: " + changed);
    }

    private static byte[] patch(InputStream in) throws Exception {
        ClassNode node = new ClassNode();
        new ClassReader(in).accept(node, 0);
        boolean found = false;
        boolean changed = false;
        for (MethodNode method : node.methods) {
            if (!"loadDex".equals(method.name)
                    || !"(Ljava/lang/String;)Ldalvik/system/DexClassLoader;".equals(method.desc)) {
                continue;
            }
            found = true;
            if (hasHook(method)) {
                continue;
            }
            TypeInsnNode classLoaderNew = null;
            for (AbstractInsnNode insn = method.instructions.getFirst();
                 insn != null; insn = insn.getNext()) {
                if (insn instanceof TypeInsnNode && insn.getOpcode() == Opcodes.NEW
                        && "com/androlua/LuaDexClassLoader".equals(((TypeInsnNode) insn).desc)) {
                    if (classLoaderNew != null) {
                        throw new IllegalStateException("multiple LuaDexClassLoader allocations in loadDex");
                    }
                    classLoaderNew = (TypeInsnNode) insn;
                }
            }
            if (classLoaderNew == null) {
                throw new IllegalStateException("LuaDexClassLoader allocation not found in loadDex");
            }
            InsnList code = new InsnList();
            code.add(new VarInsnNode(Opcodes.ALOAD, 0));
            code.add(new FieldInsnNode(Opcodes.GETFIELD, OWNER, "mContext",
                    "Lcom/androlua/LuaContext;"));
            code.add(new MethodInsnNode(Opcodes.INVOKEINTERFACE, "com/androlua/LuaContext",
                    "getContext", "()Landroid/content/Context;", true));
            code.add(new VarInsnNode(Opcodes.ALOAD, 2));
            code.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER, "prepare",
                    "(Landroid/content/Context;Ljava/lang/String;)Ljava/lang/String;", false));
            code.add(new VarInsnNode(Opcodes.ASTORE, 2));
            method.instructions.insertBefore(classLoaderNew, code);
            changed = true;
        }
        if (!found) {
            throw new IllegalStateException("LuaDexLoader.loadDex(String) not found");
        }
        if (!changed) {
            return null;
        }
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static boolean hasHook(MethodNode method) {
        for (AbstractInsnNode insn = method.instructions.getFirst();
             insn != null; insn = insn.getNext()) {
            if (insn instanceof MethodInsnNode) {
                MethodInsnNode call = (MethodInsnNode) insn;
                if (HELPER.equals(call.owner) && "prepare".equals(call.name)) {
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
