import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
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
 * Stops the IDE preview FusionActivity from restoring fragment state that the engine creates
 * dynamically. On any Activity relaunch the saved FragmentStore may not contain those
 * fragments, which throws "No instantiated fragment for (<uuid>)" in FragmentActivity.onCreate.
 * The engine recreates its UI from the Intent anyway, so pass null to super.onCreate like the
 * packaged-app template fix in patch_template_webview.py.
 */
public final class PatchIdeFusionActivityState {

    private static final String TARGET = "net/fusionapp/core/FusionActivity.class";

    public static void main(String[] args) throws Exception {
        if (args.length != 2) {
            System.err.println("usage: PatchIdeFusionActivityState <in.jar> <out.jar>");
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
        boolean foundMethod = false;
        for (MethodNode method : node.methods) {
            if (!"onCreate".equals(method.name) || !"(Landroid/os/Bundle;)V".equals(method.desc)) {
                continue;
            }
            foundMethod = true;
            MethodInsnNode superCall = findSuperOnCreate(method);
            if (superCall == null) {
                throw new IllegalStateException("FusionActivity.onCreate super call not found");
            }
            AbstractInsnNode previous = superCall.getPrevious();
            while (previous != null && previous.getOpcode() < 0) {
                previous = previous.getPrevious();
            }
            if (previous != null && previous.getOpcode() == Opcodes.ACONST_NULL) {
                // Already patched.
                continue;
            }
            if (previous instanceof VarInsnNode
                    && previous.getOpcode() == Opcodes.ALOAD
                    && ((VarInsnNode) previous).var == 1) {
                method.instructions.set(previous, new InsnNode(Opcodes.ACONST_NULL));
            } else {
                throw new IllegalStateException("FusionActivity.onCreate super argument is not savedInstanceState");
            }
        }
        if (!foundMethod) {
            throw new IllegalStateException("FusionActivity.onCreate(Bundle) not found");
        }
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static MethodInsnNode findSuperOnCreate(MethodNode method) {
        MethodInsnNode result = null;
        for (AbstractInsnNode insn : method.instructions) {
            if (insn instanceof MethodInsnNode) {
                MethodInsnNode call = (MethodInsnNode) insn;
                if (call.getOpcode() == Opcodes.INVOKESPECIAL
                        && "onCreate".equals(call.name)
                        && "(Landroid/os/Bundle;)V".equals(call.desc)
                        && call.owner.startsWith("androidx/")) {
                    if (result != null) {
                        throw new IllegalStateException("multiple super.onCreate calls in FusionActivity.onCreate");
                    }
                    result = call;
                }
            }
        }
        return result;
    }

    private static byte[] readAll(InputStream in) throws Exception {
        try (InputStream input = in) {
            return input.readAllBytes();
        }
    }
}
