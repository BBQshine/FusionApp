import org.objectweb.asm.*;

import java.io.*;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/**
 * 把 jar 里 kotlin/ kotlinx/ 下所有 class 的访问标志改为 public。
 *
 * 原因：R8 重打包 Kotlin 运行时后，kotlin.jvm.internal.DefaultConstructorMarker 这类
 * 原本 public 的类被改成了包私有（字节码里跨包引用不触发访问检查，所以原 APK 能跑）；
 * 但 javac 按 Java 语言规则会拒绝编译这些引用。反编译工程要编译源码，
 * 就把这些类的访问标志放宽回 public——只放宽可见性，不改行为。
 */
public final class PublicizeKotlin {

    public static void main(String[] args) throws Exception {
        String in = args[0], out = args[1];
        try (ZipInputStream zin = new ZipInputStream(new BufferedInputStream(new FileInputStream(in)));
             ZipOutputStream zout = new ZipOutputStream(new BufferedOutputStream(new FileOutputStream(out)))) {
            ZipEntry e;
            byte[] buf = new byte[65536];
            while ((e = zin.getNextEntry()) != null) {
                ByteArrayOutputStream bos = new ByteArrayOutputStream();
                int n;
                while ((n = zin.read(buf)) > 0) bos.write(buf, 0, n);
                byte[] data = bos.toByteArray();
                String name = e.getName();
                if (name.endsWith(".class") && (name.startsWith("kotlin/") || name.startsWith("kotlinx/"))) {
                    ClassReader cr = new ClassReader(data);
                    ClassWriter cw = new ClassWriter(0);
                    cr.accept(new ClassVisitor(Opcodes.ASM9, cw) {
                        private String self;

                        @Override
                        public void visit(int version, int access, String name2, String sig, String sup, String[] itf) {
                            self = name2;
                            super.visit(version, access | Opcodes.ACC_PUBLIC, name2, sig, sup, itf);
                        }

                        @Override
                        public void visitInnerClass(String name2, String outer, String inner, int access) {
                            if (name2.equals(self)) access |= Opcodes.ACC_PUBLIC;
                            super.visitInnerClass(name2, outer, inner, access);
                        }
                    }, 0);
                    data = cw.toByteArray();
                }
                ZipEntry ne = new ZipEntry(name);
                ne.setTime(e.getTime());
                zout.putNextEntry(ne);
                zout.write(data);
                zout.closeEntry();
            }
        }
        System.out.println("ok -> " + out);
    }
}
