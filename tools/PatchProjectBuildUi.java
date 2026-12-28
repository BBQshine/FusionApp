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
import org.objectweb.asm.tree.VarInsnNode;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Enumeration;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/**
 * Per-project packaging flow hook.
 *
 * <p>1. Replaces EditorActivity.v() (the 打包 navigation branch) with a call to
 * ProjectBuildUi.open(activity, projectInfo), which shows the project's config
 * bottom sheet and then the live log sheet.</p>
 * <p>2. Makes ProjectBuilder's cached encryption_lua field read the active
 * per-project snapshot instead of the removed global IDE setting.</p>
 */
public final class PatchProjectBuildUi {

    private static final String EDITOR = "net/fusionapp/editor/ui/activity/EditorActivity.class";
    private static final String EDITOR_OWNER = "net/fusionapp/editor/ui/activity/EditorActivity";
    private static final String UI_OWNER = "net/fusionapp/editor/ui/activity/ProjectBuildUi";
    private static final String BUILDER = "net/fusionapp/project/c.class";
    private static final String BUILDER_OWNER = "net/fusionapp/project/c";
    private static final String CONFIG_OWNER = "net/fusionapp/project/ProjectBuildConfig";

    public static void main(String[] args) throws Exception {
        if (args.length != 2) {
            System.err.println("usage: PatchProjectBuildUi <in.jar> <out.jar>");
            System.exit(2);
        }
        boolean editorPatched = false;
        boolean builderPatched = false;
        try (ZipFile zin = new ZipFile(args[0]);
             ZipOutputStream zout = new ZipOutputStream(Files.newOutputStream(Paths.get(args[1])))) {
            Enumeration<? extends ZipEntry> entries = zin.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                byte[] data;
                if (EDITOR.equals(entry.getName())) {
                    data = patchEditor(readAll(zin.getInputStream(entry)));
                    editorPatched = true;
                } else if (BUILDER.equals(entry.getName())) {
                    data = patchBuilder(readAll(zin.getInputStream(entry)));
                    builderPatched = true;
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
        if (!editorPatched || !builderPatched) {
            throw new IllegalStateException("missing target class: editor=" + editorPatched
                    + ", builder=" + builderPatched);
        }
        System.out.println("patched per-project packaging UI and builder encryption setting");
    }

    private static byte[] patchEditor(byte[] original) throws Exception {
        ClassNode node = new ClassNode();
        new ClassReader(original).accept(node, 0);
        boolean patched = false;
        for (MethodNode method : node.methods) {
            if (!"v".equals(method.name) || !"()V".equals(method.desc)) {
                continue;
            }
            method.instructions.clear();
            method.tryCatchBlocks.clear();
            if (method.localVariables != null) {
                method.localVariables.clear();
            }
            if (method.visibleLocalVariableAnnotations != null) {
                method.visibleLocalVariableAnnotations.clear();
            }
            if (method.invisibleLocalVariableAnnotations != null) {
                method.invisibleLocalVariableAnnotations.clear();
            }
            InsnList code = new InsnList();
            code.add(new VarInsnNode(Opcodes.ALOAD, 0));
            code.add(new VarInsnNode(Opcodes.ALOAD, 0));
            code.add(new FieldInsnNode(Opcodes.GETFIELD, EDITOR_OWNER, "h",
                    "Lnet/fusionapp/project/g;"));
            code.add(new MethodInsnNode(Opcodes.INVOKESTATIC, UI_OWNER, "open",
                    "(Lnet/fusionapp/editor/ui/activity/EditorActivity;"
                            + "Lnet/fusionapp/project/g;)V", false));
            code.add(new InsnNode(Opcodes.RETURN));
            method.instructions.add(code);
            method.maxStack = Math.max(method.maxStack, 3);
            method.maxLocals = Math.max(method.maxLocals, 1);
            patched = true;
        }
        if (!patched) {
            throw new IllegalStateException("EditorActivity.v() not found");
        }
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static byte[] patchBuilder(byte[] original) throws Exception {
        ClassNode node = new ClassNode();
        new ClassReader(original).accept(node, 0);
        boolean patched = false;
        for (MethodNode method : node.methods) {
            if (!"<init>".equals(method.name)
                    || !"(Landroid/content/Context;Lnet/fusionapp/project/g;Ljava/io/File;Ljava/io/File;Lnet/fusionapp/core/h;)V"
                    .equals(method.desc)) {
                continue;
            }
            FieldInsnNode putEncryption = null;
            for (AbstractInsnNode insn : method.instructions) {
                if (insn instanceof FieldInsnNode) {
                    FieldInsnNode field = (FieldInsnNode) insn;
                    if (field.getOpcode() == Opcodes.PUTFIELD && BUILDER_OWNER.equals(field.owner)
                            && "c".equals(field.name) && "Z".equals(field.desc)) {
                        putEncryption = field;
                    }
                }
            }
            if (putEncryption == null) {
                throw new IllegalStateException("ProjectBuilder.c putfield not found");
            }
            InsnList code = new InsnList();
            code.add(new VarInsnNode(Opcodes.ALOAD, 0));
            code.add(new LdcInsnNode("encryption_lua"));
            code.add(new MethodInsnNode(Opcodes.INVOKESTATIC, CONFIG_OWNER, "isActive",
                    "(Ljava/lang/String;)Z", false));
            code.add(new FieldInsnNode(Opcodes.PUTFIELD, BUILDER_OWNER, "c", "Z"));
            method.instructions.insert(putEncryption, code);
            patched = true;
        }
        if (!patched) {
            throw new IllegalStateException("ProjectBuilder constructor not found");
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
