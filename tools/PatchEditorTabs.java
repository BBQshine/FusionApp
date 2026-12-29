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

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Enumeration;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/**
 * Routes EditorActivity's tab switching through the app-side EditorTabs cache.
 *
 * <p>u(Fragment) used to replace() (destroy + inflate) the current tab on
 * every click. It now delegates to EditorTabs.show(), which adds each tab once
 * and toggles hide/show + max lifecycle. x() returns the tracked current tab
 * because several cached fragments share the same container id. onDestroy
 * clears the activity-scoped cache map.</p>
 *
 * <p>w(String[]) used to find the fragment whose tab strip it was configuring with
 * {@code getSupportFragmentManager().findFragmentById(fragment_container_view)}.
 * Once several cached fragments are added to the same container that lookup can
 * return a hidden fragment, and hidden cached tabs still observe the shared editor
 * model. w is now routed to EditorTabIndicator.onTabs(), which only applies an
 * emission that matches the actually visible tab; EditorTabs.show() calls
 * EditorTabIndicator.sync() for cached tabs that no longer emit on their own.</p>
 */
public final class PatchEditorTabs {

    private static final String EDITOR = "net/fusionapp/editor/ui/activity/EditorActivity.class";
    private static final String EDITOR_OWNER = "net/fusionapp/editor/ui/activity/EditorActivity";
    private static final String TABS = "net/fusionapp/editor/ui/activity/EditorTabs";
    private static final String INDICATOR = "net/fusionapp/editor/ui/activity/EditorTabIndicator";

    public static void main(String[] args) throws Exception {
        if (args.length != 2) {
            System.err.println("usage: PatchEditorTabs <in.jar> <out.jar>");
            System.exit(2);
        }
        boolean found = false;
        try (ZipFile zin = new ZipFile(args[0]);
             ZipOutputStream zout = new ZipOutputStream(Files.newOutputStream(Paths.get(args[1])))) {
            Enumeration<? extends ZipEntry> entries = zin.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                byte[] data;
                if (EDITOR.equals(entry.getName())) {
                    data = patchEditor(readAll(zin.getInputStream(entry)));
                    found = true;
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
        if (!found) {
            throw new IllegalStateException("missing target class: " + EDITOR);
        }
        System.out.println("patched EditorActivity u/x/onDestroy for cached tabs");
    }

    private static byte[] patchEditor(byte[] original) {
        ClassNode node = new ClassNode();
        new ClassReader(original).accept(node, 0);
        boolean u = false;
        boolean x = false;
        boolean w = false;
        boolean destroy = false;
        for (MethodNode method : node.methods) {
            if ("u".equals(method.name) && "(Landroidx/fragment/app/Fragment;)V".equals(method.desc)) {
                clear(method);
                InsnList code = new InsnList();
                code.add(new VarInsnNode(Opcodes.ALOAD, 0));
                code.add(new VarInsnNode(Opcodes.ALOAD, 1));
                code.add(new MethodInsnNode(Opcodes.INVOKESTATIC, TABS, "show",
                        "(L" + EDITOR_OWNER + ";Landroidx/fragment/app/Fragment;)V", false));
                code.add(new InsnNode(Opcodes.RETURN));
                method.instructions.add(code);
                method.maxStack = Math.max(method.maxStack, 2);
                method.maxLocals = Math.max(method.maxLocals, 2);
                u = true;
            } else if ("x".equals(method.name)
                    && "()Lnet/fusionapp/editor/ui/fragment/s;".equals(method.desc)) {
                clear(method);
                InsnList code = new InsnList();
                code.add(new VarInsnNode(Opcodes.ALOAD, 0));
                code.add(new MethodInsnNode(Opcodes.INVOKESTATIC, TABS, "current",
                        "(L" + EDITOR_OWNER + ";)Lnet/fusionapp/editor/ui/fragment/s;", false));
                code.add(new InsnNode(Opcodes.ARETURN));
                method.instructions.add(code);
                method.maxStack = Math.max(method.maxStack, 1);
                method.maxLocals = Math.max(method.maxLocals, 1);
                x = true;
            } else if ("w".equals(method.name)
                    && "([Ljava/lang/String;)V".equals(method.desc)) {
                clear(method);
                InsnList code = new InsnList();
                code.add(new VarInsnNode(Opcodes.ALOAD, 0));
                code.add(new VarInsnNode(Opcodes.ALOAD, 1));
                code.add(new MethodInsnNode(Opcodes.INVOKESTATIC, INDICATOR, "onTabs",
                        "(L" + EDITOR_OWNER + ";[Ljava/lang/String;)V", false));
                code.add(new InsnNode(Opcodes.RETURN));
                method.instructions.add(code);
                method.maxStack = Math.max(method.maxStack, 2);
                method.maxLocals = Math.max(method.maxLocals, 2);
                w = true;
            } else if ("onDestroy".equals(method.name) && "()V".equals(method.desc)) {
                AbstractInsnNode lastReturn = null;
                for (AbstractInsnNode insn : method.instructions) {
                    if (insn.getOpcode() == Opcodes.RETURN) {
                        lastReturn = insn;
                    }
                }
                if (lastReturn == null) {
                    throw new IllegalStateException("EditorActivity.onDestroy return not found");
                }
                InsnList cleanup = new InsnList();
                cleanup.add(new VarInsnNode(Opcodes.ALOAD, 0));
                cleanup.add(new MethodInsnNode(Opcodes.INVOKESTATIC, TABS, "clear",
                        "(L" + EDITOR_OWNER + ";)V", false));
                method.instructions.insertBefore(lastReturn, cleanup);
                destroy = true;
            }
        }
        if (!u || !x || !w || !destroy) {
            throw new IllegalStateException("EditorActivity patch points missing: u=" + u
                    + ", x=" + x + ", w=" + w + ", onDestroy=" + destroy);
        }
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static void clear(MethodNode method) {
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
    }

    private static byte[] readAll(InputStream input) throws Exception {
        try (InputStream in = input) {
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            return out.toByteArray();
        }
    }
}
