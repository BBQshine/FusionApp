import com.android.tools.smali.dexlib2.DexFileFactory;
import com.android.tools.smali.dexlib2.Opcodes;
import com.android.tools.smali.dexlib2.dexbacked.DexBackedDexFile;
import com.android.tools.smali.dexlib2.iface.ClassDef;
import com.android.tools.smali.dexlib2.writer.io.FileDataStore;
import com.android.tools.smali.dexlib2.writer.pool.DexPool;

import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Filters the legacy template engine DEX for the T2 Material 3 runtime.
 *
 * <p>A legacy class is dropped when its name is provided by the freshly built
 * template AGP DEX (template module sources / R / new Material/AndroidX
 * closure), or belongs to a library package that the new Material 3 closure
 * replaces. Everything else (FusionApplication, WelcomeActivity, legacy
 * com.androlua helpers, the WebView stack...) is kept.</p>
 */
public final class FilterTemplateEngineDex {
    private static final String[] NEW_CLOSURE_PREFIXES = {
        "com/google/android/material/",
        "androidx/appcompat/",
        "androidx/core/",
        "androidx/activity/",
        "androidx/fragment/",
        "androidx/lifecycle/",
        "androidx/recyclerview/",
        "androidx/cardview/",
        "androidx/coordinatorlayout/",
        "androidx/constraintlayout/",
        "androidx/transition/",
        "androidx/vectordrawable/",
        "androidx/viewpager2/",
        "androidx/viewpager/",
        "androidx/drawerlayout/",
        "androidx/customview/",
        "androidx/interpolator/",
        "androidx/loader/",
        "androidx/savedstate/",
        "androidx/versionedparcelable/",
        "androidx/emoji2/",
        "androidx/cursoradapter/",
        "androidx/dynamicanimation/",
        "androidx/resourceinspection/",
        "androidx/graphics/",
        "androidx/annotation/",
        "androidx/concurrent/",
        "androidx/collection/",
        "androidx/arch/core/",
        "androidx/startup/",
        "androidx/tracing/",
        "androidx/profileinstaller/",
        "kotlinx/coroutines/",
    };
    // androidx.core 1.13 still ships these exact android.support compatibility
    // classes; old android.support.v4.media/multidex classes must stay for
    // retained legacy libraries (media/webkit/etc.).
    private static final String[] NEW_SUPPORT_COMPAT_PREFIXES = {
        "android/support/v4/app/INotificationSideChannel",
        "android/support/v4/app/RemoteActionCompatParcelizer",
        "android/support/v4/graphics/drawable/IconCompatParcelizer",
        "android/support/v4/os/",
    };

    private static String internalName(String type) {
        return type.startsWith("L") && type.endsWith(";")
                ? type.substring(1, type.length() - 1) : type;
    }

    private static boolean closureReplaced(String name) {
        for (String prefix : NEW_CLOSURE_PREFIXES) {
            if (name.startsWith(prefix)) return true;
        }
        for (String prefix : NEW_SUPPORT_COMPAT_PREFIXES) {
            if (name.startsWith(prefix)) return true;
        }
        return false;
    }

    private static Set<String> dexClasses(File file) throws Exception {
        Set<String> names = new HashSet<>();
        DexBackedDexFile dex = DexFileFactory.loadDexFile(file, null);
        for (ClassDef classDef : dex.getClasses()) {
            names.add(internalName(classDef.getType()));
        }
        return names;
    }

    public static void main(String[] args) throws Exception {
        if (args.length != 3) {
            System.err.println("usage: FilterTemplateEngineDex <engine.dex> <agp-dex-dir> "
                    + "<output.dex>");
            System.exit(2);
        }
        File input = new File(args[0]);
        File output = new File(args[2]);
        Set<String> agpClasses = new HashSet<>();
        File[] agpDexFiles = new File(args[1]).listFiles();
        if (agpDexFiles != null) {
            for (File dexFile : agpDexFiles) {
                if (dexFile.isFile() && dexFile.getName().endsWith(".dex")) {
                    agpClasses.addAll(dexClasses(dexFile));
                }
            }
        }
        if (agpClasses.isEmpty()) {
            throw new IllegalStateException("no AGP DEX classes found in " + args[1]);
        }
        DexBackedDexFile dex = DexFileFactory.loadDexFile(input, null);
        DexPool pool = new DexPool(Opcodes.forDexVersion(35));
        int kept = 0;
        int dropped = 0;
        int droppedAgp = 0;
        List<String> droppedSamples = new ArrayList<>();
        for (ClassDef classDef : dex.getClasses()) {
            String name = internalName(classDef.getType());
            boolean byAgp = agpClasses.contains(name);
            if (byAgp || closureReplaced(name)) {
                dropped++;
                if (byAgp) droppedAgp++;
                if (droppedSamples.size() < 30) droppedSamples.add(name);
            } else {
                // Keep the Glide recycled-bitmap guard in sync when the filtered
                // engine DEX is regenerated (see PatchTemplateGlide).
                pool.internClass(PatchTemplateGlide.patchClass(classDef));
                kept++;
            }
        }
        if (output.exists()) {
            //noinspection ResultOfMethodCallIgnored
            output.delete();
        }
        FileDataStore store = new FileDataStore(output);
        try {
            pool.writeTo(store);
        } finally {
            store.close();
        }
        System.out.println("filtered engine classes: kept=" + kept + " dropped=" + dropped
                + " (agp=" + droppedAgp + ", closurePrefix=rest)");
        System.out.println("dropped samples: " + droppedSamples);
    }
}
