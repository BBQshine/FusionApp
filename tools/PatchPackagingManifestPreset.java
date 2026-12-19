import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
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
 * Makes the project's AndroidManifest.xml preset the source of the generated APK's
 * binary manifest.
 *
 * - net.fusionapp.project.c.f(File) is replaced with a call to
 *   ProjectManifestPackager.compileForPackaging(g projectInfo, File extractedTemplateManifest).
 *   That compiles the project XML through ARSCLib against the template resources.arsc and
 *   overwrites the extracted binary manifest before the APK is zipped.
 * - After c.h() copies the project directory into assets, the source-text
 *   assets/AndroidManifest.xml is deleted so only the compiled root manifest remains.
 */
public final class PatchPackagingManifestPreset {

    private static final String TARGET = "net/fusionapp/project/c.class";
    private static final String OWNER = "net/fusionapp/project/c";
    private static final String PACKAGER = "net/fusionapp/permission/ProjectManifestPackager";
    private static final String COMPILE_DESC =
            "(Lnet/fusionapp/project/g;Ljava/io/File;)V";

    public static void main(String[] args) throws Exception {
        if (args.length != 2) {
            System.err.println("usage: PatchPackagingManifestPreset <in.jar> <out.jar>");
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
        System.out.println("patched AndroidManifest preset packaging classes: " + patched);
    }

    private static byte[] patch(InputStream in) throws Exception {
        ClassNode node = new ClassNode();
        new ClassReader(in).accept(node, 0);
        boolean patchedF = false;
        boolean patchedH = false;
        for (MethodNode method : node.methods) {
            if ("f".equals(method.name) && "(Ljava/io/File;)V".equals(method.desc)) {
                if (containsPackagerCall(method)) {
                    patchedF = true;
                    continue;
                }
                replaceManifestBuild(method);
                patchedF = true;
            } else if ("h".equals(method.name) && "()V".equals(method.desc)) {
                patchRemoveManifestAsset(method);
                patchedH = true;
            }
        }
        if (!patchedF || !patchedH) {
            throw new IllegalStateException("manifest packaging patch points not found: f="
                    + patchedF + ", h=" + patchedH);
        }
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static boolean containsPackagerCall(MethodNode method) {
        for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null;
             insn = insn.getNext()) {
            if (insn instanceof MethodInsnNode) {
                MethodInsnNode call = (MethodInsnNode) insn;
                if (PACKAGER.equals(call.owner) && "compileForPackaging".equals(call.name)
                        && COMPILE_DESC.equals(call.desc)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static void replaceManifestBuild(MethodNode method) {
        method.instructions.clear();
        method.tryCatchBlocks.clear();
        method.localVariables = null;
        method.visibleLocalVariableAnnotations = null;
        method.invisibleLocalVariableAnnotations = null;

        InsnList code = new InsnList();
        code.add(new VarInsnNode(Opcodes.ALOAD, 0));
        code.add(new FieldInsnNode(Opcodes.GETFIELD, OWNER, "f",
                "Lnet/fusionapp/project/g;"));
        code.add(new VarInsnNode(Opcodes.ALOAD, 1));
        code.add(new MethodInsnNode(Opcodes.INVOKESTATIC, PACKAGER,
                "compileForPackaging", COMPILE_DESC, false));
        code.add(new InsnNode(Opcodes.RETURN));
        method.instructions.add(code);
        method.maxStack = 2;
        method.maxLocals = 2;
    }

    private static void patchRemoveManifestAsset(MethodNode method) {
        MethodInsnNode projectCopy = null;
        for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null;
             insn = insn.getNext()) {
            if (insn instanceof MethodInsnNode) {
                MethodInsnNode call = (MethodInsnNode) insn;
                if ("org/apache/commons/io/b".equals(call.owner)
                        && "c".equals(call.name)
                        && "(Ljava/io/File;Ljava/io/File;)V".equals(call.desc)) {
                    projectCopy = call;
                    break;
                }
            }
        }
        if (projectCopy == null) {
            throw new IllegalStateException("project assets copy call not found");
        }
        InsnList code = new InsnList();
        code.add(new TypeInsnNode(Opcodes.NEW, "java/io/File"));
        code.add(new InsnNode(Opcodes.DUP));
        code.add(new VarInsnNode(Opcodes.ALOAD, 5));
        code.add(new LdcInsnNode("AndroidManifest.xml"));
        code.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, "java/io/File", "<init>",
                "(Ljava/io/File;Ljava/lang/String;)V", false));
        code.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, "java/io/File", "delete",
                "()Z", false));
        code.add(new InsnNode(Opcodes.POP));
        method.instructions.insert(projectCopy, code);
    }

    private static byte[] readAll(InputStream in) throws Exception {
        try (InputStream input = in) {
            return input.readAllBytes();
        }
    }
}
