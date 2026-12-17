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
 * Calls LuaToSo.pack(context, buildTempDir, appConfig) after the existing Lua encryption
 * block in ProjectBuilder.h() and before the APK is zipped.
 *
 * The hook is inserted at the start of the block that loads g.d() (the project icon path),
 * which is the join point immediately after the optional "Compiling lua.." try/catch.
 */
public final class PatchLuaToSoHook {

    private static final String TARGET = "net/fusionapp/project/c.class";
    private static final String OWNER = "net/fusionapp/project/c";
    private static final String HELPER = "net/fusionapp/project/LuaToSo";

    public static void main(String[] args) throws Exception {
        if (args.length != 2) {
            System.err.println("usage: PatchLuaToSoHook <in.jar> <out.jar>");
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
            if (!"h".equals(method.name) || !"()V".equals(method.desc)) {
                continue;
            }
            if (hasHook(method)) {
                patched = true;
                continue;
            }
            MethodInsnNode iconGet = findProjectIconGet(method);
            if (iconGet == null) {
                throw new IllegalStateException("post-encryption hook point not found");
            }
            AbstractInsnNode getField = previousReal(iconGet);
            if (!(getField instanceof FieldInsnNode)
                    || !OWNER.equals(((FieldInsnNode) getField).owner)
                    || !"f".equals(((FieldInsnNode) getField).name)) {
                throw new IllegalStateException("icon getter receiver is not c.f");
            }
            AbstractInsnNode aloadThis = previousReal(getField);
            if (!(aloadThis instanceof VarInsnNode)
                    || aloadThis.getOpcode() != Opcodes.ALOAD
                    || ((VarInsnNode) aloadThis).var != 0) {
                throw new IllegalStateException("icon getter receiver load not found");
            }
            InsnList code = new InsnList();
            code.add(new VarInsnNode(Opcodes.ALOAD, 0));
            code.add(new FieldInsnNode(Opcodes.GETFIELD, OWNER, "e",
                    "Landroid/content/Context;"));
            code.add(new VarInsnNode(Opcodes.ALOAD, 3));
            code.add(new VarInsnNode(Opcodes.ALOAD, 0));
            code.add(new FieldInsnNode(Opcodes.GETFIELD, OWNER, "f",
                    "Lnet/fusionapp/project/g;"));
            code.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, "net/fusionapp/project/g", "b",
                    "()Lnet/fusionapp/core/config/AppConfig;", false));
            code.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER, "pack",
                    "(Landroid/content/Context;Ljava/io/File;"
                            + "Lnet/fusionapp/core/config/AppConfig;)V", false));
            method.instructions.insertBefore(aloadThis, code);
            patched = true;
        }
        if (!patched) {
            throw new IllegalStateException("ProjectBuilder.h() not found");
        }
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static boolean hasHook(MethodNode method) {
        for (AbstractInsnNode insn : method.instructions) {
            if (insn instanceof MethodInsnNode) {
                MethodInsnNode call = (MethodInsnNode) insn;
                if (HELPER.equals(call.owner) && "pack".equals(call.name)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static MethodInsnNode findProjectIconGet(MethodNode method) {
        MethodInsnNode result = null;
        for (AbstractInsnNode insn : method.instructions) {
            if (insn instanceof MethodInsnNode) {
                MethodInsnNode call = (MethodInsnNode) insn;
                if ("net/fusionapp/project/g".equals(call.owner)
                        && "d".equals(call.name)
                        && "()Ljava/io/File;".equals(call.desc)) {
                    if (result != null) {
                        throw new IllegalStateException("multiple g.d() calls in ProjectBuilder.h()");
                    }
                    result = call;
                }
            }
        }
        return result;
    }

    private static AbstractInsnNode previousReal(AbstractInsnNode insn) {
        AbstractInsnNode previous = insn.getPrevious();
        while (previous != null && previous.getOpcode() < 0) {
            previous = previous.getPrevious();
        }
        return previous;
    }

    private static byte[] readAll(InputStream in) throws Exception {
        try (InputStream input = in) {
            return input.readAllBytes();
        }
    }
}
