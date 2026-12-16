import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.IntInsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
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
 * Adds the "MCP 服务" entry to the Mine tab list. The list item itself is
 * provided by the existing MineViewModel reading mine_item_titles/icons; this
 * patch only wires item index 6 to the new settings Activity.
 *
 * <p>In MineFragment.h(adapter, view, position):</p>
 * <pre>
 * if (position == 6) {
 *     McpEntry.openFromMine(view);
 *     return;
 * }
 * </pre>
 */
public final class PatchMcpEntry {

    private static final String TARGET = "net/fusionapp/ui/f/d/a.class";
    private static final String HELPER = "net/fusionapp/mcp/McpEntry";

    public static void main(String[] args) throws Exception {
        if (args.length != 2) {
            System.err.println("usage: PatchMcpEntry <in.jar> <out.jar>");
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
            if (!"h".equals(method.name)
                    || !"(Lcom/chad/library/a/a/b;Landroid/view/View;I)V".equals(method.desc)) {
                continue;
            }
            LabelNode skip = new LabelNode();
            InsnList injection = new InsnList();
            injection.add(new VarInsnNode(Opcodes.ILOAD, 3));
            injection.add(new IntInsnNode(Opcodes.BIPUSH, 6));
            injection.add(new JumpInsnNode(Opcodes.IF_ICMPNE, skip));
            injection.add(new VarInsnNode(Opcodes.ALOAD, 2));
            injection.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER, "openFromMine",
                    "(Landroid/view/View;)V", false));
            injection.add(new InsnNode(Opcodes.RETURN));
            injection.add(skip);
            method.instructions.insert(injection);
            patched = true;
            break;
        }
        if (!patched) {
            throw new IllegalStateException("MineFragment.h patch point not found");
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
