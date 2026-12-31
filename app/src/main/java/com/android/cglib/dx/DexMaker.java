package com.android.cglib.dx;

import com.android.cglib.dx.dex.DexOptions;
import com.android.cglib.dx.dex.code.DalvCode;
import com.android.cglib.dx.dex.code.RopTranslator;
import com.android.cglib.dx.dex.file.ClassDefItem;
import com.android.cglib.dx.dex.file.DexFile;
import com.android.cglib.dx.dex.file.EncodedField;
import com.android.cglib.dx.dex.file.EncodedMethod;
import com.android.cglib.dx.rop.code.RopMethod;
import com.android.cglib.dx.rop.cst.CstString;
import com.android.cglib.dx.rop.type.StdTypeList;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;

/**
 * cglib DexMaker restored from fusionapp-libs.jar (formerly
 * com.android.cglib.dx.DexMaker and its nested declarations).
 *
 * <p>The generated jar is marked read-only before DexClassLoader is created;
 * that is the former PatchCglibDexReadOnlyJar behavior. The old synthetic
 * access$ methods of TypeDeclaration are omitted because the nested classes
 * can access each other's private members directly in Java source.</p>
 */
public final class DexMaker {

    private final Map<TypeId<?>, TypeDeclaration> types = new LinkedHashMap<>();

    private ClassLoader generateClassLoader(File jar, File dexCache,
                                            ClassLoader parent) {
        jar.setReadOnly();
        try {
            return (ClassLoader) Class.forName("dalvik.system.DexClassLoader")
                    .getConstructor(String.class, String.class, String.class,
                            ClassLoader.class)
                    .newInstance(jar.getPath(), dexCache.getAbsolutePath(),
                            null, parent);
        } catch (IllegalAccessException error) {
            throw new AssertionError();
        } catch (NoSuchMethodException error) {
            throw new AssertionError();
        } catch (InstantiationException error) {
            throw new AssertionError();
        } catch (InvocationTargetException error) {
            throw new RuntimeException(error.getCause());
        } catch (ClassNotFoundException error) {
            throw new UnsupportedOperationException("load() requires a Dalvik VM", error);
        }
    }

    private String generateFileName() {
        Set<TypeId<?>> typeSet = this.types.keySet();
        int count = typeSet.size();
        int[] hashes = new int[count];
        int index = 0;
        for (TypeId<?> typeId : typeSet) {
            TypeDeclaration declaration = getTypeDeclaration(typeId);
            Set<MethodId> methods = declaration.methods.keySet();
            if (declaration.supertype == null) {
                continue;
            }
            hashes[index++] = declaration.supertype.hashCode() * 31 + methods.hashCode();
        }
        Arrays.sort(hashes);
        int hash = 1;
        for (int value : hashes) {
            hash = hash * 31 + value;
        }
        return "Generated_" + hash + ".jar";
    }

    private TypeDeclaration getTypeDeclaration(TypeId<?> typeId) {
        TypeDeclaration declaration = this.types.get(typeId);
        if (declaration == null) {
            declaration = new TypeDeclaration(typeId);
            this.types.put(typeId, declaration);
        }
        return declaration;
    }

    public Code declare(MethodId<?, ?> method, int flags) {
        TypeDeclaration declaration = getTypeDeclaration(method.declaringType);
        if (declaration.methods.containsKey(method)) {
            throw new IllegalStateException("already declared: " + method);
        }
        if ((flags & 0xFFFFFFC0) != 0) {
            throw new IllegalArgumentException(
                    "Unexpected flag: " + Integer.toHexString(flags));
        }
        int adjusted = flags;
        if ((flags & 0x20) != 0) {
            adjusted = (flags & 0xFFFFFFDF) | 0x20000;
        }
        if (method.isConstructor()) {
            adjusted |= 0x10000;
        }
        MethodDeclaration methodDeclaration = new MethodDeclaration(method, adjusted);
        declaration.methods.put(method, methodDeclaration);
        return methodDeclaration.code;
    }

    public void declare(FieldId<?, ?> field, int flags, Object staticValue) {
        TypeDeclaration declaration = getTypeDeclaration(field.declaringType);
        if (declaration.fields.containsKey(field)) {
            throw new IllegalStateException("already declared: " + field);
        }
        if ((flags & 0xFFFFFF20) != 0) {
            throw new IllegalArgumentException(
                    "Unexpected flag: " + Integer.toHexString(flags));
        }
        if ((flags & 8) == 0 && staticValue != null) {
            throw new IllegalArgumentException(
                    "staticValue is non-null, but field is not static");
        }
        declaration.fields.put(field,
                new FieldDeclaration(field, flags, staticValue));
    }

    public void declare(TypeId<?> type, String sourceFile, int flags,
                        TypeId<?> supertype, TypeId<?>... interfaces) {
        TypeDeclaration declaration = getTypeDeclaration(type);
        if ((flags & 0xFFFFFBEE) != 0) {
            throw new IllegalArgumentException(
                    "Unexpected flag: " + Integer.toHexString(flags));
        }
        if (declaration.declared) {
            throw new IllegalStateException("already declared: " + type);
        }
        declaration.declared = true;
        declaration.flags = flags;
        declaration.supertype = supertype;
        declaration.sourceFile = sourceFile;
        declaration.interfaces = new TypeList(interfaces);
    }

    public byte[] generate() {
        DexOptions options = new DexOptions();
        options.targetApiLevel = 13;
        DexFile dexFile = new DexFile(options);
        for (TypeDeclaration declaration : this.types.values()) {
            dexFile.add(declaration.toClassDefItem());
        }
        try {
            return dexFile.toDex(null, false);
        } catch (Exception error) {
            if (error instanceof RuntimeException) {
                throw (RuntimeException) error;
            }
            throw new RuntimeException(error);
        }
    }

    public ClassLoader generateAndLoad(ClassLoader parent, File dexCache)
            throws IOException {
        File cacheDir = dexCache;
        if (cacheDir == null) {
            String cachePath = System.getProperty("dexmaker.dexcache");
            if (cachePath != null) {
                cacheDir = new File(cachePath);
            } else {
                cacheDir = new AppDataDirGuesser().guess();
                if (cacheDir == null) {
                    throw new IllegalArgumentException(
                            "dexcache == null (and no default could be found; "
                                    + "consider setting the 'dexmaker.dexcache' system property)");
                }
            }
        }
        File jar = new File(cacheDir, generateFileName());
        if (jar.exists()) {
            return generateClassLoader(jar, cacheDir, parent);
        }
        byte[] dex = generate();
        jar.createNewFile();
        JarOutputStream output = new JarOutputStream(new FileOutputStream(jar));
        JarEntry entry = new JarEntry("classes.dex");
        entry.setSize(dex.length);
        output.putNextEntry(entry);
        output.write(dex);
        output.closeEntry();
        output.close();
        return generateClassLoader(jar, cacheDir, parent);
    }

    static class FieldDeclaration {
        private final int accessFlags;
        final FieldId<?, ?> fieldId;
        private final Object staticValue;

        FieldDeclaration(FieldId<?, ?> fieldId, int accessFlags, Object staticValue) {
            if ((accessFlags & 8) == 0 && staticValue != null) {
                throw new IllegalArgumentException(
                        "instance fields may not have a value");
            }
            this.fieldId = fieldId;
            this.accessFlags = accessFlags;
            this.staticValue = staticValue;
        }

        public boolean isStatic() {
            return (this.accessFlags & 8) != 0;
        }

        EncodedField toEncodedField() {
            return new EncodedField(this.fieldId.constant, this.accessFlags);
        }
    }

    static class MethodDeclaration {
        private final Code code;
        private final int flags;
        final MethodId<?, ?> method;

        public MethodDeclaration(MethodId<?, ?> method, int flags) {
            this.method = method;
            this.flags = flags;
            this.code = new Code(this);
        }

        boolean isDirect() {
            return (this.flags & 0x1000A) != 0;
        }

        boolean isStatic() {
            return (this.flags & 8) != 0;
        }

        EncodedMethod toEncodedMethod(DexOptions options) {
            DalvCode code = RopTranslator.translate(
                    new RopMethod(this.code.toBasicBlocks(), 0), 1, null,
                    this.code.paramSize(), options);
            return new EncodedMethod(this.method.constant, this.flags, code,
                    StdTypeList.EMPTY);
        }
    }

    private static class TypeDeclaration {
        private boolean declared;
        private final Map<FieldId, FieldDeclaration> fields = new LinkedHashMap<>();
        private int flags;
        private TypeList interfaces;
        private final Map<MethodId, MethodDeclaration> methods = new LinkedHashMap<>();
        private String sourceFile;
        private TypeId<?> supertype;
        private final TypeId<?> type;

        TypeDeclaration(TypeId<?> type) {
            this.type = type;
        }

        ClassDefItem toClassDefItem() {
            if (!this.declared) {
                throw new IllegalStateException("Undeclared type " + this.type
                        + " declares members: " + this.fields.keySet()
                        + " " + this.methods.keySet());
            }
            DexOptions options = new DexOptions();
            options.targetApiLevel = 13;
            ClassDefItem item = new ClassDefItem(this.type.constant, this.flags,
                    this.supertype.constant, this.interfaces.ropTypes,
                    new CstString(this.sourceFile));
            for (MethodDeclaration method : this.methods.values()) {
                EncodedMethod encoded = method.toEncodedMethod(options);
                if (method.isDirect()) {
                    item.addDirectMethod(encoded);
                } else {
                    item.addVirtualMethod(encoded);
                }
            }
            for (FieldDeclaration field : this.fields.values()) {
                EncodedField encoded = field.toEncodedField();
                if (field.isStatic()) {
                    item.addStaticField(encoded,
                            Constants.getConstant(field.staticValue));
                } else {
                    item.addInstanceField(encoded);
                }
            }
            return item;
        }
    }
}
