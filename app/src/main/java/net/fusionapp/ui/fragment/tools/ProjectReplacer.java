package net.fusionapp.ui.fragment.tools;

import android.util.Log;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.CharsetEncoder;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * Literal search-and-replace over every .lua / .aly file below a project directory.
 */
final class ProjectReplacer {

    private static final String TAG = "FA2Replace";
    private static final Charset GB18030 = Charset.forName("GB18030");

    private ProjectReplacer() {
    }

    static Result replace(File projectDir, String target, String replacement) {
        Result result = new Result();
        if (projectDir == null || !projectDir.exists() || target == null || target.isEmpty()) {
            return result;
        }
        replaceInDirectory(projectDir, target, replacement, result);
        return result;
    }

    private static void replaceInDirectory(File dir, String target, String replacement,
                                           Result result) {
        File[] children = dir.listFiles();
        if (children == null) {
            return;
        }
        for (File child : children) {
            if (child.isDirectory()) {
                replaceInDirectory(child, target, replacement, result);
                continue;
            }
            String lower = child.getName().toLowerCase(Locale.ROOT);
            if (!lower.endsWith(".lua") && !lower.endsWith(".aly")) {
                continue;
            }
            result.scannedFiles++;
            try {
                byte[] originalBytes = readBytes(child);
                Charset charset = StandardCharsets.UTF_8;
                String text;
                try {
                    text = decodeStrict(originalBytes, charset);
                } catch (CharacterCodingException e) {
                    charset = GB18030;
                    try {
                        text = decodeStrict(originalBytes, charset);
                    } catch (CharacterCodingException e2) {
                        result.failedFiles++;
                        Log.w(TAG, "cannot decode " + child, e2);
                        continue;
                    }
                }

                int count = countOccurrences(text, target);
                if (count == 0) {
                    continue;
                }
                String updated = text.replace(target, replacement);
                byte[] newBytes = encodeStrict(updated, charset);
                try (FileOutputStream out = new FileOutputStream(child)) {
                    out.write(newBytes);
                }
                result.changedFiles++;
                result.replacements += count;
            } catch (Exception e) {
                result.failedFiles++;
                Log.w(TAG, "replace failed for " + child, e);
            }
        }
    }

    private static int countOccurrences(String text, String target) {
        int count = 0;
        int index = 0;
        while ((index = text.indexOf(target, index)) >= 0) {
            count++;
            index += target.length();
        }
        return count;
    }

    private static byte[] readBytes(File file) throws IOException {
        try (FileInputStream in = new FileInputStream(file)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            return out.toByteArray();
        }
    }

    private static String decodeStrict(byte[] bytes, Charset charset)
            throws CharacterCodingException {
        CharsetDecoder decoder = charset.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT);
        return decoder.decode(ByteBuffer.wrap(bytes)).toString();
    }

    private static byte[] encodeStrict(String text, Charset charset)
            throws CharacterCodingException {
        CharsetEncoder encoder = charset.newEncoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT);
        ByteBuffer buffer = encoder.encode(CharBuffer.wrap(text));
        byte[] bytes = new byte[buffer.remaining()];
        buffer.get(bytes);
        return bytes;
    }

    static final class Result {
        int scannedFiles;
        int changedFiles;
        int replacements;
        int failedFiles;
    }
}
