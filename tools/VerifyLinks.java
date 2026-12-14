import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.*;

import java.io.*;
import java.util.*;
import java.util.zip.*;

/**
 * Verify that every field/method reference whose owner class is defined inside the
 * target jar resolves to an actual member (walking super classes / interfaces).
 * Reference jars (android.jar etc.) are used only for resolution, never scanned.
 */
public class VerifyLinks {

    static Map<String, ClassNode> classes = new HashMap<>();
    static Set<String> program = new HashSet<>();

    public static void main(String[] args) throws Exception {
        File jar = new File(args[0]);
        load(jar, true);
        for (int i = 1; i < args.length; i++) {
            File f = new File(args[i]);
            if (f.exists()) load(f, false);
        }
        System.out.println("program classes: " + program.size() + ", total classes for resolution: " + classes.size());
        Map<String, Set<String>> missing = new TreeMap<>();
        for (String className : program) {
            ClassNode cn = classes.get(className);
            for (MethodNode mn : cn.methods) {
                if (mn.instructions == null) continue;
                for (AbstractInsnNode insn : mn.instructions) {
                    String owner = null, name = null, desc = null, kind = null;
                    if (insn instanceof MethodInsnNode) {
                        MethodInsnNode mi = (MethodInsnNode) insn;
                        owner = mi.owner; name = mi.name; desc = mi.desc; kind = "M";
                    } else if (insn instanceof FieldInsnNode) {
                        FieldInsnNode fi = (FieldInsnNode) insn;
                        owner = fi.owner; name = fi.name; desc = fi.desc; kind = "F";
                    }
                    if (owner == null) continue;
                    if (!classes.containsKey(owner)) continue;
                    boolean ok = kind.equals("M") ? hasMethod(owner, name, desc) : hasField(owner, name, desc);
                    if (!ok) {
                        missing.computeIfAbsent(cn.name, k -> new TreeSet<>())
                                .add((kind.equals("M") ? "METHOD " : "FIELD ") + owner + "." + name + " " + desc);
                    }
                }
            }
        }
        System.out.println("classes with unresolved refs: " + missing.size());
        int n = 0;
        for (var en : missing.entrySet()) {
            System.out.println("CLASS " + en.getKey().replace('/', '.'));
            for (String s : en.getValue()) {
                System.out.println("  MISSING " + s);
                n++;
            }
        }
        System.out.println("total missing refs: " + n);
    }

    static void load(File f, boolean isProgram) throws IOException {
        try (ZipFile zip = new ZipFile(f)) {
            for (var e = zip.entries(); e.hasMoreElements(); ) {
                ZipEntry ze = e.nextElement();
                if (!ze.getName().endsWith(".class")) continue;
                try {
                    ClassReader cr = new ClassReader(zip.getInputStream(ze));
                    ClassNode cn = new ClassNode();
                    cr.accept(cn, ClassReader.SKIP_DEBUG);
                    if (isProgram) {
                        classes.put(cn.name, cn);
                        program.add(cn.name);
                    } else if (!classes.containsKey(cn.name)) {
                        classes.put(cn.name, cn);
                    }
                } catch (Throwable ignored) {
                }
            }
        }
    }

    static boolean hasMethod(String owner, String name, String desc) {
        Set<String> seen = new HashSet<>();
        Deque<String> q = new ArrayDeque<>();
        q.add(owner);
        while (!q.isEmpty()) {
            String c = q.poll();
            if (!seen.add(c)) continue;
            ClassNode cn = classes.get(c);
            if (cn == null) continue;
            for (MethodNode m : cn.methods) {
                if (m.name.equals(name) && m.desc.equals(desc)) return true;
            }
            if (cn.superName != null) q.add(cn.superName);
            if (cn.interfaces != null) q.addAll(cn.interfaces);
        }
        return false;
    }

    static boolean hasField(String owner, String name, String desc) {
        Set<String> seen = new HashSet<>();
        Deque<String> q = new ArrayDeque<>();
        q.add(owner);
        while (!q.isEmpty()) {
            String c = q.poll();
            if (!seen.add(c)) continue;
            ClassNode cn = classes.get(c);
            if (cn == null) continue;
            for (FieldNode f : cn.fields) {
                if (f.name.equals(name) && f.desc.equals(desc)) return true;
            }
            if (cn.superName != null) q.add(cn.superName);
            if (cn.interfaces != null) q.addAll(cn.interfaces);
        }
        return false;
    }
}
