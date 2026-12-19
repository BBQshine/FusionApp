package net.fusionapp.project;

import android.content.Context;
import android.util.Log;

import androidx.preference.PreferenceManager;

import com.luajava.LuaState;
import com.luajava.PlainLuaState;

import net.fusionapp.core.config.AppConfig;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Optional "LuaToSo" packaging pass.
 *
 * Runs after ProjectPageGuard and the existing Lua encryption step. Every .lua file under
 * assets/ plus every Lua file inside the project's added modules (build_temp/lua/<module>/)
 * is moved into its own generated native library:
 *
 *   assets/pages/main/main.lua  ->  assets/pages/main/main.lua (tiny require stub)
 *   lib/arm64-v8a/libLuaPackElf<unique>.so  (ELF loader + appended binary Lua bytecode)
 *
 * The ELF template is a precompiled arm64-v8a Lua C module. Only its exported luaopen_*
 * string and SYSV ELF hash entry are patched per file; no NDK compilation happens on device.
 */
public final class LuaToSo {

    private static final String TAG = "FusionBuild";
    private static final String PREF_LUA_TO_SO = "lua_to_so";
    private static final String TEMPLATE_ASSET = "lua_to_so/loader-arm64-v8a.so";
    private static final String ABI_DIR = "arm64-v8a";

    private static final String PLACEHOLDER_NAME = "LuaPackElf"
            + "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa";
    private static final String PLACEHOLDER_SYMBOL = "luaopen_" + PLACEHOLDER_NAME;
    private static final int SUFFIX_LENGTH = 32;
    private static final char[] SUFFIX_ALPHABET = "abcdefghijklmnopqrstuvwxyz".toCharArray();

    private static final int ELF_SHT_HASH = 5;
    private static final int ELF_SHT_DYNSYM = 11;
    private static final long ELF_SHT_GNU_HASH = 0x6ffffff6L;
    private static final int SECTION_HEADER_SIZE = 64;
    private static final int DYNSYM_ENTRY_SIZE = 24;

    private LuaToSo() {
    }

    public static void pack(Context context, File buildTempDir, AppConfig config) {
        if (context == null || buildTempDir == null || config == null) {
            return;
        }
        try {
            if (!PreferenceManager.getDefaultSharedPreferences(context)
                    .getBoolean(PREF_LUA_TO_SO, false)) {
                return;
            }
            packInternal(context, buildTempDir, config);
        } catch (Throwable error) {
            Log.e(TAG, "lua_to_so failed; original page Lua preserved", error);
        }
    }

    private static void packInternal(Context context, File buildTempDir, AppConfig config)
            throws Exception {
        File assetsDir = new File(buildTempDir, "assets");
        File root = assetsDir.getCanonicalFile();
        File luaRoot = new File(buildTempDir, "lua").getCanonicalFile();
        File libDir = new File(buildTempDir, "lib" + File.separator + ABI_DIR);
        if (!root.isDirectory() || !new File(libDir, "libluajava.so").isFile()) {
            Log.w(TAG, "lua_to_so skipped: unsupported template ABI or missing assets");
            return;
        }

        // Project modules are copied by ProjectBuilder into build_temp/lua/<module>/
        // (not into assets), so they must be collected explicitly. Only directories
        // listed in the project's AppConfig.modules are touched; the engine's own
        // root lua/*.lua runtime files remain untouched.
        List<File> targets = collectTargets(root, luaRoot, config);
        if (targets.isEmpty()) {
            Log.i(TAG, "lua_to_so packed 0 Lua file(s)");
            return;
        }

        byte[] template = readAsset(context, TEMPLATE_ASSET);
        ElfTemplate elf = inspectTemplate(template);

        if (!libDir.exists() && !libDir.mkdirs() && !libDir.isDirectory()) {
            throw new IllegalStateException("cannot create native lib directory: " + libDir);
        }

        SecureRandom random = new SecureRandom();
        Set<String> names = new HashSet<>();
        List<PackItem> plan = new ArrayList<>();
        LuaState compiler = new PlainLuaState();
        try {
            for (File file : targets) {
                byte[] original = readAll(file);
                String relative;
                if (isInside(root, file)) {
                    relative = relativeTo(root, file);
                } else {
                    relative = "lua/" + relativeTo(luaRoot, file);
                }
                String moduleName;
                do {
                    moduleName = nextModuleName(random);
                } while (!names.add(moduleName)
                        || new File(libDir, "lib" + moduleName + ".so").exists());

                String chunkName = "@" + relative;
                byte[] chunkNameBytes = chunkName.getBytes(StandardCharsets.UTF_8);
                /*
                 * console.build uses the runtime's patched string.dump, whose result is a
                 * text-safe (base64-like) representation, not plain Lua bytecode. Load the
                 * existing chunk (or plaintext when encryption is off) through the native
                 * loader, then use lua_dump directly to get real binary bytecode for the .so.
                 */
                byte[] bytecode = compileToBytecode(compiler, original, chunkName);
                byte[] so = makeSo(template, elf, "luaopen_" + moduleName,
                        chunkNameBytes, bytecode);
                File soFile = new File(libDir, "lib" + moduleName + ".so");
                byte[] stub = ("return require(\"" + moduleName + "\")(...)\n")
                        .getBytes(StandardCharsets.UTF_8);
                plan.add(new PackItem(file, original, soFile, so, stub));
            }
        } finally {
            try {
                compiler.close();
            } catch (Throwable ignored) {
            }
        }

        List<File> createdSo = new ArrayList<>();
        try {
            for (PackItem item : plan) {
                writeBytes(item.soFile, item.so);
                createdSo.add(item.soFile);
            }
            for (PackItem item : plan) {
                writeBytes(item.luaFile, item.stub);
            }
            Log.i(TAG, "lua_to_so packed " + plan.size() + " Lua file(s)");
            Log.i(TAG, "lua_to_so payload: binary Lua bytecode (0x1a)");
        } catch (Throwable error) {
            for (PackItem item : plan) {
                try {
                    writeBytes(item.luaFile, item.original);
                } catch (Throwable rollbackError) {
                    Log.w(TAG, "lua_to_so rollback failed for " + item.luaFile, rollbackError);
                }
            }
            for (File created : createdSo) {
                //noinspection ResultOfMethodCallIgnored
                created.delete();
            }
            throw error;
        }
    }

    private static List<File> collectTargets(File root, File luaRoot, AppConfig config)
            throws Exception {
        List<File> result = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        collectTree(root, root, result, seen);
        if (config != null && config.getModules() != null) {
            for (String module : config.getModules()) {
                if (module == null || module.trim().isEmpty()) {
                    continue;
                }
                File moduleDir = new File(luaRoot, module).getCanonicalFile();
                if (luaRoot.equals(moduleDir) || !isInside(luaRoot, moduleDir)) {
                    Log.w(TAG, "lua_to_so skipped unsafe module name: " + module);
                    continue;
                }
                if (moduleDir.isDirectory()) {
                    collectTree(moduleDir, moduleDir, result, seen);
                }
            }
        }
        Collections.sort(result, new Comparator<File>() {
            @Override
            public int compare(File left, File right) {
                return left.getPath().compareTo(right.getPath());
            }
        });
        return result;
    }

    private static void collectTree(File dir, File root, List<File> out, Set<String> seen)
            throws Exception {
        File[] children = dir.listFiles();
        if (children == null) {
            return;
        }
        for (File child : children) {
            if (!isInside(root, child)) {
                continue;
            }
            if (child.isDirectory()) {
                collectTree(child, root, out, seen);
            } else if (child.isFile() && isLua(child)) {
                if (seen.add(child.getCanonicalPath())) {
                    out.add(child);
                }
            }
        }
    }

    private static String relativeTo(File base, File file) throws Exception {
        String basePath = base.getCanonicalPath();
        return file.getCanonicalPath().substring(basePath.length() + 1)
                .replace(File.separatorChar, '/');
    }

    private static boolean isLua(File file) {
        return file.getName().toLowerCase(Locale.ROOT).endsWith(".lua");
    }

    /**
     * Loads an already guard-injected chunk and dumps it through lua_dump (the JNI
     * {@code LuaState.dump} path), which returns binary bytecode instead of the text-safe
     * output produced by the runtime's patched Lua string.dump.
     */
    private static byte[] compileToBytecode(LuaState state, byte[] chunk, String chunkName) {
        int status = state.LloadBuffer(chunk, chunkName);
        if (status != 0) {
            String message;
            try {
                message = state.toString(-1);
            } catch (Throwable ignored) {
                message = "LUAI_ERROR(" + status + ")";
            }
            state.setTop(0);
            throw new IllegalStateException("cannot compile " + chunkName + ": " + message);
        }
        byte[] bytecode = state.dump(-1);
        state.setTop(0);
        if (bytecode == null || bytecode.length < 5 || bytecode[0] != 0x1a
                || bytecode[1] != 'L' || bytecode[2] != 'u' || bytecode[3] != 'a') {
            throw new IllegalStateException("lua_dump did not return Lua bytecode");
        }
        /*
         * Keep the 0x1a header written by the engine's JNI _dump. The runtime's
         * patched f_parser recognizes 0x1a (and 0x1c) as its binary-bytecode
         * signatures and uses the matching undumper. Replacing it with the stock
         * 0x1b ESC signature would make the stock undumper read this engine's
         * obfuscated string constants as raw data.
         */
        return bytecode;
    }

    private static boolean isInside(File root, File file) throws Exception {
        String rootPath = root.getCanonicalPath();
        String filePath = file.getCanonicalPath();
        return filePath.equals(rootPath)
                || filePath.startsWith(rootPath + File.separator);
    }

    private static String nextModuleName(SecureRandom random) {
        StringBuilder builder = new StringBuilder(PLACEHOLDER_NAME.length());
        builder.append("LuaPackElf");
        for (int i = 0; i < SUFFIX_LENGTH; i++) {
            builder.append(SUFFIX_ALPHABET[random.nextInt(SUFFIX_ALPHABET.length)]);
        }
        return builder.toString();
    }

    private static byte[] readAsset(Context context, String path) throws Exception {
        try (InputStream input = context.getAssets().open(path);
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[8192];
            int count;
            while ((count = input.read(buffer)) != -1) {
                output.write(buffer, 0, count);
            }
            return output.toByteArray();
        }
    }

    private static byte[] readAll(File file) throws Exception {
        try (FileInputStream input = new FileInputStream(file);
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[8192];
            int count;
            while ((count = input.read(buffer)) != -1) {
                output.write(buffer, 0, count);
            }
            return output.toByteArray();
        }
    }

    private static void writeBytes(File file, byte[] data) throws Exception {
        try (FileOutputStream output = new FileOutputStream(file, false)) {
            output.write(data);
        }
    }

    private static final class PackItem {
        final File luaFile;
        final byte[] original;
        final File soFile;
        final byte[] so;
        final byte[] stub;

        PackItem(File luaFile, byte[] original, File soFile, byte[] so, byte[] stub) {
            this.luaFile = luaFile;
            this.original = original;
            this.soFile = soFile;
            this.so = so;
            this.stub = stub;
        }
    }

    // ---- ELF template handling -------------------------------------------------------------

    private static final class ElfTemplate {
        int dynsymOffset;
        int dynsymSize;
        int dynstrOffset;
        int dynstrSize;
        int hashOffset;
        int hashSize;
        int symbolIndex;
        int nameOffset;
        int bucketCount;
        int chainCount;
    }

    private static ElfTemplate inspectTemplate(byte[] data) {
        if (data == null || data.length < 64
                || (data[0] & 0xff) != 0x7f
                || data[1] != 'E' || data[2] != 'L' || data[3] != 'F'
                || data[4] != 2 || data[5] != 1) {
            throw new IllegalStateException("lua_to_so template is not a little-endian ELF64");
        }
        long shoff = readU64(data, 0x28);
        int shentsize = readU16(data, 0x3a);
        int shnum = readU16(data, 0x3c);
        if (shentsize < SECTION_HEADER_SIZE || shnum <= 0
                || shoff < 0 || shoff + (long) shentsize * shnum > data.length) {
            throw new IllegalStateException("bad ELF section header table");
        }

        long[] offsets = new long[shnum];
        long[] sizes = new long[shnum];
        int[] types = new int[shnum];
        int[] links = new int[shnum];
        int dynsymIndex = -1;
        int hashIndex = -1;
        for (int i = 0; i < shnum; i++) {
            int at = (int) (shoff + (long) i * shentsize);
            types[i] = (int) readU32(data, at + 4);
            offsets[i] = readU64(data, at + 24);
            sizes[i] = readU64(data, at + 32);
            links[i] = (int) readU32(data, at + 40);
            if (types[i] == ELF_SHT_GNU_HASH) {
                throw new IllegalStateException("lua_to_so template must use SYSV ELF hash only");
            }
            if (types[i] == ELF_SHT_DYNSYM) {
                dynsymIndex = i;
            } else if (types[i] == ELF_SHT_HASH) {
                hashIndex = i;
            }
        }
        if (dynsymIndex < 0 || hashIndex < 0) {
            throw new IllegalStateException("lua_to_so template has no dynsym or SYSV hash");
        }
        long dynsymOffset = offsets[dynsymIndex];
        long dynsymSize = sizes[dynsymIndex];
        if (dynsymOffset < 0 || dynsymSize < DYNSYM_ENTRY_SIZE
                || dynsymOffset + dynsymSize > data.length
                || dynsymSize % DYNSYM_ENTRY_SIZE != 0) {
            throw new IllegalStateException("bad ELF dynsym section");
        }
        int strIndex = links[dynsymIndex];
        if (strIndex < 0 || strIndex >= shnum) {
            throw new IllegalStateException("bad ELF dynstr link");
        }
        long dynstrOffset = offsets[strIndex];
        long dynstrSize = sizes[strIndex];
        if (dynstrOffset < 0 || dynstrSize <= 0
                || dynstrOffset + dynstrSize > data.length) {
            throw new IllegalStateException("bad ELF dynstr section");
        }
        long hashOffset = offsets[hashIndex];
        long hashSize = sizes[hashIndex];
        if (hashOffset < 0 || hashSize < 8 || hashOffset + hashSize > data.length) {
            throw new IllegalStateException("bad ELF SYSV hash section");
        }

        int symbolIndex = -1;
        int nameOffset = -1;
        int count = (int) (dynsymSize / DYNSYM_ENTRY_SIZE);
        for (int i = 0; i < count; i++) {
            int at = (int) dynsymOffset + i * DYNSYM_ENTRY_SIZE;
            int stName = (int) readU32(data, at);
            String name = readCString(data, (int) dynstrOffset, (int) dynstrSize, stName);
            if (PLACEHOLDER_SYMBOL.equals(name)) {
                if (symbolIndex >= 0) {
                    throw new IllegalStateException("duplicate placeholder ELF symbol");
                }
                symbolIndex = i;
                nameOffset = stName;
            }
        }
        if (symbolIndex < 0) {
            throw new IllegalStateException("lua_to_so placeholder symbol not found in template");
        }

        int nbucket = (int) readU32(data, (int) hashOffset);
        int nchain = (int) readU32(data, (int) hashOffset + 4);
        if (nbucket <= 0 || nchain <= 0
                || 8L + 4L * ((long) nbucket + nchain) > hashSize
                || symbolIndex >= nchain) {
            throw new IllegalStateException("bad ELF SYSV hash table");
        }

        ElfTemplate result = new ElfTemplate();
        result.dynsymOffset = (int) dynsymOffset;
        result.dynsymSize = (int) dynsymSize;
        result.dynstrOffset = (int) dynstrOffset;
        result.dynstrSize = (int) dynstrSize;
        result.hashOffset = (int) hashOffset;
        result.hashSize = (int) hashSize;
        result.symbolIndex = symbolIndex;
        result.nameOffset = nameOffset;
        result.bucketCount = nbucket;
        result.chainCount = nchain;
        return result;
    }

    private static byte[] makeSo(byte[] template, ElfTemplate elf, String symbol,
                                 byte[] chunkName, byte[] payload) {
        if (symbol.length() != PLACEHOLDER_SYMBOL.length()) {
            throw new IllegalStateException("lua_to_so symbol length mismatch");
        }
        byte[] out = template.clone();
        byte[] symbolBytes = symbol.getBytes(StandardCharsets.ISO_8859_1);
        System.arraycopy(symbolBytes, 0, out,
                elf.dynstrOffset + elf.nameOffset, symbolBytes.length);

        long oldHash = elfHash(PLACEHOLDER_SYMBOL);
        long newHash = elfHash(symbol);
        int oldBucket = (int) (oldHash % elf.bucketCount);
        int newBucket = (int) (newHash % elf.bucketCount);
        if (oldBucket != newBucket) {
            int bucketsAt = elf.hashOffset + 8;
            int chainsAt = bucketsAt + elf.bucketCount * 4;
            int[] buckets = new int[elf.bucketCount];
            int[] chains = new int[elf.chainCount];
            for (int i = 0; i < buckets.length; i++) {
                buckets[i] = (int) readU32(out, bucketsAt + i * 4);
            }
            for (int i = 0; i < chains.length; i++) {
                chains[i] = (int) readU32(out, chainsAt + i * 4);
            }

            int cursor = buckets[oldBucket];
            if (cursor == elf.symbolIndex) {
                buckets[oldBucket] = chains[elf.symbolIndex];
            } else {
                boolean removed = false;
                for (int guard = 0; guard < elf.chainCount && cursor != 0; guard++) {
                    if (chains[cursor] == elf.symbolIndex) {
                        chains[cursor] = chains[elf.symbolIndex];
                        removed = true;
                        break;
                    }
                    cursor = chains[cursor];
                }
                if (!removed) {
                    throw new IllegalStateException("placeholder symbol not in old ELF hash chain");
                }
            }
            chains[elf.symbolIndex] = buckets[newBucket];
            buckets[newBucket] = elf.symbolIndex;
            for (int i = 0; i < buckets.length; i++) {
                putU32(out, bucketsAt + i * 4, buckets[i]);
            }
            for (int i = 0; i < chains.length; i++) {
                putU32(out, chainsAt + i * 4, chains[i]);
            }
        }

        long payloadLength = payload.length;
        if (payloadLength > 0x7fffffffL) {
            throw new IllegalStateException("Lua payload too large");
        }
        byte[] footer = new byte[20];
        System.arraycopy("FA2SO001".getBytes(StandardCharsets.US_ASCII), 0, footer, 0, 8);
        putU64(footer, 8, payloadLength);
        putU32(footer, 16, chunkName.length);

        byte[] result = new byte[out.length + chunkName.length + payload.length + footer.length];
        System.arraycopy(out, 0, result, 0, out.length);
        int cursor = out.length;
        System.arraycopy(chunkName, 0, result, cursor, chunkName.length);
        cursor += chunkName.length;
        System.arraycopy(payload, 0, result, cursor, payload.length);
        cursor += payload.length;
        System.arraycopy(footer, 0, result, cursor, footer.length);
        return result;
    }

    private static long elfHash(String value) {
        long hash = 0;
        for (int i = 0; i < value.length(); i++) {
            hash = ((hash << 4) + (value.charAt(i) & 0xff)) & 0xffffffffL;
            long high = hash & 0xf0000000L;
            if (high != 0) {
                hash ^= high >>> 24;
            }
            hash &= ~high;
        }
        return hash & 0xffffffffL;
    }

    private static String readCString(byte[] data, int tableOffset, int tableSize,
                                      int relativeOffset) {
        if (relativeOffset < 0 || relativeOffset >= tableSize) {
            throw new IllegalStateException("bad ELF string offset");
        }
        int start = tableOffset + relativeOffset;
        int end = start;
        int limit = tableOffset + tableSize;
        while (end < limit && data[end] != 0) {
            end++;
        }
        if (end >= limit) {
            throw new IllegalStateException("unterminated ELF dynstr string");
        }
        return new String(data, start, end - start, StandardCharsets.ISO_8859_1);
    }

    private static int readU16(byte[] data, int offset) {
        return (data[offset] & 0xff) | ((data[offset + 1] & 0xff) << 8);
    }

    private static long readU32(byte[] data, int offset) {
        return (data[offset] & 0xffL)
                | ((data[offset + 1] & 0xffL) << 8)
                | ((data[offset + 2] & 0xffL) << 16)
                | ((data[offset + 3] & 0xffL) << 24);
    }

    private static long readU64(byte[] data, int offset) {
        return readU32(data, offset) | (readU32(data, offset + 4) << 32);
    }

    private static void putU32(byte[] data, int offset, int value) {
        data[offset] = (byte) (value & 0xff);
        data[offset + 1] = (byte) ((value >>> 8) & 0xff);
        data[offset + 2] = (byte) ((value >>> 16) & 0xff);
        data[offset + 3] = (byte) ((value >>> 24) & 0xff);
    }

    private static void putU64(byte[] data, int offset, long value) {
        putU32(data, offset, (int) value);
        putU32(data, offset + 4, (int) (value >>> 32));
    }
}
