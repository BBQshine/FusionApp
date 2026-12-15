import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Enumeration;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/**
 * Adds WebChromeClient.onPermissionRequest() to AgentWeb's DefaultChromeClient.
 * The default client (net.fusionapp.core.webcore.o) handles file choosers but not
 * navigator.mediaDevices.getUserMedia(); without this override WebView denies camera
 * and microphone requests.
 */
public final class PatchAgentWebPermission {

    private static final String TARGET = "net/fusionapp/core/webcore/o.class";
    private static final String OWNER = "net/fusionapp/core/webcore/o";
    private static final String HELPER = "net/fusionapp/core/webcore/WebMediaPermissionHelper";

    public static void main(String[] args) throws Exception {
        if (args.length != 2) {
            System.err.println("usage: PatchAgentWebPermission <in.jar> <out.jar>");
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
        for (MethodNode method : node.methods) {
            if ("onPermissionRequest".equals(method.name)
                    && "(Landroid/webkit/PermissionRequest;)V".equals(method.desc)) {
                return write(node);
            }
        }

        InsnList code = new InsnList();
        code.add(new VarInsnNode(Opcodes.ALOAD, 0));
        code.add(new FieldInsnNode(Opcodes.GETFIELD, OWNER, "c",
                "Ljava/lang/ref/WeakReference;"));
        code.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL,
                "java/lang/ref/WeakReference", "get", "()Ljava/lang/Object;", false));
        code.add(new TypeInsnNode(Opcodes.CHECKCAST, "android/app/Activity"));
        code.add(new VarInsnNode(Opcodes.ALOAD, 1));
        code.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER, "request",
                "(Landroid/app/Activity;Landroid/webkit/PermissionRequest;)V", false));
        code.add(new InsnNode(Opcodes.RETURN));

        MethodNode method = new MethodNode(Opcodes.ACC_PUBLIC,
                "onPermissionRequest", "(Landroid/webkit/PermissionRequest;)V", null, null);
        method.maxLocals = 2;
        method.instructions.add(code);
        node.methods.add(method);
        return write(node);
    }

    private static byte[] write(ClassNode node) {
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
