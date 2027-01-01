import com.android.tools.smali.dexlib2.DexFileFactory;
import com.android.tools.smali.dexlib2.Opcodes;
import com.android.tools.smali.dexlib2.dexbacked.DexBackedDexFile;
import com.android.tools.smali.dexlib2.iface.ClassDef;
import com.android.tools.smali.dexlib2.iface.ExceptionHandler;
import com.android.tools.smali.dexlib2.iface.MethodImplementation;
import com.android.tools.smali.dexlib2.iface.instruction.Instruction;
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction;
import com.android.tools.smali.dexlib2.iface.reference.FieldReference;
import com.android.tools.smali.dexlib2.iface.reference.MethodReference;
import com.android.tools.smali.dexlib2.iface.reference.Reference;
import com.android.tools.smali.dexlib2.iface.reference.TypeReference;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/** Reports type references inside DEX files that are not defined by those DEX files. */
public final class FindMissingTemplateClasses {
    private static final String[] FRAMEWORK_PREFIXES = {
        "Landroid/", "Ljava/", "Ljavax/", "Ldalvik/", "Lorg/xmlpull/",
        "Lorg/w3c/", "Lorg/xml/", "Lorg/json/", "Lorg/apache/", "Lsun/",
        "Llibcore/", "Lorg/xml/", "Ljunit/", "Lorg/junit/", "Lorg/hamcrest/",
        "Landroidx/annotation/experimental/", "Ljava8/"
    };

    public static void main(String[] args) throws Exception {
        if (args.length < 1) {
            System.err.println("usage: FindMissingTemplateClasses <dex-or-dir>...");
            System.exit(2);
        }
        List<File> dexFiles = new ArrayList<>();
        for (String arg : args) {
            collect(new File(arg), dexFiles);
        }
        Collections.sort(dexFiles, (a, b) -> a.getPath().compareTo(b.getPath()));
        List<DexBackedDexFile> dexes = new ArrayList<>();
        Set<String> defined = new HashSet<>();
        for (File dexFile : dexFiles) {
            DexBackedDexFile dex = DexFileFactory.loadDexFile(dexFile, Opcodes.forDexVersion(35));
            dexes.add(dex);
            for (ClassDef classDef : dex.getClasses()) {
                defined.add(classDef.getType());
            }
            System.out.println("loaded " + dexFile.getName() + ": " + dex.getClasses().size() + " classes");
        }
        Map<String, Set<String>> missing = new TreeMap<>();
        for (DexBackedDexFile dex : dexes) {
            for (ClassDef classDef : dex.getClasses()) {
                Set<String> refs = new HashSet<>();
                add(refs, classDef.getSuperclass());
                refs.addAll(classDef.getInterfaces());
                for (com.android.tools.smali.dexlib2.iface.Field field : classDef.getFields()) {
                    add(refs, field.getType());
                }
                for (com.android.tools.smali.dexlib2.iface.Method method : classDef.getMethods()) {
                    add(refs, method.getReturnType());
                    for (CharSequence p : method.getParameterTypes()) {
                        add(refs, p.toString());
                    }
                    MethodImplementation impl = method.getImplementation();
                    if (impl == null) continue;
                    for (com.android.tools.smali.dexlib2.iface.TryBlock<
                            ? extends ExceptionHandler> tryBlock : impl.getTryBlocks()) {
                        for (ExceptionHandler handler : tryBlock.getExceptionHandlers()) {
                            add(refs, handler.getExceptionType());
                        }
                    }
                    for (Instruction insn : impl.getInstructions()) {
                        if (insn instanceof ReferenceInstruction) {
                            Reference reference = ((ReferenceInstruction) insn).getReference();
                            if (reference instanceof TypeReference) {
                                add(refs, ((TypeReference) reference).getType());
                            } else if (reference instanceof MethodReference) {
                                MethodReference m = (MethodReference) reference;
                                add(refs, m.getDefiningClass());
                                for (CharSequence p : m.getParameterTypes()) {
                                    add(refs, p.toString());
                                }
                                add(refs, m.getReturnType());
                            } else if (reference instanceof FieldReference) {
                                FieldReference f = (FieldReference) reference;
                                add(refs, f.getDefiningClass());
                                add(refs, f.getType());
                            }
                        }
                    }
                }
                for (String type : refs) {
                    if (type == null || type.length() < 3 || type.charAt(0) != 'L') continue;
                    if (defined.contains(type) || isFramework(type)) continue;
                    missing.computeIfAbsent(type, k -> new HashSet<>()).add(classDef.getType());
                }
            }
        }
        System.out.println("defined types: " + defined.size());
        System.out.println("missing types: " + missing.size());
        for (Map.Entry<String, Set<String>> entry : missing.entrySet()) {
            List<String> users = new ArrayList<>(entry.getValue());
            Collections.sort(users);
            System.out.println(entry.getKey() + " <- " + (users.size() > 3
                    ? users.subList(0, 3) + " ..." : users));
        }
    }

    private static boolean isFramework(String type) {
        for (String prefix : FRAMEWORK_PREFIXES) {
            if (type.startsWith(prefix)) return true;
        }
        return false;
    }

    private static void add(Set<String> refs, String type) {
        if (type != null) refs.add(type);
    }

    private static void collect(File file, List<File> out) {
        if (file.isDirectory()) {
            File[] children = file.listFiles();
            if (children != null) {
                for (File child : children) collect(child, out);
            }
        } else if (file.isFile() && file.getName().matches("classes\\d*\\.dex")) {
            out.add(file);
        }
    }
}
