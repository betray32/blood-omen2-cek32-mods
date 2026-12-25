/*
 * Texture replacement for Blood Omen 2.
 *
 * Built as d3d9.dll and placed in the game folder. Re-vamped's d3d8.dll loads it instead of the
 * system's, and every call is passed on to the real one. When the game fills a texture whose
 * contents match a file in the "cek32-textures" folder, the file is attached to that texture, and
 * it is what gets drawn. No game file is changed.
 *
 * File names are <hash>_<width>x<height>.dds: FNV-1a 64 of the original's first level, and its size.
 * The files can be somewhere else: "cek32-textures\source.txt" then lists those folders, one per line, in UTF-8.
 * If "cek32-textures\log.txt" exists, what happens is written to it.
 */
#define WIN32_LEAN_AND_MEAN
#define COBJMACROS
#define CINTERFACE
#include <windows.h>
#include <d3d9.h>
#include <stdarg.h>
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>

#define FOLDERS 4
typedef struct { uint64_t hash; UINT width, height; int folder; } Entry;

/* Key under which the replacement hangs from the original; Direct3D releases it with its owner. */
static const GUID REPLACEMENT = {0x7c1f3a52, 0x0b0e, 0x4b32, {0x9a, 0x41, 0xc3, 0x32, 0xb0, 0x02, 0x00, 0x01}};

static HMODULE self, real;
static char folders[FOLDERS][MAX_PATH];
static Entry *entries;
static int entryCount;
static FILE *logFile;
static int logLines;
static CRITICAL_SECTION guard;
static DWORD busy = TLS_OUT_OF_INDEXES;

static HRESULT (WINAPI *realCreateDevice)(IDirect3D9 *, UINT, D3DDEVTYPE, HWND, DWORD, D3DPRESENT_PARAMETERS *, IDirect3DDevice9 **);
static HRESULT (WINAPI *realCreateTexture)(IDirect3DDevice9 *, UINT, UINT, UINT, DWORD, D3DFORMAT, D3DPOOL, IDirect3DTexture9 **, HANDLE *);
static HRESULT (WINAPI *realUpdateTexture)(IDirect3DDevice9 *, IDirect3DBaseTexture9 *, IDirect3DBaseTexture9 *);
static HRESULT (WINAPI *realSetTexture)(IDirect3DDevice9 *, DWORD, IDirect3DBaseTexture9 *);
static HRESULT (WINAPI *realTextureUnlock)(IDirect3DTexture9 *, UINT);
static HRESULT (WINAPI *realSurfaceUnlock)(IDirect3DSurface9 *);

static void note(const char *format, ...) {
    if (!logFile || logLines > 6000) return;
    EnterCriticalSection(&guard);
    va_list args;
    va_start(args, format);
    vfprintf(logFile, format, args);
    va_end(args);
    fputc('\n', logFile);
    fflush(logFile);
    logLines++;
    LeaveCriticalSection(&guard);
}

/* ---- Files ---- */

static void listFiles(int folder) {
    char path[MAX_PATH + 32];
    const char *from = folders[folder];
    static int room;
    WIN32_FIND_DATAA found;
    snprintf(path, sizeof path, "%.259s\\*.dds", from);
    HANDLE search = FindFirstFileA(path, &found);
    if (search == INVALID_HANDLE_VALUE) return;
    do {
        Entry entry = {.folder = folder};
        if (sscanf(found.cFileName, "%16llx_%ux%u", &entry.hash, &entry.width, &entry.height) != 3) continue;
        if (entryCount == room) {
            Entry *more = realloc(entries, (room ? room * 2 : 256) * sizeof *entries);
            if (!more) break;
            room = room ? room * 2 : 256;
            entries = more;
        }
        entries[entryCount++] = entry;
    } while (FindNextFileA(search, &found));
    FindClose(search);
}

/* The launcher looks for this name to tell this DLL from others. "used" stops the compiler from dissolving it. */
static const char NAME[] __attribute__((used)) = "cek32-textures";

static void readFolders(void) {
    char path[MAX_PATH + 32], *folder = folders[0];
    GetModuleFileNameA(self, folder, MAX_PATH - 20);
    char *slash = strrchr(folder, '\\');
    strcpy(slash ? slash + 1 : folder, NAME);
    snprintf(path, sizeof path, "%s\\log.txt", folder);
    if (GetFileAttributesA(path) != INVALID_FILE_ATTRIBUTES) logFile = fopen(path, "w");

    snprintf(path, sizeof path, "%s\\source.txt", folder);
    FILE *source = fopen(path, "rb");
    if (source) {
        static char text[FOLDERS * MAX_PATH * 3 + 1];
        wchar_t wide[MAX_PATH], brief[MAX_PATH];
        int count = 0;
        text[fread(text, 1, sizeof text - 1, source)] = 0;
        fclose(source);
        for (char *line = strtok(text, "\r\n"); line && count < FOLDERS; line = strtok(NULL, "\r\n")) {
            if (!MultiByteToWideChar(CP_UTF8, 0, line, -1, wide, MAX_PATH)) continue;
            /* The short name keeps folders with accents readable whatever the system's code page. */
            DWORD size = GetShortPathNameW(wide, brief, MAX_PATH);
            if (WideCharToMultiByte(CP_ACP, 0, size && size < MAX_PATH ? brief : wide, -1, folders[count],
                                    MAX_PATH, NULL, NULL)) count++;
        }
    }
    for (int i = 0; i < FOLDERS; i++)
        if (folders[i][0]) listFiles(i);
}

static int hasSize(UINT width, UINT height) {
    for (int i = 0; i < entryCount; i++)
        if (entries[i].width == width && entries[i].height == height) return 1;
    return 0;
}

/* The folder with the replacement, or NULL. */
static const char *findHash(uint64_t hash, UINT width, UINT height) {
    for (int i = 0; i < entryCount; i++)
        if (entries[i].hash == hash && entries[i].width == width && entries[i].height == height)
            return folders[entries[i].folder];
    return NULL;
}

/* Bytes in a row and number of rows, or 0 for a format this does not handle. */
static UINT rowBytes(D3DFORMAT format, UINT width, UINT height, UINT *rows) {
    *rows = height;
    switch (format) {
        case D3DFMT_DXT1: *rows = (height + 3) / 4; return (width + 3) / 4 * 8;
        case D3DFMT_DXT2: case D3DFMT_DXT3: case D3DFMT_DXT4: case D3DFMT_DXT5:
            *rows = (height + 3) / 4; return (width + 3) / 4 * 16;
        case D3DFMT_A8R8G8B8: case D3DFMT_X8R8G8B8: return width * 4;
        case D3DFMT_R5G6B5: case D3DFMT_A1R5G5B5: case D3DFMT_X1R5G5B5: case D3DFMT_A4R4G4B4: return width * 2;
        default: return 0;
    }
}

static IDirect3DTexture9 *load(IDirect3DDevice9 *device, const char *folder, uint64_t hash, UINT width, UINT height) {
    char path[MAX_PATH + 64];
    snprintf(path, sizeof path, "%s\\%016llx_%ux%u.dds", folder, hash, width, height);
    FILE *file = fopen(path, "rb");
    if (!file) return NULL;
    DWORD head[32];
    IDirect3DTexture9 *texture = NULL;
    if (fread(head, 4, 32, file) != 32 || head[0] != 0x20534444 || head[1] != 124) goto done;
    UINT w = head[4], h = head[3], levels = head[7] ? head[7] : 1;
    D3DFORMAT format = (head[20] & 4) ? (D3DFORMAT) head[21] : D3DFMT_A8R8G8B8;
    UINT rows;
    if (!w || !h || w > 4096 || h > 4096 || !rowBytes(format, w, h, &rows)) goto done;
    if (FAILED(realCreateTexture(device, w, h, levels, 0, format, D3DPOOL_MANAGED, &texture, NULL))) {
        texture = NULL;
        goto done;
    }
    for (UINT level = 0; level < levels; level++) {
        UINT size = rowBytes(format, max(1, w >> level), max(1, h >> level), &rows);
        D3DLOCKED_RECT locked;
        int ok = SUCCEEDED(IDirect3DTexture9_LockRect(texture, level, &locked, NULL, 0));
        if (ok) {
            for (UINT y = 0; y < rows && ok; y++)
                ok = fread((char *) locked.pBits + y * locked.Pitch, 1, size, file) == size;
            realTextureUnlock ? realTextureUnlock(texture, level) : IDirect3DTexture9_UnlockRect(texture, level);
        }
        if (!ok) {
            IDirect3DTexture9_Release(texture);
            texture = NULL;
            goto done;
        }
    }
done:
    fclose(file);
    return texture;
}

/* ---- Recognising textures ---- */

static void check(IDirect3DTexture9 *texture, const char *how) {
    D3DSURFACE_DESC desc;
    UINT rows;
    if (TlsGetValue(busy) || FAILED(IDirect3DTexture9_GetLevelDesc(texture, 0, &desc))) return;
    /* Dynamic textures hold video frames; reading them back would be slow. */
    if (desc.Usage & D3DUSAGE_DYNAMIC || desc.Pool == D3DPOOL_DEFAULT) return;
    if (!logFile && !hasSize(desc.Width, desc.Height)) return;
    UINT size = rowBytes(desc.Format, desc.Width, desc.Height, &rows);
    if (!size) return;

    TlsSetValue(busy, (void *) 1);
    D3DLOCKED_RECT locked;
    if (SUCCEEDED(IDirect3DTexture9_LockRect(texture, 0, &locked, NULL, D3DLOCK_READONLY))) {
        uint64_t hash = 0xcbf29ce484222325ULL;
        for (UINT y = 0; y < rows; y++) {
            const unsigned char *row = (unsigned char *) locked.pBits + y * locked.Pitch;
            for (UINT x = 0; x < size; x++) hash = (hash ^ row[x]) * 0x100000001b3ULL;
        }
        realTextureUnlock(texture, 0);
        IDirect3DTexture9_FreePrivateData(texture, &REPLACEMENT);
        IDirect3DTexture9 *replacement = NULL;
        const char *folder = findHash(hash, desc.Width, desc.Height);
        if (folder) {
            IDirect3DDevice9 *device;
            if (SUCCEEDED(IDirect3DTexture9_GetDevice(texture, &device))) {
                replacement = load(device, folder, hash, desc.Width, desc.Height);
                IDirect3DDevice9_Release(device);
            }
            if (replacement) {
                IDirect3DTexture9_SetPrivateData(texture, &REPLACEMENT, replacement, sizeof(IUnknown *), D3DSPD_IUNKNOWN);
                IDirect3DTexture9_Release(replacement);
            }
        }
        note("%s %s %016llx %ux%u format %08x pool %d", replacement ? "REPLACED" : "seen", how, hash,
             desc.Width, desc.Height, desc.Format, desc.Pool);
    }
    TlsSetValue(busy, NULL);
}

/* The replacement of a texture, with a reference for the caller, or NULL. */
static IUnknown *replacementOf(IDirect3DBaseTexture9 *texture) {
    IUnknown *found = NULL;
    DWORD size = sizeof found;
    return SUCCEEDED(IDirect3DBaseTexture9_GetPrivateData(texture, &REPLACEMENT, &found, &size)) ? found : NULL;
}

/* ---- Hooks ---- */

static void hook(void *slotAddress, void *replacement, void *original) {
    void **slot = slotAddress, **saved = original;
    DWORD old;
    if (*slot == replacement) return;
    if (*saved && *saved != *slot) {
        note("another implementation found; left alone");
        return;
    }
    *saved = *slot;
    if (VirtualProtect(slot, sizeof *slot, PAGE_EXECUTE_READWRITE, &old)) {
        *slot = replacement;
        VirtualProtect(slot, sizeof *slot, old, &old);
    }
}

static HRESULT WINAPI textureUnlock(IDirect3DTexture9 *texture, UINT level) {
    HRESULT result = realTextureUnlock(texture, level);
    if (SUCCEEDED(result) && level == 0) check(texture, "texture");
    return result;
}

static HRESULT WINAPI surfaceUnlock(IDirect3DSurface9 *surface) {
    HRESULT result = realSurfaceUnlock(surface);
    IDirect3DTexture9 *texture;
    if (SUCCEEDED(result) && !TlsGetValue(busy)
            && SUCCEEDED(IDirect3DSurface9_GetContainer(surface, &IID_IDirect3DTexture9, (void **) &texture))) {
        D3DSURFACE_DESC part, whole;
        if (SUCCEEDED(IDirect3DSurface9_GetDesc(surface, &part))
                && SUCCEEDED(IDirect3DTexture9_GetLevelDesc(texture, 0, &whole))
                && part.Width == whole.Width && part.Height == whole.Height)
            check(texture, "surface");
        IDirect3DTexture9_Release(texture);
    }
    return result;
}

static HRESULT WINAPI createTexture(IDirect3DDevice9 *device, UINT width, UINT height, UINT levels, DWORD usage,
                                    D3DFORMAT format, D3DPOOL pool, IDirect3DTexture9 **texture, HANDLE *shared) {
    HRESULT result = realCreateTexture(device, width, height, levels, usage, format, pool, texture, shared);
    if (SUCCEEDED(result)) {
        EnterCriticalSection(&guard);
        hook(&(*texture)->lpVtbl->UnlockRect, textureUnlock, &realTextureUnlock);
        IDirect3DSurface9 *surface;
        if (SUCCEEDED(IDirect3DTexture9_GetSurfaceLevel(*texture, 0, &surface))) {
            hook(&surface->lpVtbl->UnlockRect, surfaceUnlock, &realSurfaceUnlock);
            IDirect3DSurface9_Release(surface);
        }
        LeaveCriticalSection(&guard);
    }
    return result;
}

static HRESULT WINAPI updateTexture(IDirect3DDevice9 *device, IDirect3DBaseTexture9 *from, IDirect3DBaseTexture9 *to) {
    HRESULT result = realUpdateTexture(device, from, to);
    if (SUCCEEDED(result)) {
        IUnknown *replacement = replacementOf(from);
        IDirect3DBaseTexture9_FreePrivateData(to, &REPLACEMENT);
        if (replacement) {
            IDirect3DBaseTexture9_SetPrivateData(to, &REPLACEMENT, replacement, sizeof(IUnknown *), D3DSPD_IUNKNOWN);
            IUnknown_Release(replacement);
        }
    }
    return result;
}

static HRESULT WINAPI setTexture(IDirect3DDevice9 *device, DWORD stage, IDirect3DBaseTexture9 *texture) {
    IUnknown *replacement = texture ? replacementOf(texture) : NULL;
    if (!replacement) return realSetTexture(device, stage, texture);
    HRESULT result = realSetTexture(device, stage, (IDirect3DBaseTexture9 *) replacement);
    IUnknown_Release(replacement);
    return result;
}

static HRESULT WINAPI createDevice(IDirect3D9 *d3d, UINT adapter, D3DDEVTYPE type, HWND window, DWORD flags,
                                   D3DPRESENT_PARAMETERS *parameters, IDirect3DDevice9 **device) {
    HRESULT result = realCreateDevice(d3d, adapter, type, window, flags, parameters, device);
    note("device %08lx, %d files", result, entryCount);
    if (SUCCEEDED(result)) {
        IDirect3DDevice9Vtbl *table = (*device)->lpVtbl;
        hook(&table->CreateTexture, createTexture, &realCreateTexture);
        hook(&table->UpdateTexture, updateTexture, &realUpdateTexture);
        hook(&table->SetTexture, setTexture, &realSetTexture);
    }
    return result;
}

/* ---- Exports ---- */

static FARPROC system9(const char *name) {
    if (!real) {
        char path[MAX_PATH + 16];
        GetSystemDirectoryA(path, MAX_PATH);
        strcat(path, "\\d3d9.dll");
        real = LoadLibraryA(path);
    }
    return real ? GetProcAddress(real, name) : NULL;
}

IDirect3D9 *WINAPI Direct3DCreate9(UINT version) {
    IDirect3D9 *(WINAPI *create)(UINT) = (void *) system9("Direct3DCreate9");
    IDirect3D9 *d3d = create ? create(version) : NULL;
    if (d3d) {
        EnterCriticalSection(&guard);
        static int ready;
        if (!ready) readFolders();
        ready = 1;
        if (entryCount || logFile) hook(&d3d->lpVtbl->CreateDevice, createDevice, &realCreateDevice);
        LeaveCriticalSection(&guard);
    }
    return d3d;
}

HRESULT WINAPI Direct3DCreate9Ex(UINT version, IDirect3D9Ex **d3d) {
    HRESULT (WINAPI *create)(UINT, IDirect3D9Ex **) = (void *) system9("Direct3DCreate9Ex");
    return create ? create(version, d3d) : D3DERR_NOTAVAILABLE;
}

int WINAPI D3DPERF_BeginEvent(D3DCOLOR color, LPCWSTR name) {
    int (WINAPI *call)(D3DCOLOR, LPCWSTR) = (void *) system9("D3DPERF_BeginEvent");
    return call ? call(color, name) : -1;
}

int WINAPI D3DPERF_EndEvent(void) {
    int (WINAPI *call)(void) = (void *) system9("D3DPERF_EndEvent");
    return call ? call() : -1;
}

DWORD WINAPI D3DPERF_GetStatus(void) { return 0; }
BOOL WINAPI D3DPERF_QueryRepeatFrame(void) { return FALSE; }
void WINAPI D3DPERF_SetMarker(D3DCOLOR color, LPCWSTR name) { (void) color; (void) name; }
void WINAPI D3DPERF_SetOptions(DWORD options) { (void) options; }
void WINAPI D3DPERF_SetRegion(D3DCOLOR color, LPCWSTR name) { (void) color; (void) name; }

BOOL WINAPI DllMain(HINSTANCE instance, DWORD reason, LPVOID reserved) {
    (void) reserved;
    if (reason == DLL_PROCESS_ATTACH) {
        self = instance;
        InitializeCriticalSection(&guard);
        busy = TlsAlloc();
        DisableThreadLibraryCalls(instance);
    }
    return TRUE;
}
