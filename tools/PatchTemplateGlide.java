import com.android.tools.smali.dexlib2.DexFileFactory;
import com.android.tools.smali.dexlib2.Opcode;
import com.android.tools.smali.dexlib2.Opcodes;
import com.android.tools.smali.dexlib2.builder.BuilderInstruction;
import com.android.tools.smali.dexlib2.builder.Label;
import com.android.tools.smali.dexlib2.builder.MutableMethodImplementation;
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction11n;
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction11x;
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction21c;
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction35c;
import com.android.tools.smali.dexlib2.dexbacked.DexBackedDexFile;
import com.android.tools.smali.dexlib2.iface.ClassDef;
import com.android.tools.smali.dexlib2.iface.Method;
import com.android.tools.smali.dexlib2.iface.MethodImplementation;
import com.android.tools.smali.dexlib2.immutable.ImmutableClassDef;
import com.android.tools.smali.dexlib2.immutable.ImmutableMethod;
import com.android.tools.smali.dexlib2.immutable.reference.ImmutableMethodReference;
import com.android.tools.smali.dexlib2.immutable.reference.ImmutableTypeReference;
import com.android.tools.smali.dexlib2.util.ReferenceUtil;
import com.android.tools.smali.dexlib2.writer.io.FileDataStore;
import com.android.tools.smali.dexlib2.writer.pool.DexPool;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * DEX counterpart of {@code tools/PatchGlideRecycledCache.java} for the
 * template engine: the filtered engine DEX keeps the legacy Glide classes, so
 * generated apps hit the same "Cannot obtain size for recycled Bitmap" crash
 * on Activity destroy when the Lua runtime recycled a bitmap that Glide still
 * references.
 *
 * <p>Rewrites {@code LruResourceCache.put(Key, Resource)} to swallow
 * {@code RuntimeException} from {@code LruCache.put} (size lookup on a
 * recycled bitmap happens before any map mutation) and return null.</p>
 *
 * <p>Usage: {@code PatchTemplateGlide <in.dex> <out.dex>} (also called from
 * {@code FilterTemplateEngineDex} when regenerating the filtered DEX).</p>
 */
public final class PatchTemplateGlide {

    public static final String TARGET =
            "Lcom/bumptech/glide/load/engine/cache/LruResourceCache;";

    private static final String PUT_DESC =
            "Lcom/bumptech/glide/load/engine/cache/LruResourceCache;->put("
                    + "Lcom/bumptech/glide/load/Key;Lcom/bumptech/glide/load/engine/Resource;)"
                    + "Lcom/bumptech/glide/load/engine/Resource;";

    private PatchTemplateGlide() {
    }

    public static void main(String[] args) throws Exception {
        if (args.length != 2) {
            System.err.println("usage: PatchTemplateGlide <in.dex> <out.dex>");
            System.exit(2);
        }
        File input = new File(args[0]);
        File output = new File(args[1]);
        DexBackedDexFile dex = DexFileFactory.loadDexFile(input, null);
        DexPool pool = new DexPool(Opcodes.forDexVersion(35));
        int patched = 0;
        int classes = 0;
        for (ClassDef classDef : dex.getClasses()) {
            ClassDef out = patchClass(classDef);
            if (out != classDef) {
                patched++;
            }
            pool.internClass(out);
            classes++;
        }
        if (patched != 1) {
            throw new IllegalStateException("LruResourceCache.put not found in " + input);
        }
        if (output.exists() && !output.delete()) {
            throw new IllegalStateException("cannot replace " + output);
        }
        FileDataStore store = new FileDataStore(output);
        try {
            pool.writeTo(store);
        } finally {
            store.close();
        }
        System.out.println("patched template Glide LruResourceCache.put, classes=" + classes
                + ", output=" + output.length() + " bytes");
    }

    /** Returns a patched copy of LruResourceCache, or the original class. */
    public static ClassDef patchClass(ClassDef classDef) {
        if (!TARGET.equals(classDef.getType())) {
            return classDef;
        }
        boolean found = false;
        List<Method> virtualMethods = new ArrayList<>();
        for (Method method : classDef.getVirtualMethods()) {
            if ("put".equals(method.getName())
                    && PUT_DESC.equals(ReferenceUtil.getMethodDescriptor(method))) {
                virtualMethods.add(patchPut(method));
                found = true;
            } else {
                virtualMethods.add(method);
            }
        }
        if (!found) {
            throw new IllegalStateException("LruResourceCache.put missing in DEX");
        }
        return new ImmutableClassDef(
                classDef.getType(),
                classDef.getAccessFlags(),
                classDef.getSuperclass(),
                classDef.getInterfaces(),
                classDef.getSourceFile(),
                classDef.getAnnotations(),
                classDef.getStaticFields(),
                classDef.getInstanceFields(),
                classDef.getDirectMethods(),
                virtualMethods);
    }

    private static Method patchPut(Method method) {
        MutableMethodImplementation impl = new MutableMethodImplementation(4);
        ImmutableMethodReference superPut = new ImmutableMethodReference(
                "Lcom/bumptech/glide/util/LruCache;",
                "put",
                Arrays.asList("Ljava/lang/Object;", "Ljava/lang/Object;"),
                "Ljava/lang/Object;");
        // v0 = result / exception, v1 = this, v2 = key, v3 = resource
        List<BuilderInstruction> code = new ArrayList<>();
        code.add(new BuilderInstruction35c(Opcode.INVOKE_SUPER, 3, 1, 2, 3, 0, 0, superPut));
        code.add(new BuilderInstruction11x(Opcode.MOVE_RESULT_OBJECT, 0));
        code.add(new BuilderInstruction21c(Opcode.CHECK_CAST, 0,
                new ImmutableTypeReference("Lcom/bumptech/glide/load/engine/Resource;")));
        code.add(new BuilderInstruction11x(Opcode.RETURN_OBJECT, 0));
        code.add(new BuilderInstruction11x(Opcode.MOVE_EXCEPTION, 0));
        code.add(new BuilderInstruction11n(Opcode.CONST_4, 0, 0));
        code.add(new BuilderInstruction11x(Opcode.RETURN_OBJECT, 0));
        for (BuilderInstruction instruction : code) {
            impl.addInstruction(instruction);
        }
        Label start = impl.newLabelForIndex(0);
        Label end = impl.newLabelForIndex(1);
        Label handler = impl.newLabelForIndex(4);
        impl.addCatch("Ljava/lang/RuntimeException;", start, end, handler);
        return new ImmutableMethod(
                method.getDefiningClass(),
                method.getName(),
                method.getParameters(),
                method.getReturnType(),
                method.getAccessFlags(),
                method.getAnnotations(),
                method.getHiddenApiRestrictions(),
                (MethodImplementation) impl);
    }
}
