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
 * Adds home-page project pinning ("置顶"/"取消置顶") to the precompiled
 * ProjectFragment (net.fusionapp.ui.f.e.b) without recompiling it:
 *
 * <ul>
 *   <li>w(View,int) after reading R.array.projects_menu calls
 *       ProjectPin.decorateMenuLabels(fragment, position, labels) so a third,
 *       dynamic pin/unpin label is appended (original delete/export labels and
 *       their handling stay untouched).</li>
 *   <li>ProjectFragment$d.onMenuItemSelected (MenuBuilder.Callback) calls
 *       ProjectPin.handleMenu(fragment, labels, position, clickedTitle) right
 *       after it has stored the clicked title.</li>
 *   <li>ProjectFragment$b.a(List) (the LiveData observer of the project list)
 *       calls ProjectPin.applyOrder(fragment, list) first, which moves pinned
 *       projects to the top while keeping the original order of the rest.</li>
 * </ul>
 */
public final class PatchProjectPin {

    private static final String FRAGMENT = "net/fusionapp/ui/f/e/b";
    private static final String CALLBACK = "net/fusionapp/ui/f/e/b$d";
    private static final String OBSERVER = "net/fusionapp/ui/f/e/b$b";
    private static final String PIN = "net/fusionapp/project/ProjectPin";
    private static final String FRAGMENT_DESC = "Landroidx/fragment/app/Fragment;";
    private static final String LIST_DESC = "Ljava/util/List;";

    public static void main(String[] args) throws Exception {
        if (args.length != 2) {
            System.err.println("usage: PatchProjectPin <in.jar> <out.jar>");
            System.exit(2);
        }
        boolean[] found = new boolean[3];
        try (ZipFile zin = new ZipFile(args[0]);
             ZipOutputStream zout = new ZipOutputStream(Files.newOutputStream(Paths.get(args[1])))) {
            Enumeration<? extends ZipEntry> entries = zin.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                byte[] data;
                String name = entry.getName();
                if ((FRAGMENT + ".class").equals(name)) {
                    data = patchFragment(readAll(zin.getInputStream(entry)));
                    found[0] = true;
                } else if ((CALLBACK + ".class").equals(name)) {
                    data = patchCallback(readAll(zin.getInputStream(entry)));
                    found[1] = true;
                } else if ((OBSERVER + ".class").equals(name)) {
                    data = patchObserver(readAll(zin.getInputStream(entry)));
                    found[2] = true;
                } else {
                    data = readAll(zin.getInputStream(entry));
                }
                ZipEntry out = new ZipEntry(name);
                out.setTime(entry.getTime());
                zout.putNextEntry(out);
                zout.write(data);
                zout.closeEntry();
            }
        }
        if (!found[0] || !found[1] || !found[2]) {
            throw new IllegalStateException("ProjectFragment patch targets missing: w="
                    + found[0] + ", callback=" + found[1] + ", observer=" + found[2]);
        }
        System.out.println("patched ProjectFragment long-press menu + list observer for pin/unpin");
    }

    private static byte[] patchFragment(byte[] original) {
        ClassNode node = new ClassNode();
        new ClassReader(original).accept(node, 0);
        boolean patched = false;
        for (MethodNode method : node.methods) {
            if (!"w".equals(method.name)
                    || !"(Landroid/view/View;I)V".equals(method.desc)) {
                continue;
            }
            MethodInsnNode getLabels = null;
            for (AbstractInsnNode insn : method.instructions) {
                if (insn instanceof MethodInsnNode) {
                    MethodInsnNode call = (MethodInsnNode) insn;
                    if ("android/content/res/Resources".equals(call.owner)
                            && "getStringArray".equals(call.name)
                            && "(I)[Ljava/lang/String;".equals(call.desc)) {
                        getLabels = call;
                        break;
                    }
                }
            }
            if (getLabels == null) {
                throw new IllegalStateException("ProjectFragment.w getStringArray not found");
            }
            AbstractInsnNode store = nextReal(getLabels);
            if (!(store instanceof VarInsnNode) || store.getOpcode() != Opcodes.ASTORE
                    || ((VarInsnNode) store).var != 6) {
                throw new IllegalStateException("ProjectFragment.w label store shape changed");
            }
            InsnList inject = new InsnList();
            inject.add(new VarInsnNode(Opcodes.ALOAD, 0));
            inject.add(new VarInsnNode(Opcodes.ILOAD, 2));
            inject.add(new VarInsnNode(Opcodes.ALOAD, 6));
            inject.add(new MethodInsnNode(Opcodes.INVOKESTATIC, PIN, "decorateMenuLabels",
                    "(" + FRAGMENT_DESC + "I[Ljava/lang/String;)[Ljava/lang/String;", false));
            inject.add(new VarInsnNode(Opcodes.ASTORE, 6));
            method.instructions.insert(store, inject);
            method.maxStack = Math.max(method.maxStack, 4);
            patched = true;
            break;
        }
        if (!patched) {
            throw new IllegalStateException("ProjectFragment.w(View,int) not found");
        }
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static byte[] patchCallback(byte[] original) {
        ClassNode node = new ClassNode();
        new ClassReader(original).accept(node, 0);
        boolean patched = false;
        for (MethodNode method : node.methods) {
            if (!"onMenuItemSelected".equals(method.name)
                    || !"(Landroidx/appcompat/view/menu/MenuBuilder;Landroid/view/MenuItem;)Z"
                    .equals(method.desc)) {
                continue;
            }
            MethodInsnNode toString = null;
            for (AbstractInsnNode insn : method.instructions) {
                if (insn instanceof MethodInsnNode) {
                    MethodInsnNode call = (MethodInsnNode) insn;
                    if ("java/lang/Object".equals(call.owner) && "toString".equals(call.name)
                            && "()Ljava/lang/String;".equals(call.desc)) {
                        toString = call;
                        break;
                    }
                }
            }
            if (toString == null) {
                throw new IllegalStateException("ProjectFragment$d title toString not found");
            }
            AbstractInsnNode store = nextReal(toString);
            if (!(store instanceof VarInsnNode) || store.getOpcode() != Opcodes.ASTORE
                    || ((VarInsnNode) store).var != 1) {
                throw new IllegalStateException("ProjectFragment$d title store shape changed");
            }
            InsnList inject = new InsnList();
            inject.add(new VarInsnNode(Opcodes.ALOAD, 0));
            inject.add(new FieldInsnNode(Opcodes.GETFIELD, CALLBACK, "d",
                    "L" + FRAGMENT + ";"));
            inject.add(new VarInsnNode(Opcodes.ALOAD, 0));
            inject.add(new FieldInsnNode(Opcodes.GETFIELD, CALLBACK, "e", "[Ljava/lang/String;"));
            inject.add(new VarInsnNode(Opcodes.ALOAD, 0));
            inject.add(new FieldInsnNode(Opcodes.GETFIELD, CALLBACK, "f", "I"));
            inject.add(new VarInsnNode(Opcodes.ALOAD, 1));
            inject.add(new MethodInsnNode(Opcodes.INVOKESTATIC, PIN, "handleMenu",
                    "(" + FRAGMENT_DESC + "[Ljava/lang/String;ILjava/lang/String;)V", false));
            method.instructions.insert(store, inject);
            method.maxStack = Math.max(method.maxStack, 5);
            patched = true;
            break;
        }
        if (!patched) {
            throw new IllegalStateException("ProjectFragment$d.onMenuItemSelected not found");
        }
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static byte[] patchObserver(byte[] original) {
        ClassNode node = new ClassNode();
        new ClassReader(original).accept(node, 0);
        boolean patched = false;
        for (MethodNode method : node.methods) {
            if (!"a".equals(method.name) || !("(" + LIST_DESC + ")V").equals(method.desc)) {
                continue;
            }
            InsnList inject = new InsnList();
            inject.add(new VarInsnNode(Opcodes.ALOAD, 0));
            inject.add(new FieldInsnNode(Opcodes.GETFIELD, OBSERVER, "a",
                    "L" + FRAGMENT + ";"));
            inject.add(new VarInsnNode(Opcodes.ALOAD, 1));
            inject.add(new MethodInsnNode(Opcodes.INVOKESTATIC, PIN, "applyOrder",
                    "(" + FRAGMENT_DESC + LIST_DESC + ")V", false));
            method.instructions.insert(inject);
            method.maxStack = Math.max(method.maxStack, 2);
            patched = true;
            break;
        }
        if (!patched) {
            throw new IllegalStateException("ProjectFragment$b.a(List) not found");
        }
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }

    /** First real instruction after {@code insn}, skipping labels/line numbers/frames. */
    private static AbstractInsnNode nextReal(AbstractInsnNode insn) {
        AbstractInsnNode next = insn.getNext();
        while (next != null && next.getOpcode() < 0) {
            next = next.getNext();
        }
        return next;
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
