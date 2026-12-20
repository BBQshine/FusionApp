import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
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
 * Hardens the compiled page-properties fragment net.fusionapp.editor.ui.fragment.x.h0
 * against a null ViewConfig during FragmentManager/task restoration:
 *
 * 1. h0.G(): before using field o, refresh it from the parent-scoped ViewModel
 *    (preferConfig keeps current if latest is still null).
 * 2. h0.G(): change ViewConfig.getViewPager() to ViewConfigRestoreGuard.safeViewPager(),
 *    which returns a zero-page ViewPagerBean instead of dereferencing null.
 * 3. h0.onViewCreated(): install an observer so if the parent populates the
 *    ViewModel later, h0 rebuilds its top/bottom rows instead of staying empty.
 * 4. j0(ProjectPageInfo) stores the page root/name in Fragment arguments, and
 *    j0.onCreate restores its g field from them before loading ViewConfig. This
 *    fixes the root cause for every child fragment restored after process death
 *    (h0, webco.k, ...), not only the first crashing one.
 */
public final class PatchEditorRestoreGuard {

    private static final String OWNER = "net/fusionapp/editor/ui/fragment/x/h0";
    private static final String HELPER =
            "net/fusionapp/editor/ui/fragment/x/ViewConfigRestoreGuard";
    private static final String VIEW_CONFIG = "net/fusionapp/core/config/ViewConfig";
    private static final String PAGER_BEAN =
            "net/fusionapp/core/config/ViewConfig$ViewPagerBean";
    private static final String VIEWMODEL_C = "net/fusionapp/e/c/c";
    private static final String PAGE_FRAGMENT = "net/fusionapp/editor/ui/fragment/x/j0";
    private static final String PAGE_BRIDGE =
            "net/fusionapp/editor/ui/fragment/x/ProjectPageStateBridge";
    private static final String PAGE_INFO = "net/fusionapp/project/ProjectPageInfo";
    private static final String EDITOR_VM = "net/fusionapp/e/c/a";
    private static final String PROJECT_MODEL = "net/fusionapp/project/g";

    public static void main(String[] args) throws Exception {
        if (args.length != 2) {
            System.err.println("usage: PatchEditorRestoreGuard <in.jar> <out.jar>");
            System.exit(2);
        }
        boolean patched = false;
        boolean pageStatePatched = false;
        boolean editorVmPatched = false;
        try (ZipFile zin = new ZipFile(args[0]);
             ZipOutputStream zout = new ZipOutputStream(Files.newOutputStream(Paths.get(args[1])))) {
            Enumeration<? extends ZipEntry> entries = zin.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                byte[] data;
                if ((OWNER + ".class").equals(entry.getName())) {
                    data = patch(readAll(zin.getInputStream(entry)));
                    patched = true;
                } else if ((PAGE_FRAGMENT + ".class").equals(entry.getName())) {
                    data = patchPageFragment(readAll(zin.getInputStream(entry)));
                    pageStatePatched = true;
                } else if ((EDITOR_VM + ".class").equals(entry.getName())) {
                    data = patchEditorViewModel(readAll(zin.getInputStream(entry)));
                    editorVmPatched = true;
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
        if (!patched) {
            throw new IllegalStateException("h0.class not found in jar");
        }
        if (!pageStatePatched) {
            throw new IllegalStateException("j0.class not found in jar");
        }
        if (!editorVmPatched) {
            throw new IllegalStateException("editor ViewModel a.class not found in jar");
        }
        System.out.println("patched page-properties ViewConfig null restoration guard");
    }

    private static byte[] patch(byte[] original) throws Exception {
        ClassNode node = new ClassNode();
        new ClassReader(original).accept(node, 0);
        boolean guardPatched = false;
        boolean observerPatched = false;
        for (MethodNode method : node.methods) {
            if ("G".equals(method.name) && "()V".equals(method.desc)) {
                if (!containsCall(method, HELPER, "preferConfig")) {
                    InsnList refresh = new InsnList();
                    refresh.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    refresh.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    refresh.add(new FieldInsnNode(Opcodes.GETFIELD, OWNER, "o",
                            "L" + VIEW_CONFIG + ";"));
                    refresh.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    refresh.add(new FieldInsnNode(Opcodes.GETFIELD, OWNER, "e",
                            "L" + VIEWMODEL_C + ";"));
                    refresh.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, VIEWMODEL_C,
                            "b", "()Landroidx/lifecycle/MutableLiveData;", false));
                    refresh.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL,
                            "androidx/lifecycle/LiveData", "getValue",
                            "()Ljava/lang/Object;", false));
                    refresh.add(new TypeInsnNode(Opcodes.CHECKCAST, VIEW_CONFIG));
                    refresh.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER,
                            "preferConfig",
                            "(L" + VIEW_CONFIG + ";L" + VIEW_CONFIG + ";)L" + VIEW_CONFIG + ";",
                            false));
                    refresh.add(new FieldInsnNode(Opcodes.PUTFIELD, OWNER, "o",
                            "L" + VIEW_CONFIG + ";"));
                    method.instructions.insert(refresh);
                }
                int replaced = 0;
                for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null;
                     insn = insn.getNext()) {
                    if (!(insn instanceof MethodInsnNode)) {
                        continue;
                    }
                    MethodInsnNode call = (MethodInsnNode) insn;
                    if (VIEW_CONFIG.equals(call.owner) && "getViewPager".equals(call.name)
                            && ("()L" + PAGER_BEAN + ";").equals(call.desc)) {
                        method.instructions.set(insn, new MethodInsnNode(Opcodes.INVOKESTATIC,
                                HELPER, "safeViewPager",
                                "(L" + VIEW_CONFIG + ";)L" + PAGER_BEAN + ";", false));
                        replaced++;
                    }
                }
                if (replaced != 1) {
                    throw new IllegalStateException("h0.G getViewPager call count=" + replaced);
                }
                guardPatched = true;
            } else if ("onViewCreated".equals(method.name)
                    && "(Landroid/view/View;Landroid/os/Bundle;)V".equals(method.desc)) {
                if (!containsCall(method, HELPER, "observeWhenReady")) {
                    AbstractInsnNode returnNode = null;
                    for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null;
                         insn = insn.getNext()) {
                        if (insn.getOpcode() == Opcodes.RETURN) {
                            returnNode = insn;
                        }
                    }
                    if (returnNode == null) {
                        throw new IllegalStateException("h0.onViewCreated has no RETURN");
                    }
                    InsnList observe = new InsnList();
                    observe.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    observe.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER,
                            "observeWhenReady", "(L" + OWNER + ";)V", false));
                    method.instructions.insertBefore(returnNode, observe);
                }
                observerPatched = true;
            }
        }
        if (!guardPatched || !observerPatched) {
            throw new IllegalStateException("h0 methods missing: G=" + guardPatched
                    + ", onViewCreated=" + observerPatched);
        }
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static boolean containsCall(MethodNode method, String owner, String name) {
        for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null;
             insn = insn.getNext()) {
            if (insn instanceof MethodInsnNode) {
                MethodInsnNode call = (MethodInsnNode) insn;
                if (owner.equals(call.owner) && name.equals(call.name)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * j0's g field (ProjectPageInfo) is a normal field, not arguments/saved
     * state. Persist its two string components for future process restores.
     */
    private static byte[] patchPageFragment(byte[] original) throws Exception {
        ClassNode node = new ClassNode();
        new ClassReader(original).accept(node, 0);
        boolean constructorPatched = false;
        boolean setArgumentsExists = false;
        boolean titlePatched = false;
        boolean subtitlePatched = false;
        for (MethodNode method : node.methods) {
            if ("<init>".equals(method.name)
                    && ("(L" + PAGE_INFO + ";)V").equals(method.desc)) {
                if (!containsCall(method, PAGE_BRIDGE, "install")) {
                    AbstractInsnNode returnNode = lastReturn(method);
                    InsnList code = new InsnList();
                    code.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    code.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    code.add(new FieldInsnNode(Opcodes.GETFIELD, PAGE_FRAGMENT, "g",
                            "L" + PAGE_INFO + ";"));
                    code.add(new MethodInsnNode(Opcodes.INVOKESTATIC, PAGE_BRIDGE,
                            "install", "(L" + PAGE_FRAGMENT + ";L" + PAGE_INFO + ";)V",
                            false));
                    method.instructions.insertBefore(returnNode, code);
                }
                constructorPatched = true;
            } else if ("setArguments".equals(method.name)
                    && "(Landroid/os/Bundle;)V".equals(method.desc)) {
                setArgumentsExists = true;
            } else if ("onCreate".equals(method.name)
                    && "(Landroid/os/Bundle;)V".equals(method.desc)) {
                if (!containsCall(method, PAGE_BRIDGE, "setTitleIfPresent")) {
                    int replaced = 0;
                    for (AbstractInsnNode insn = method.instructions.getFirst();
                         insn != null; ) {
                        AbstractInsnNode next = insn.getNext();
                        if (insn instanceof MethodInsnNode) {
                            MethodInsnNode call = (MethodInsnNode) insn;
                            if ("androidx/appcompat/app/ActionBar".equals(call.owner)
                                    && "setTitle".equals(call.name)
                                    && "(Ljava/lang/CharSequence;)V".equals(call.desc)) {
                                method.instructions.set(insn,
                                        new MethodInsnNode(Opcodes.INVOKESTATIC, PAGE_BRIDGE,
                                                "setTitleIfPresent",
                                                "(Landroidx/appcompat/app/ActionBar;"
                                                        + "Ljava/lang/CharSequence;)V",
                                                false));
                                replaced++;
                            }
                        }
                        insn = next;
                    }
                    if (replaced != 1) {
                        throw new IllegalStateException("j0.onCreate setTitle count=" + replaced);
                    }
                }
                titlePatched = true;
            } else if ("onViewCreated".equals(method.name)
                    && "(Landroid/view/View;Landroid/os/Bundle;)V".equals(method.desc)) {
                if (!containsCall(method, PAGE_BRIDGE, "setSubtitleAndApplyTitle")) {
                    int replaced = 0;
                    for (AbstractInsnNode insn = method.instructions.getFirst();
                         insn != null; insn = insn.getNext()) {
                        if (insn instanceof MethodInsnNode) {
                            MethodInsnNode call = (MethodInsnNode) insn;
                            if ("androidx/appcompat/app/ActionBar".equals(call.owner)
                                    && "setSubtitle".equals(call.name)
                                    && "(Ljava/lang/CharSequence;)V".equals(call.desc)) {
                                method.instructions.set(insn,
                                        new MethodInsnNode(Opcodes.INVOKESTATIC, PAGE_BRIDGE,
                                                "setSubtitleAndApplyTitle",
                                                "(Landroidx/appcompat/app/ActionBar;"
                                                        + "Ljava/lang/CharSequence;)V",
                                                false));
                                replaced++;
                            }
                        }
                    }
                    if (replaced != 1) {
                        throw new IllegalStateException("j0.onViewCreated setSubtitle count="
                                + replaced);
                    }
                }
                subtitlePatched = true;
            }
        }
        if (!constructorPatched) {
            throw new IllegalStateException("j0 ProjectPageInfo constructor missing");
        }
        if (!setArgumentsExists) {
            /*
             * FragmentStateManager restores saved arguments by calling the
             * virtual setArguments(Bundle) after using the no-arg constructor.
             * Override it to recover g from our persisted page root/name.
             *
             * We add a fresh simple method rather than editing existing
             * non-constructor methods in this legacy (major 50, no
             * StackMapTable) class: D8 9.2 crashes with an internal AIOOBE
             * when such a method has extra instructions, while a new override
             * (and the patched constructor) dex successfully.
             */
            MethodNode setArguments = new MethodNode(Opcodes.ACC_PUBLIC,
                    "setArguments", "(Landroid/os/Bundle;)V", null, null);
            setArguments.maxStack = 3;
            setArguments.maxLocals = 2;
            setArguments.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            setArguments.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
            setArguments.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL,
                    "androidx/fragment/app/Fragment", "setArguments",
                    "(Landroid/os/Bundle;)V", false));
            setArguments.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            setArguments.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            setArguments.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            setArguments.instructions.add(new FieldInsnNode(Opcodes.GETFIELD, PAGE_FRAGMENT,
                    "g", "L" + PAGE_INFO + ";"));
            setArguments.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, PAGE_BRIDGE,
                    "restore",
                    "(L" + PAGE_FRAGMENT + ";L" + PAGE_INFO + ";)L" + PAGE_INFO + ";",
                    false));
            setArguments.instructions.add(new FieldInsnNode(Opcodes.PUTFIELD, PAGE_FRAGMENT,
                    "g", "L" + PAGE_INFO + ";"));
            setArguments.instructions.add(new org.objectweb.asm.tree.InsnNode(Opcodes.RETURN));
            node.methods.add(setArguments);
        }
        if (!titlePatched) {
            throw new IllegalStateException("j0.onCreate title hook point missing");
        }
        if (!subtitlePatched) {
            throw new IllegalStateException("j0.onViewCreated subtitle hook point missing");
        }
        /*
         * Keep j0's original declared max_stack/max_locals. The inserted code
         * fits in the original maxima, and ASM's COMPUTE_MAXS lowering the
         * legacy class's conservative stack value makes D8 9.2 internal
         * verifier crash (ArrayIndexOutOfBoundsException).
         */
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static AbstractInsnNode lastReturn(MethodNode method) {
        AbstractInsnNode returnNode = null;
        for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null;
             insn = insn.getNext()) {
            if (insn.getOpcode() == Opcodes.RETURN) {
                returnNode = insn;
            }
        }
        if (returnNode == null) {
            throw new IllegalStateException(method.name + " has no RETURN");
        }
        return returnNode;
    }

    /**
     * Seed net.fusionapp.e.c.a.c (LiveData<project.g>) in its constructor when
     * a process-death restore set a pending root. This lets restored j0.onCreate
     * read r() while FragmentActivity.onCreate is still inside super.onCreate,
     * before EditorActivity's own body has loaded the model. The same ViewModel
     * instance is reused by EditorActivity afterwards.
     */
    private static byte[] patchEditorViewModel(byte[] original) throws Exception {
        ClassNode node = new ClassNode();
        new ClassReader(original).accept(node, 0);
        boolean patched = false;
        for (MethodNode method : node.methods) {
            if (!"<init>".equals(method.name) || !"()V".equals(method.desc)) {
                continue;
            }
            if (!containsCall(method, PAGE_BRIDGE, "takePendingProject")) {
                InsnList code = new InsnList();
                code.add(new VarInsnNode(Opcodes.ALOAD, 0));
                // a.c() returns field d (LiveData<project.g>); field c is the
                // selected source path string. c() and d() swap the field names.
                code.add(new FieldInsnNode(Opcodes.GETFIELD, EDITOR_VM, "d",
                        "Landroidx/lifecycle/MutableLiveData;"));
                code.add(new MethodInsnNode(Opcodes.INVOKESTATIC, PAGE_BRIDGE,
                        "takePendingProject", "()L" + PROJECT_MODEL + ";", false));
                code.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL,
                        "androidx/lifecycle/MutableLiveData", "setValue",
                        "(Ljava/lang/Object;)V", false));
                method.instructions.insertBefore(lastReturn(method), code);
            }
            patched = true;
        }
        if (!patched) {
            throw new IllegalStateException("editor ViewModel constructor missing");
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
