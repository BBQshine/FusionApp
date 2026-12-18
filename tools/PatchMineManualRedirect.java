import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodNode;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Enumeration;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/**
 * Redirects the "教学手册" item (index 2) on the Mine page to the new offline
 * Lua manual reader. MineFragment.h(adapter, view, position) originally builds
 * an Intent with the class literal ManualActivity; replace that literal with
 * LuaManualActivity. The rest of the IntentUtil path is unchanged.
 */
public final class PatchMineManualRedirect {

    private static final String TARGET = "net/fusionapp/ui/f/d/a.class";
    private static final String OLD_CLASS = "net/fusionapp/ui/fragment/manual/ManualActivity";
    private static final String NEW_CLASS = "net/fusionapp/ui/fragment/manual/LuaManualActivity";
    private static final String HANDLER_DESC =
            "(Lcom/chad/library/a/a/b;Landroid/view/View;I)V";

    public static void main(String[] args) throws Exception {
        if (args.length != 2) {
            System.err.println("usage: PatchMineManualRedirect <in.jar> <out.jar>");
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
        boolean found = false;
        for (MethodNode method : node.methods) {
            if (!"h".equals(method.name) || !HANDLER_DESC.equals(method.desc)) {
                continue;
            }
            for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null;
                 insn = insn.getNext()) {
                if (insn.getOpcode() != Opcodes.LDC || !(insn instanceof LdcInsnNode)) {
                    continue;
                }
                Object constant = ((LdcInsnNode) insn).cst;
                if (!(constant instanceof Type)) {
                    continue;
                }
                Type type = (Type) constant;
                if (type.getSort() == Type.OBJECT && OLD_CLASS.equals(type.getInternalName())) {
                    ((LdcInsnNode) insn).cst = Type.getObjectType(NEW_CLASS);
                    found = true;
                } else if (type.getSort() == Type.OBJECT
                        && NEW_CLASS.equals(type.getInternalName())) {
                    found = true;
                }
            }
        }
        if (!found) {
            throw new IllegalStateException("MineFragment ManualActivity class literal not found");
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
