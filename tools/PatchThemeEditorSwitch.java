import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.Enumeration;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/**
 * Patches the theme editor's switch handler so choosing a theme also makes it
 * the project's active theme (app.json "theme" + in-memory AppConfig).
 */
public final class PatchThemeEditorSwitch {
    private static final String OWNER = "net/fusionapp/editor/ui/fragment/w/k";

    public static void main(String[] args) throws Exception {
        if (args.length != 1) {
            System.err.println("usage: PatchThemeEditorSwitch <jar>");
            System.exit(2);
        }
        File jar = new File(args[0]);
        File temp = new File(jar.getParentFile(), jar.getName() + ".patched-tmp");
        int patched = 0;
        try (ZipFile source = new ZipFile(jar);
             ZipOutputStream out = new ZipOutputStream(
                     new BufferedOutputStream(new FileOutputStream(temp)))) {
            Enumeration<? extends ZipEntry> entries = source.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                String name = entry.getName();
                byte[] data = null;
                if (name.equals(OWNER + ".class")) {
                    data = readAll(source.getInputStream(entry));
                    byte[] patchedData = patch(data);
                    if (patchedData != null) {
                        data = patchedData;
                        patched++;
                    }
                }
                out.putNextEntry(new ZipEntry(name));
                if (!entry.isDirectory()) {
                    if (data == null) {
                        data = readAll(source.getInputStream(entry));
                    }
                    out.write(data);
                }
                out.closeEntry();
            }
        }
        if (patched != 1) {
            //noinspection ResultOfMethodCallIgnored
            temp.delete();
            throw new IllegalStateException("expected 1 theme editor class, patched=" + patched);
        }
        if (jar.exists() && !jar.delete()) {
            throw new IllegalStateException("cannot replace " + jar);
        }
        if (!temp.renameTo(jar)) {
            throw new IllegalStateException("cannot move patched jar to " + jar);
        }
        System.out.println("patched " + jar + " (" + patched + " class)");
    }

    private static byte[] patch(byte[] bytes) {
        ClassReader reader = new ClassReader(bytes);
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        boolean[] found = {false};
        ClassVisitor visitor = new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor,
                                             String signature, String[] exceptions) {
                MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                if (!"h0".equals(name) || !"(Ljava/lang/String;)V".equals(descriptor)) {
                    return mv;
                }
                found[0] = true;
                return new MethodVisitor(Opcodes.ASM9, mv) {
                    @Override
                    public void visitCode() {
                        super.visitCode();
                        mv.visitVarInsn(Opcodes.ALOAD, 0);
                        mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, OWNER, "getActivity",
                                "()Landroidx/fragment/app/FragmentActivity;", false);
                        mv.visitVarInsn(Opcodes.ALOAD, 0);
                        mv.visitFieldInsn(Opcodes.GETFIELD, OWNER, "f", "Ljava/io/File;");
                        mv.visitVarInsn(Opcodes.ALOAD, 1);
                        mv.visitMethodInsn(Opcodes.INVOKESTATIC,
                                "net/fusionapp/editor/ui/activity/ThemeActivation",
                                "onThemeSelected",
                                "(Landroid/app/Activity;Ljava/io/File;Ljava/lang/String;)V",
                                false);
                    }
                };
            }
        };
        reader.accept(visitor, 0);
        if (!found[0]) {
            return null;
        }
        return writer.toByteArray();
    }

    private static byte[] readAll(InputStream in) throws Exception {
        try (BufferedInputStream input = new BufferedInputStream(in);
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[1 << 16];
            int read;
            while ((read = input.read(buffer)) > 0) {
                out.write(buffer, 0, read);
            }
            return out.toByteArray();
        }
    }
}
