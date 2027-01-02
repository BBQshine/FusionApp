import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TryCatchBlockNode;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Enumeration;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/**
 * Guard Glide's memory cache against bitmaps that were recycled outside Glide.
 *
 * <p>The preview engine shares bitmaps with the Lua runtime; when Lua GC runs
 * before the Activity's Glide requests are cleared (or a cached bitmap is
 * recycled by other legacy code), {@code RequestManager.onDestroy ->
 * SingleRequest.clear -> EngineResource.release -> Engine.onResourceReleased ->
 * LruResourceCache.put} asks {@code Util.getBitmapByteSize} for the size of an
 * already recycled bitmap and throws:
 * {@code IllegalStateException: Cannot obtain size for recycled Bitmap}.
 * That crashes the Activity in onDestroy.</p>
 *
 * <p>Patch {@code LruResourceCache.put(Key, Resource)} to swallow that failure
 * and return null: the recycled resource is simply not stored in the memory
 * cache (LruCache.put computes the size before mutating its map, so no stale
 * entry is left behind).</p>
 */
public final class PatchGlideRecycledCache {

    private static final String TARGET =
            "com/bumptech/glide/load/engine/cache/LruResourceCache.class";

    private PatchGlideRecycledCache() {
    }

    public static void main(String[] args) throws Exception {
        if (args.length != 2) {
            System.err.println("usage: PatchGlideRecycledCache <in.jar> <out.jar>");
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
            throw new IllegalStateException("LruResourceCache not found or duplicated");
        }
        System.out.println("patched Glide LruResourceCache.put for recycled bitmaps");
    }

    private static byte[] patch(InputStream in) throws Exception {
        ClassNode node = new ClassNode();
        new ClassReader(in).accept(node, 0);
        int patched = 0;
        for (MethodNode method : node.methods) {
            if ("put".equals(method.name)
                    && "(Lcom/bumptech/glide/load/Key;Lcom/bumptech/glide/load/engine/Resource;)"
                    .concat("Lcom/bumptech/glide/load/engine/Resource;").equals(method.desc)) {
                replacePut(method);
                patched++;
            }
        }
        if (patched != 1) {
            throw new IllegalStateException("LruResourceCache.put not found");
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        return writer.toByteArray();
    }

    /**
     * Replaces the body with:
     * <pre>
     * try {
     *     return super.put(key, resource);
     * } catch (RuntimeException ignored) {
     *     return null;
     * }
     * </pre>
     * The class file targets Java 6 (major 50), so stack map frames are not
     * required for the handler.
     */
    private static void replacePut(MethodNode method) {
        LabelNode start = new LabelNode();
        LabelNode end = new LabelNode();
        LabelNode handler = new LabelNode();
        InsnList code = new InsnList();
        code.add(start);
        code.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 0));
        code.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 1));
        code.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 2));
        code.add(new org.objectweb.asm.tree.MethodInsnNode(Opcodes.INVOKESPECIAL,
                "com/bumptech/glide/util/LruCache", "put",
                "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;", false));
        code.add(end);
        code.add(new org.objectweb.asm.tree.TypeInsnNode(Opcodes.CHECKCAST,
                "com/bumptech/glide/load/engine/Resource"));
        code.add(new org.objectweb.asm.tree.InsnNode(Opcodes.ARETURN));
        code.add(handler);
        code.add(new org.objectweb.asm.tree.InsnNode(Opcodes.POP));
        code.add(new org.objectweb.asm.tree.InsnNode(Opcodes.ACONST_NULL));
        code.add(new org.objectweb.asm.tree.InsnNode(Opcodes.ARETURN));

        method.instructions.clear();
        method.tryCatchBlocks.clear();
        method.localVariables = null;
        method.instructions.add(code);
        method.tryCatchBlocks.add(new TryCatchBlockNode(start, end, handler,
                "java/lang/RuntimeException"));
        method.maxStack = 3;
        method.maxLocals = 3;
    }

    private static byte[] readAll(InputStream in) throws Exception {
        try (InputStream stream = in) {
            return stream.readAllBytes();
        }
    }
}
