import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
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
 * Makes the About page's "项目地址" item open the project URL directly in the system browser.
 *
 * AboutFragment (a) has an ADD_GROUP branch in h(adapter, view, position). The original branch
 * fetches group data and shows a dialog. Insert the browser call + return at the start of that
 * branch so group downloads/dialogs are bypassed.
 */
public final class PatchAboutProjectUrl {

    private static final String TARGET = "net/fusionapp/ui/fragment/about/a.class";
    private static final String OWNER = "net/fusionapp/ui/fragment/about/a";
    private static final String HELPER = "net/fusionapp/ui/fragment/about/ProjectUrl";
    private static final int OLD_ICON_ID = 0x7f08008c; // ic_baseline_group_add_24
    private static final int NEW_ICON_ID = 0x7f0800d3; // ic_public_24dp

    public static void main(String[] args) throws Exception {
        if (args.length != 2) {
            System.err.println("usage: PatchAboutProjectUrl <in.jar> <out.jar>");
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
        int patched = 0;
        for (MethodNode method : node.methods) {
            if (!"h".equals(method.name)
                    || !method.desc.startsWith("(Lcom/chad/library/a/a/b;Landroid/view/View;I)")) {
                if ("onViewCreated".equals(method.name)
                        && "(Landroid/view/View;Landroid/os/Bundle;)V".equals(method.desc)) {
                    replaceIcon(method);
                }
                continue;
            }
            if (hasHelperCall(method)) {
                patched++;
                continue;
            }
            JumpInsnNode groupBranch = findGroupBranch(method);
            if (groupBranch == null) {
                throw new IllegalStateException("ADD_GROUP branch not found in AboutFragment.h()");
            }
            AbstractInsnNode first = firstRealInstruction(groupBranch.label.getNext());
            if (first == null) {
                throw new IllegalStateException("ADD_GROUP branch has no instructions");
            }
            InsnList code = new InsnList();
            code.add(new VarInsnNode(Opcodes.ALOAD, 0));
            code.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL,
                    "androidx/fragment/app/Fragment", "requireActivity",
                    "()Landroidx/fragment/app/FragmentActivity;", false));
            code.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER, "open",
                    "(Landroid/app/Activity;)V", false));
            code.add(new InsnNode(Opcodes.RETURN));
            // Keep the original frame/label at the branch target: the new code starts after it.
            // The old branch body stays behind the new RETURN as unreachable but verifiable code.
            method.instructions.insertBefore(first, code);
            patched++;
        }
        if (patched == 0) {
            throw new IllegalStateException("AboutFragment.h() patch point not found");
        }
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static void replaceIcon(MethodNode method) {
        boolean foundNew = false;
        for (AbstractInsnNode insn : method.instructions) {
            if (insn instanceof LdcInsnNode) {
                Object value = ((LdcInsnNode) insn).cst;
                if (Integer.valueOf(NEW_ICON_ID).equals(value)) {
                    foundNew = true;
                } else if (Integer.valueOf(OLD_ICON_ID).equals(value)) {
                    ((LdcInsnNode) insn).cst = NEW_ICON_ID;
                    foundNew = true;
                }
            }
        }
        if (!foundNew) {
            throw new IllegalStateException("AboutFragment project icon constant not found");
        }
    }

    private static boolean hasHelperCall(MethodNode method) {
        for (AbstractInsnNode insn : method.instructions) {
            if (insn instanceof MethodInsnNode) {
                MethodInsnNode call = (MethodInsnNode) insn;
                if (HELPER.equals(call.owner) && "open".equals(call.name)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static JumpInsnNode findGroupBranch(MethodNode method) {
        for (AbstractInsnNode insn : method.instructions) {
            if (insn instanceof JumpInsnNode && insn.getOpcode() == Opcodes.IF_ICMPEQ) {
                JumpInsnNode jump = (JumpInsnNode) insn;
                if (blockContainsString(jump.label, "groups")) {
                    return jump;
                }
            }
        }
        return null;
    }

    private static boolean blockContainsString(LabelNode label, String value) {
        int count = 0;
        for (AbstractInsnNode insn = label.getNext();
             insn != null && count < 48;
             insn = insn.getNext(), count++) {
            if (insn instanceof LdcInsnNode && value.equals(((LdcInsnNode) insn).cst)) {
                return true;
            }
            if (insn.getOpcode() == Opcodes.RETURN) {
                break;
            }
        }
        return false;
    }

    private static AbstractInsnNode firstRealInstruction(AbstractInsnNode insn) {
        while (insn != null
                && (insn.getType() == AbstractInsnNode.LABEL
                || insn.getType() == AbstractInsnNode.FRAME
                || insn.getType() == AbstractInsnNode.LINE)) {
            insn = insn.getNext();
        }
        return insn;
    }

    private static byte[] readAll(InputStream in) throws Exception {
        try (InputStream input = in) {
            return input.readAllBytes();
        }
    }
}
