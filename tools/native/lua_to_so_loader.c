#define _GNU_SOURCE

#include <dlfcn.h>
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>

/*
 * Generic native loader for FusionApp's "LuaToSo" packaging.
 *
 * A generated .so is this template with:
 *   1. its exported luaopen_<uniqueName> string patched in ELF .dynstr/.hash,
 *   2. appended data: [chunk name][Lua payload][20-byte footer].
 *
 * The template is compiled for both arm64-v8a (ELF64) and armeabi-v7a (ELF32),
 * each linked to that ABI's libluajava.so. The exported function returns a
 * Lua closure. Calling that closure runs the appended payload with all
 * arguments forwarded and returns all results.
 */

typedef struct lua_State lua_State;
typedef int (*lua_CFunction)(lua_State *);
typedef int (*lua_KFunction)(lua_State *, int, intptr_t);
typedef intptr_t lua_KContext;

extern int luaL_loadbufferx(lua_State *L, const char *buff, size_t sz,
                            const char *name, const char *mode);
extern void lua_pushcclosure(lua_State *L, lua_CFunction fn, int n);
extern const char *lua_pushstring(lua_State *L, const char *s);
extern int lua_error(lua_State *L);
extern int lua_gettop(lua_State *L);
extern void lua_copy(lua_State *L, int fromidx, int toidx);
extern void lua_settop(lua_State *L, int idx);
extern void lua_rotate(lua_State *L, int idx, int n);
extern int lua_pcallk(lua_State *L, int nargs, int nresults, int errfunc,
                      lua_KContext ctx, lua_KFunction k);

#define LUA_MULTRET (-1)
#define FOOTER_SIZE 20
#define FOOTER_MAGIC "FA2SO001"

static const unsigned char FOOTER_MAGIC_BYTES[8] = {
        'F', 'A', '2', 'S', 'O', '0', '0', '1'
};

static uint32_t read_le32(const unsigned char *p) {
    return ((uint32_t) p[0])
            | ((uint32_t) p[1] << 8)
            | ((uint32_t) p[2] << 16)
            | ((uint32_t) p[3] << 24);
}

static uint64_t read_le64(const unsigned char *p) {
    return ((uint64_t) read_le32(p))
            | ((uint64_t) read_le32(p + 4) << 32);
}

static int raise_message(lua_State *L, const char *message) {
    lua_pushstring(L, message);
    return lua_error(L);
}

static int load_and_run(lua_State *L) {
    int nargs = lua_gettop(L);
    Dl_info info;
    memset(&info, 0, sizeof(info));
    if (dladdr((void *) (uintptr_t) &load_and_run, &info) == 0
            || info.dli_fname == NULL) {
        return raise_message(L, "LuaToSo: cannot locate loader .so");
    }

    FILE *fp = fopen(info.dli_fname, "rb");
    if (fp == NULL) {
        return raise_message(L, "LuaToSo: cannot open loader .so");
    }
    if (fseek(fp, 0, SEEK_END) != 0) {
        fclose(fp);
        return raise_message(L, "LuaToSo: cannot seek loader .so");
    }
    long end = ftell(fp);
    if (end < FOOTER_SIZE) {
        fclose(fp);
        return raise_message(L, "LuaToSo: loader .so is too small");
    }
    if (fseek(fp, end - FOOTER_SIZE, SEEK_SET) != 0) {
        fclose(fp);
        return raise_message(L, "LuaToSo: cannot read loader footer");
    }
    unsigned char footer[FOOTER_SIZE];
    if (fread(footer, 1, FOOTER_SIZE, fp) != FOOTER_SIZE
            || memcmp(footer, FOOTER_MAGIC_BYTES, 8) != 0) {
        fclose(fp);
        return raise_message(L, "LuaToSo: invalid loader footer");
    }

    uint64_t payload_len64 = read_le64(footer + 8);
    uint32_t name_len = read_le32(footer + 16);
    uint64_t body_len = payload_len64 + (uint64_t) name_len;
    uint64_t available = (uint64_t) end - FOOTER_SIZE;
    if (payload_len64 > (uint64_t) 0x7fffffffULL
            || body_len > available) {
        fclose(fp);
        return raise_message(L, "LuaToSo: invalid payload length");
    }

    uint64_t start = available - body_len;
    size_t payload_len = (size_t) payload_len64;
    char *name = (char *) malloc((size_t) name_len + 1);
    char *payload = (char *) malloc(payload_len == 0 ? 1 : payload_len);
    if (name == NULL || payload == NULL) {
        free(name);
        free(payload);
        fclose(fp);
        return raise_message(L, "LuaToSo: out of memory");
    }
    if (fseek(fp, (long) start, SEEK_SET) != 0
            || fread(name, 1, name_len, fp) != name_len
            || fread(payload, 1, payload_len, fp) != payload_len) {
        free(name);
        free(payload);
        fclose(fp);
        return raise_message(L, "LuaToSo: cannot read payload");
    }
    fclose(fp);
    name[name_len] = '\0';

    int status = luaL_loadbufferx(L, payload, payload_len, name, NULL);
    free(payload);
    free(name);
    if (status != 0) {
        return lua_error(L);
    }

    /*
     * The engine's patched luaL_loadbufferx '=' (base64) branch uses a
     * temporary Lua userdata as its decode buffer and leaves it on the stack
     * below the loaded chunk. A normal plain-text load leaves exactly one new
     * value (the chunk). Copy the chunk to index nargs+1 and drop any extra
     * temporary values so lua_pcallk sees the chunk as the called function.
     */
    int loaded_top = lua_gettop(L);
    if (loaded_top > nargs + 1) {
        lua_copy(L, loaded_top, nargs + 1);
        lua_settop(L, nargs + 1);
    }

    /* Stack: [args...][loaded chunk]. Move the chunk below all arguments. */
    lua_rotate(L, 1, 1);
    status = lua_pcallk(L, nargs, LUA_MULTRET, 0, (lua_KContext) 0, NULL);
    if (status != 0) {
        return lua_error(L);
    }
    return lua_gettop(L);
}

/*
 * Placeholder export of exactly 50 characters. The packer patches this string
 * (same length) to luaopen_LuaPackElf<32 lowercase letters> in .dynstr and
 * updates the SYSV ELF hash table. Do not shorten or rename the placeholder.
 */
__attribute__((visibility("default")))
int luaopen_LuaPackElfaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa(lua_State *L) {
    lua_pushcclosure(L, load_and_run, 0);
    return 1;
}
