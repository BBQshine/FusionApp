import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodNode;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Enumeration;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/**
 * Speed up sora-editor edge auto-scrolling while dragging selection handles.
 *
 * The 0.24.4 class has a broken isSameSign() threshold of 100000.0, so the
 * EdgeScrollRunnable acceleration path never triggers. Lower the threshold and
 * raise the initial edge scroll step from 8dp to 12dp.
 */
public final class PatchSoraEdgeScroll {

    private static final String TARGET =
            "io/github/rosemoe/sora/widget/EditorTouchEventHandler.class";

    public static void main(String[] args) throws Exception {
        if (args.length != 2) {
            System.err.println("usage: PatchSoraEdgeScroll <in.jar> <out.jar>");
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
        if (patched != 1) {
            throw new IllegalStateException("EditorTouchEventHandler not found or duplicated");
        }
        System.out.println("patched EditorTouchEventHandler edge scrolling");
    }

    private static byte[] patch(InputStream in) throws Exception {
        ClassNode node = new ClassNode();
        new ClassReader(in).accept(node, 0);

        int thresholdCount = 0;
        int initialDeltaCount = 0;
        for (MethodNode method : node.methods) {
            if ("isSameSign".equals(method.name) && "(FF)Z".equals(method.desc)) {
                for (AbstractInsnNode insn : method.instructions) {
                    if (insn instanceof LdcInsnNode) {
                        LdcInsnNode ldc = (LdcInsnNode) insn;
                        if (ldc.cst instanceof Double
                                && ((Double) ldc.cst).doubleValue() == 100000.0d) {
                            ldc.cst = Double.valueOf(0.0001d);
                            thresholdCount++;
                        }
                    }
                }
            } else if ("scrollIfReachesEdge".equals(method.name)
                    && "(Landroid/view/MotionEvent;FF)V".equals(method.desc)) {
                for (AbstractInsnNode insn : method.instructions) {
                    if (insn instanceof LdcInsnNode) {
                        LdcInsnNode ldc = (LdcInsnNode) insn;
                        if (ldc.cst instanceof Float
                                && ((Float) ldc.cst).floatValue() == 8.0f) {
                            ldc.cst = Float.valueOf(12.0f);
                            initialDeltaCount++;
                        }
                    }
                }
            }
        }
        if (thresholdCount != 2 || initialDeltaCount != 1) {
            throw new IllegalStateException("unexpected patch points: threshold="
                    + thresholdCount + " initialDelta=" + initialDeltaCount);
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
