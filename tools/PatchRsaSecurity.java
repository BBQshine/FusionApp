import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.LdcInsnNode;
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
 * Stops the IDE from creating the two empty folders PublicKey / PrivateKey in its external
 * files dir.
 *
 * <p>Why they appear: {@code com.androlua.util.RSASecurity} is dead AndroLua code, but its
 * static initializer computes its key paths with
 * {@code LuaApplication.getLuaExtDir("PublicKey")} / {@code ("PrivateKey")}; that overload does
 * {@code mkdirs()} as a side effect before returning the path. Something in the IDE (class list /
 * API index warm-up) resolves that class, so the two empty dirs are created on every start. The
 * key-pair feature itself never worked: it writes with FileOutputStream to those very paths, which
 * are now directories, so the write always throws and is swallowed.</p>
 *
 * <p>Patch: keep the exact same field values ("<luaExtDir>/PublicKey") but build them with
 * {@code getLuaExtDir()} + {@code concat}, which creates only the base dir (which already exists),
 * never the two subdirectories.</p>
 */
public final class PatchRsaSecurity {

    private static final String ENGINE = "com/androlua/LuaApplication";

    public static void main(String[] args) throws Exception {
        if (args.length != 2) {
            System.err.println("usage: PatchRsaSecurity <in.jar> <out.jar>");
            System.exit(2);
        }
        int patched = 0;
        try (ZipFile zin = new ZipFile(args[0]);
             ZipOutputStream zout = new ZipOutputStream(Files.newOutputStream(Paths.get(args[1])))) {
            Enumeration<? extends ZipEntry> entries = zin.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                byte[] data;
                if ("com/androlua/util/RSASecurity.class".equals(entry.getName())) {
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
        System.out.println("patched classes: " + patched);
    }

    private static byte[] patch(InputStream in) throws Exception {
        ClassNode node = new ClassNode();
        new ClassReader(in).accept(node, 0);
        for (MethodNode method : node.methods) {
            if (!"<clinit>".equals(method.name)) {
                continue;
            }
            InsnList code = new InsnList();
            String pending = null;
            for (AbstractInsnNode insn : method.instructions.toArray()) {
                if (insn instanceof LdcInsnNode
                        && ((LdcInsnNode) insn).cst instanceof String) {
                    String s = (String) ((LdcInsnNode) insn).cst;
                    if ("PublicKey".equals(s) || "PrivateKey".equals(s)) {
                        pending = s;
                        continue;
                    }
                }
                if (pending != null && insn instanceof MethodInsnNode) {
                    MethodInsnNode mi = (MethodInsnNode) insn;
                    if (mi.getOpcode() == Opcodes.INVOKEVIRTUAL
                            && ENGINE.equals(mi.owner)
                            && "getLuaExtDir".equals(mi.name)
                            && "(Ljava/lang/String;)Ljava/lang/String;".equals(mi.desc)) {
                        code.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, ENGINE,
                                "getLuaExtDir", "()Ljava/lang/String;", false));
                        code.add(new LdcInsnNode("/" + pending));
                        code.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, "java/lang/String",
                                "concat", "(Ljava/lang/String;)Ljava/lang/String;", false));
                        pending = null;
                        continue;
                    }
                }
                code.add(insn);
            }
            method.instructions = code;
            method.maxStack = Math.max(method.maxStack, 4);
            break;
        }
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static byte[] readAll(InputStream in) throws Exception {
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) {
            out.write(buf, 0, n);
        }
        in.close();
        return out.toByteArray();
    }
}
