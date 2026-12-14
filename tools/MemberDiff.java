import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import java.io.File;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Usage:
 *   MemberDiff members <full.jar> <compiledDir>          -> members declared in jar but absent in recompiled class
 *   MemberDiff refs <full.jar> <compiledDir>             -> kept jar classes referencing members that recompiled classes no longer have
 */
public class MemberDiff {
    static Map<String, ClassNode> mine = new HashMap<>();
    static Set<String> myFields = new HashSet<>();
    static Set<String> myMethods = new HashSet<>();

    public static void main(String[] args) throws Exception {
        String mode = args[0];
        File jarFile = new File(args[1]);
        File dir = new File(args[2]);
        loadMine(dir);
        try (ZipFile zip = new ZipFile(jarFile)) {
            if (mode.equals("members")) {
                for (var e = zip.entries(); e.hasMoreElements(); ) {
                    ZipEntry ze = e.nextElement();
                    if (!ze.getName().endsWith(".class")) continue;
                    ClassNode ref = read(zip, ze);
                    ClassNode own = mine.get(ref.name);
                    if (own == null) continue;
                    printMemberDiff(own, ref);
                }
            } else {
                Map<String, Set<String>> dangling = new HashMap<>();
                for (var e = zip.entries(); e.hasMoreElements(); ) {
                    ZipEntry ze = e.nextElement();
                    if (!ze.getName().endsWith(".class")) continue;
                    ClassNode cn = read(zip, ze);
                    if (mine.containsKey(cn.name)) continue;
                    for (MethodNode mn : cn.methods) {
                        if (mn.instructions == null) continue;
                        for (AbstractInsnNode insn : mn.instructions) {
                            String owner = null, name = null, desc = null;
                            if (insn instanceof MethodInsnNode) {
                                MethodInsnNode mi = (MethodInsnNode) insn;
                                owner = mi.owner; name = mi.name; desc = mi.desc;
                            } else if (insn instanceof FieldInsnNode) {
                                FieldInsnNode fi = (FieldInsnNode) insn;
                                owner = fi.owner; name = fi.name; desc = fi.desc;
                            }
                            if (owner == null || !mine.containsKey(owner)) continue;
                            String key = owner + "." + name + " " + desc;
                            boolean ok = (insn instanceof MethodInsnNode)
                                    ? myMethods.contains(owner + "." + name + desc)
                                    : myFields.contains(owner + "." + name + " " + desc);
                            if (!ok) dangling.computeIfAbsent(owner, k -> new HashSet<>()).add(key);
                        }
                    }
                }
                dangling.entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(en -> {
                    System.out.println("OWNER " + en.getKey());
                    en.getValue().stream().sorted().forEach(k -> System.out.println("  DANGLING " + k));
                });
            }
        }
    }

    static void loadMine(File d) throws Exception {
        File[] fs = d.listFiles();
        if (fs == null) return;
        for (File f : fs) {
            if (f.isDirectory()) { loadMine(f); continue; }
            if (!f.getName().endsWith(".class")) continue;
            ClassNode cn = new ClassNode();
            new ClassReader(Files.readAllBytes(f.toPath())).accept(cn, 0);
            mine.put(cn.name, cn);
            for (FieldNode fn : cn.fields) myFields.add(cn.name + "." + fn.name + " " + fn.desc);
            for (MethodNode mn : cn.methods) myMethods.add(cn.name + "." + mn.name + mn.desc);
        }
    }

    static ClassNode read(ZipFile zip, ZipEntry ze) throws Exception {
        ClassNode cn = new ClassNode();
        try (InputStream in = zip.getInputStream(ze)) {
            new ClassReader(in).accept(cn, ClassReader.SKIP_DEBUG);
        }
        return cn;
    }

    static void printMemberDiff(ClassNode own, ClassNode ref) {
        StringBuilder sb = new StringBuilder();
        Set<String> of = new HashSet<>(), mf = new HashSet<>(), om = new HashSet<>(), mm = new HashSet<>();
        for (FieldNode fn : own.fields) of.add(fn.name + " " + fn.desc);
        for (FieldNode fn : ref.fields) mf.add(fn.name + " " + fn.desc);
        for (MethodNode mn : own.methods) om.add(mn.name + mn.desc);
        for (MethodNode mn : ref.methods) mm.add(mn.name + mn.desc);
        for (String s : mf) if (!of.contains(s)) sb.append("  MISSING-FIELD ").append(s).append('\n');
        for (String s : mm) if (!om.contains(s)) sb.append("  MISSING-METHOD ").append(s).append('\n');
        if (sb.length() > 0) System.out.println("CLASS " + own.name.replace('/', '.') + "\n" + sb);
    }
}
