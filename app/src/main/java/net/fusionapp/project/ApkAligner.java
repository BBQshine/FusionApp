package net.fusionapp.project;

import android.util.Log;

import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FilterOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Enumeration;
import java.util.zip.CRC32;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/**
 * targetSdk 30+ (the IDE/template now use 34) requires resources.arsc to be
 * STORED uncompressed and aligned on a 4-byte boundary. The old LuaUtil.zip
 * path re-compresses every entry and produces a ZIP the Android 16 package
 * parser rejects with -124 (INSTALL_PARSE_FAILED_RESOURCES_ARSC_COMPRESSED).
 *
 * <p>This rewrites the unsigned APK just before ProjectApkSigner signs it:
 * resources.arsc is stored uncompressed in a new local entry with a padding
 * extra field chosen so its data starts at a 4-byte boundary. When the IDE
 * "APK优化" switch is enabled, media/font entries are also stored uncompressed
 * at 4096-byte boundaries; otherwise all other entries keep their original
 * compression. Entry order is preserved in both modes.</p>
 */
public final class ApkAligner {
    private static final String TAG = "FusionBuild";
    private static final String RESOURCES_ARSC = "resources.arsc";
    /** Same arbitrary padding-extra id used by AOSP zipalign. */
    private static final int PADDING_EXTRA_ID = 0xD935;
    /** Performance-priority option: media data begins on a 4096-byte boundary. */
    private static final int PERFORMANCE_ALIGNMENT = 4096;

    private ApkAligner() {
    }

    public static void alignForTarget34(File input, File output) throws IOException {
        alignForTarget34(input, output, false);
    }

    /**
     * @param optimizePerformance when true, image/audio/video/font entries are also
     *                            STORED and aligned to 4096 bytes; when false the
     *                            original compression and alignment are left untouched.
     */
    public static void alignForTarget34(File input, File output, boolean optimizePerformance)
            throws IOException {
        boolean ok = false;
        File temp = new File(output.getAbsolutePath() + ".rewrite");
        try {
            rewrite(input, temp, optimizePerformance);
            if (output.exists() && !output.delete()) {
                throw new IOException("cannot replace aligned apk: " + output);
            }
            if (!temp.renameTo(output)) {
                copy(temp, output);
                //noinspection ResultOfMethodCallIgnored
                temp.delete();
            }
            ok = true;
        } finally {
            if (!ok) {
                //noinspection ResultOfMethodCallIgnored
                temp.delete();
                //noinspection ResultOfMethodCallIgnored
                output.delete();
            }
        }
    }

    private static void rewrite(File input, File output, boolean optimizePerformance)
            throws IOException {
        File parent = output.getAbsoluteFile().getParentFile();
        if (parent != null && !parent.isDirectory()
                && !parent.mkdirs() && !parent.isDirectory()) {
            throw new IOException("cannot create output directory: " + parent);
        }
        int arscCount = 0;
        int optimizedCount = 0;
        long optimizedBytes = 0L;
        try (ZipFile zip = new ZipFile(input);
             OutputStream fileOut = new BufferedOutputStream(
                     new java.io.FileOutputStream(output));
             CountingOutputStream counting = new CountingOutputStream(fileOut);
             ZipOutputStream out = new ZipOutputStream(counting)) {
            Enumeration<? extends ZipEntry> entries = zip.entries();
            while (entries.hasMoreElements()) {
                ZipEntry source = entries.nextElement();
                if (RESOURCES_ARSC.equals(source.getName())) {
                    arscCount++;
                    writeStoredArsc(out, counting, zip, source);
                } else if (optimizePerformance && !source.isDirectory()
                        && ApkPerformanceOptimizer.isOptimizableName(source.getName())) {
                    optimizedCount++;
                    optimizedBytes += writeStoredPerformance(out, counting, zip, source);
                } else {
                    copyEntry(out, zip, source);
                }
            }
            out.finish();
        }
        if (arscCount != 1) {
            throw new IOException("expected exactly one resources.arsc, found " + arscCount);
        }
        if (optimizePerformance) {
            Log.i(TAG, "APK performance optimization: " + optimizedCount
                    + " media entries STORED + 4096-byte aligned, " + optimizedBytes + " bytes");
            ProjectBuildEvents.log("APK 性能优化：" + optimizedCount
                    + " 个媒体资源不压缩并 4K 对齐，resources.arsc 4 字节对齐");
        }
    }

    private static void copyEntry(ZipOutputStream out, ZipFile zip, ZipEntry source)
            throws IOException {
        ZipEntry target = new ZipEntry(source.getName());
        if (source.getTime() >= 0L) {
            target.setTime(source.getTime());
        }
        out.putNextEntry(target);
        try {
            if (!source.isDirectory()) {
                try (InputStream input = zip.getInputStream(source)) {
                    byte[] buffer = new byte[64 * 1024];
                    int read;
                    while ((read = input.read(buffer)) != -1) {
                        out.write(buffer, 0, read);
                    }
                }
            }
        } finally {
            out.closeEntry();
        }
    }

    private static void writeStoredArsc(ZipOutputStream out, CountingOutputStream counting,
                                        ZipFile zip, ZipEntry source) throws IOException {
        byte[] data;
        try (InputStream input = zip.getInputStream(source);
             ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[64 * 1024];
            int read;
            while ((read = input.read(buffer)) != -1) {
                bytes.write(buffer, 0, read);
            }
            data = bytes.toByteArray();
        }
        CRC32 crc = new CRC32();
        crc.update(data);
        String name = source.getName();
        int nameLength = name.getBytes(StandardCharsets.UTF_8).length;
        long headerStart = counting.getCount();
        // ApkSigner recognises zipalign's padding extra field: id 0xD935,
        // payload = [alignment u16][zero padding]. Using its alignment
        // value (4) is important: if the payload is just zero bytes,
        // ApkSigner reads alignment=0 and discards the alignment while
        // adding the v1 JAR signature entries.
        int baseDataOffset = (int) (headerStart + 30L + nameLength + 6L);
        int pad = (int) ((4L - (baseDataOffset & 3L)) & 3L);
        int extraLength = 6 + pad;
        byte[] extra = new byte[extraLength];
        int payload = 2 + pad;
        extra[0] = (byte) (PADDING_EXTRA_ID & 0xff);
        extra[1] = (byte) ((PADDING_EXTRA_ID >>> 8) & 0xff);
        extra[2] = (byte) (payload & 0xff);
        extra[3] = (byte) ((payload >>> 8) & 0xff);
        extra[4] = 4; // alignment multiple, stored little-endian u16
        extra[5] = 0;
        ZipEntry target = new ZipEntry(name);
        if (source.getTime() >= 0L) {
            target.setTime(source.getTime());
        }
        target.setMethod(ZipEntry.STORED);
        target.setSize(data.length);
        target.setCompressedSize(data.length);
        target.setCrc(crc.getValue());
        target.setExtra(extra);
        out.putNextEntry(target);
        if ((counting.getCount() & 3L) != 0L) {
            throw new IOException("resources.arsc data offset is not 4-byte aligned: "
                    + counting.getCount());
        }
        out.write(data);
        if (((counting.getCount() - data.length) & 3L) != 0L) {
            throw new IOException("resources.arsc data offset after write is not aligned");
        }
        out.closeEntry();
    }

    /**
     * Stores one image/audio/video/font entry uncompressed with a zipalign-compatible
     * padding extra whose declared alignment is 4096. Data is streamed twice (CRC/size
     * are taken from the central directory when available) so large media files do not
     * need to be loaded into a Java byte[] as a whole.
     */
    private static long writeStoredPerformance(ZipOutputStream out, CountingOutputStream counting,
                                               ZipFile zip, ZipEntry source) throws IOException {
        long size = source.getSize();
        long crc = source.getCrc();
        if (size < 0L || crc < 0L) {
            CRC32 crc32 = new CRC32();
            long counted = 0L;
            byte[] buffer = new byte[64 * 1024];
            int read;
            try (InputStream input = zip.getInputStream(source)) {
                while ((read = input.read(buffer)) != -1) {
                    crc32.update(buffer, 0, read);
                    counted += read;
                }
            }
            size = counted;
            crc = crc32.getValue();
        }

        String name = source.getName();
        int nameLength = name.getBytes(StandardCharsets.UTF_8).length;
        long headerStart = counting.getCount();
        long baseDataOffset = headerStart + 30L + nameLength + 6L;
        int pad = (int) ((PERFORMANCE_ALIGNMENT - (baseDataOffset & (PERFORMANCE_ALIGNMENT - 1)))
                & (PERFORMANCE_ALIGNMENT - 1));
        int payload = 2 + pad;
        byte[] extra = new byte[4 + payload];
        extra[0] = (byte) (PADDING_EXTRA_ID & 0xff);
        extra[1] = (byte) ((PADDING_EXTRA_ID >>> 8) & 0xff);
        extra[2] = (byte) (payload & 0xff);
        extra[3] = (byte) ((payload >>> 8) & 0xff);
        extra[4] = (byte) (PERFORMANCE_ALIGNMENT & 0xff);
        extra[5] = (byte) ((PERFORMANCE_ALIGNMENT >>> 8) & 0xff);

        ZipEntry target = new ZipEntry(name);
        if (source.getTime() >= 0L) {
            target.setTime(source.getTime());
        }
        target.setMethod(ZipEntry.STORED);
        target.setSize(size);
        target.setCompressedSize(size);
        target.setCrc(crc);
        target.setExtra(extra);
        out.putNextEntry(target);

        long dataStart = counting.getCount();
        if ((dataStart & (PERFORMANCE_ALIGNMENT - 1)) != 0L) {
            throw new IOException(name + " data offset is not 4096-byte aligned: " + dataStart);
        }
        long written = 0L;
        CRC32 verify = new CRC32();
        byte[] buffer = new byte[64 * 1024];
        int read;
        try (InputStream input = zip.getInputStream(source)) {
            while ((read = input.read(buffer)) != -1) {
                out.write(buffer, 0, read);
                verify.update(buffer, 0, read);
                written += read;
            }
        }
        if (written != size) {
            throw new IOException(name + " uncompressed size changed while storing: "
                    + written + " != " + size);
        }
        if (verify.getValue() != crc) {
            throw new IOException(name + " CRC changed while storing");
        }
        out.closeEntry();
        return written;
    }

    private static void copy(File source, File target) throws IOException {
        try (InputStream in = new java.io.FileInputStream(source);
             OutputStream out = new java.io.FileOutputStream(target)) {
            byte[] buffer = new byte[64 * 1024];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
        }
    }

    private static final class CountingOutputStream extends FilterOutputStream {
        private long count;

        CountingOutputStream(OutputStream out) {
            super(out);
        }

        long getCount() {
            return count;
        }

        @Override
        public void write(int value) throws IOException {
            out.write(value);
            count++;
        }

        @Override
        public void write(byte[] buffer, int offset, int length) throws IOException {
            out.write(buffer, offset, length);
            count += length;
        }
    }
}
