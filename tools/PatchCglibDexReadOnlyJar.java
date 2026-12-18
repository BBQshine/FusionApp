import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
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
 * Android 14+ / targetSdk 34 refuses DexClassLoader for writable DEX files.
 * luajava.override creates its runtime subclass with cglib's DexMaker, which
 * writes Generated_*.jar under getExternalFilesDir("dexfiles"), then loads it
 * immediately.  Mark that jar read-only before constructing DexClassLoader.
 *
 * The method is an instance method:
 *   private ClassLoader generateClassLoader(File jar, File optDir, ClassLoader parent)
 * so local slot 1 is the generated jar File.
 */
public final class PatchCglibDexReadOnlyJar {
    private static final String TARGET = "com/android/cglib/dx/DexMaker.class";
    private static final String METHOD = "generateClassLoader";
    private static final String DESC =
            "(Ljava/io/File;Ljava/io/File;Ljava/lang/ClassLoader;)Ljava/lang/ClassLoader;";

    public static void main(String[] args) throws Exception {
        if (args.length != 2) {
            System.err.println("usage: PatchCglibDexReadOnlyJar <in.jar> <out.jar>");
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
        if (found == 0) {
            throw new IllegalStateException("target class not found: " + TARGET);
        }
        System.out.println("DexMaker targets: " + found + ", changed: " + changed);
    }

    private static byte[] patch(InputStream in) throws Exception {
        ClassNode node = new ClassNode();
        new ClassReader(in).accept(node, 0);
        boolean found = false;
        boolean changed = false;
        for (MethodNode method : node.methods) {
            if (!METHOD.equals(method.name) || !DESC.equals(method.desc)) {
                continue;
            }
            found = true;
            if (hasHook(method)) {
                continue;
            }
            InsnList code = new InsnList();
            code.add(new VarInsnNode(Opcodes.ALOAD, 1));
            code.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, "java/io/File",
                    "setReadOnly", "()Z", false));
            code.add(new InsnNode(Opcodes.POP));
            method.instructions.insert(code);
            changed = true;
        }
        if (!found) {
            throw new IllegalStateException("DexMaker." + METHOD + " not found");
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
                if ("java/io/File".equals(call.owner)
                        && "setReadOnly".equals(call.name)) {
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
