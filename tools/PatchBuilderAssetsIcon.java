import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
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
 * Makes the IDE's project packager drop the copied project icon from the packaged assets:
 * the project's icon.png must still replace res/drawable/icon.png (launcher icon), but
 * assets/icon.png inside the built APK is redundant and is deleted here.
 *
 * <p>Target: net/fusionapp/project/c#h()V. Right after it replaces
 * build_temp/res/drawable/icon.png (FileUtils.copyFile) it zips build_temp; the inserted code
 * deletes new File(buildTemp, "assets/icon.png") first.</p>
 */
public final class PatchBuilderAssetsIcon {

    private static final String OWNER = "net/fusionapp/project/c";

    public static void main(String[] args) throws Exception {
        if (args.length != 2) {
            System.err.println("usage: PatchBuilderAssetsIcon <in.jar> <out.jar>");
            System.exit(2);
        }
        int patched = 0;
        try (ZipFile zin = new ZipFile(args[0]);
             ZipOutputStream zout = new ZipOutputStream(Files.newOutputStream(Paths.get(args[1])))) {
            Enumeration<? extends ZipEntry> entries = zin.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                byte[] data;
                if ("net/fusionapp/project/c.class".equals(entry.getName())) {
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
            if (!"h".equals(method.name) || !"()V".equals(method.desc)) {
                continue;
            }
            AbstractInsnNode insertAfter = null;
            for (AbstractInsnNode insn : method.instructions.toArray()) {
                if (insn instanceof MethodInsnNode) {
                    MethodInsnNode mi = (MethodInsnNode) insn;
                    if ("org/apache/commons/io/b".equals(mi.owner)
                            && "g".equals(mi.name)
                            && "(Ljava/io/File;Ljava/io/File;)V".equals(mi.desc)) {
                        insertAfter = insn;
                        break;
                    }
                }
            }
            if (insertAfter == null) {
                throw new IllegalStateException("icon copy call not found");
            }
            // In this class's bytecode slot 3 holds build_temp here (it is also the value passed
            // to LuaUtil.zip below); slot 4 is the project icon source file.
            InsnList code = new InsnList();
            code.add(new TypeInsnNode(Opcodes.NEW, "java/io/File"));
            code.add(new InsnNode(Opcodes.DUP));
            code.add(new VarInsnNode(Opcodes.ALOAD, 3));
            code.add(new LdcInsnNode("assets/icon.png"));
            code.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, "java/io/File", "<init>",
                    "(Ljava/io/File;Ljava/lang/String;)V", false));
            code.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, "java/io/File", "delete",
                    "()Z", false));
            code.add(new InsnNode(Opcodes.POP));
            method.instructions.insert(insertAfter, code);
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
