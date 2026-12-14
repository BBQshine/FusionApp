import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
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
 * Makes FusionUiCoreManger.getFragment() safe when the page adapter is not the engine's own
 * {@code net.fusionapp.core.ui.adapter.c} (for example a Lua project using BasePagerAdapter).
 *
 * <p>The original implementation directly casts ViewPager.getAdapter() to adapter.c and returns
 * the item as an IFusionPage. Lua projects that set a plain BasePagerAdapter make the cast throw
 * ClassCastException as soon as onKeyDown() asks for the current fragment. Return null instead of
 * casting a foreign adapter or an out-of-range index; callers already null-check the result.</p>
 */
public final class PatchFusionUiCoreManager {

    private static final String TARGET =
            "net/fusionapp/core/ui/FusionUiCoreManger.class";
    private static final String OWNER = "net/fusionapp/core/ui/FusionUiCoreManger";
    private static final String METHOD = "getFragment";
    private static final String DESC =
            "(I)Lnet/fusionapp/core/ui/fragment/IFusionPage;";
    private static final String PAGER_ADAPTER =
            "androidx/viewpager/widget/PagerAdapter";
    private static final String ENGINE_ADAPTER =
            "net/fusionapp/core/ui/adapter/c";

    public static void main(String[] args) throws Exception {
        if (args.length != 2) {
            System.err.println("usage: PatchFusionUiCoreManager <in.jar> <out.jar>");
            System.exit(2);
        }
        int patchedClasses = 0;
        try (ZipFile zin = new ZipFile(args[0]);
             ZipOutputStream zout = new ZipOutputStream(Files.newOutputStream(Paths.get(args[1])))) {
            Enumeration<? extends ZipEntry> entries = zin.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                byte[] data;
                if (TARGET.equals(entry.getName())) {
                    data = patch(zin.getInputStream(entry));
                    patchedClasses++;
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
        if (patchedClasses == 0) {
            throw new IllegalStateException("target class not found: " + TARGET);
        }
        System.out.println("patched classes: " + patchedClasses);
    }

    private static byte[] patch(InputStream in) throws Exception {
        ClassNode node = new ClassNode();
        new ClassReader(in).accept(node, 0);
        boolean patched = false;
        for (MethodNode method : node.methods) {
            if (!METHOD.equals(method.name) || !DESC.equals(method.desc)) {
                continue;
            }
            LabelNode nullReturn = new LabelNode();

            InsnList code = new InsnList();
            code.add(new VarInsnNode(Opcodes.ALOAD, 0));
            code.add(new FieldInsnNode(Opcodes.GETFIELD, OWNER, "i",
                    "Lnet/fusionapp/core/ui/view/ExtendViewPager;"));
            code.add(new JumpInsnNode(Opcodes.IFNULL, nullReturn));
            code.add(new VarInsnNode(Opcodes.ALOAD, 0));
            code.add(new FieldInsnNode(Opcodes.GETFIELD, OWNER, "i",
                    "Lnet/fusionapp/core/ui/view/ExtendViewPager;"));
            code.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL,
                    "androidx/viewpager/widget/ViewPager", "getAdapter",
                    "()L" + PAGER_ADAPTER + ";", false));
            code.add(new VarInsnNode(Opcodes.ASTORE, 2));
            code.add(new VarInsnNode(Opcodes.ALOAD, 2));
            code.add(new TypeInsnNode(Opcodes.INSTANCEOF, ENGINE_ADAPTER));
            code.add(new JumpInsnNode(Opcodes.IFEQ, nullReturn));
            code.add(new VarInsnNode(Opcodes.ILOAD, 1));
            code.add(new JumpInsnNode(Opcodes.IFLT, nullReturn));
            code.add(new VarInsnNode(Opcodes.ALOAD, 2));
            code.add(new TypeInsnNode(Opcodes.CHECKCAST, ENGINE_ADAPTER));
            code.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, ENGINE_ADAPTER,
                    "getCount", "()I", false));
            code.add(new VarInsnNode(Opcodes.ILOAD, 1));
            code.add(new JumpInsnNode(Opcodes.IF_ICMPLE, nullReturn));
            code.add(new VarInsnNode(Opcodes.ALOAD, 2));
            code.add(new TypeInsnNode(Opcodes.CHECKCAST, ENGINE_ADAPTER));
            code.add(new VarInsnNode(Opcodes.ILOAD, 1));
            code.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, ENGINE_ADAPTER,
                    "getItem", "(I)Landroidx/fragment/app/Fragment;", false));
            code.add(new VarInsnNode(Opcodes.ASTORE, 3));
            code.add(new VarInsnNode(Opcodes.ALOAD, 3));
            code.add(new TypeInsnNode(Opcodes.INSTANCEOF,
                    "net/fusionapp/core/ui/fragment/IFusionPage"));
            code.add(new JumpInsnNode(Opcodes.IFEQ, nullReturn));
            code.add(new VarInsnNode(Opcodes.ALOAD, 3));
            code.add(new TypeInsnNode(Opcodes.CHECKCAST,
                    "net/fusionapp/core/ui/fragment/IFusionPage"));
            code.add(new InsnNode(Opcodes.ARETURN));

            code.add(nullReturn);
            code.add(new InsnNode(Opcodes.ACONST_NULL));
            code.add(new InsnNode(Opcodes.ARETURN));

            method.instructions = code;
            method.tryCatchBlocks.clear();
            method.maxStack = 3;
            method.maxLocals = 4;
            patched = true;
            break;
        }
        if (!patched) {
            throw new IllegalStateException("method not found: " + TARGET + " " + METHOD + DESC);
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
