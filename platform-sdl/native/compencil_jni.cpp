/*
 * Copyright (c) 2026 Enaium
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

#include <jni.h>

#include <cstdint>
#include <cstdio>
#include <cstdlib>
#include <cstring>
#include <mutex>
#include <string>
#include <unordered_map>
#include <vector>

#if defined(_WIN32)
#include <windows.h>
#elif defined(__APPLE__)
#include <dlfcn.h>
#include <mach-o/dyld.h>
#include <objc/message.h>
#include <objc/runtime.h>
#else
#include <dlfcn.h>
#endif

#ifndef RTLD_NOLOAD
#define RTLD_NOLOAD 0
#endif

namespace {

using GlEnum = std::uint32_t;
using GlUint = std::uint32_t;
using GlInt = std::int32_t;
using GlSizei = std::int32_t;
using GlFloat = float;

struct Rect {
    std::int32_t x;
    std::int32_t y;
    std::int32_t width;
    std::int32_t height;
};

struct EventHeader {
    std::uint32_t type;
    std::uint32_t reserved;
    std::uint64_t timestamp;
    std::uint32_t windowId;
};

// SDL_TextEditingEvent and SDL_TextInputEvent share this prefix after the
// common event header. The compiler applies the target ABI's pointer padding.
struct TextEvent {
    EventHeader header;
    const char* text;
    std::int32_t start;
    std::int32_t length;
};

using SdlGlGetProcAddress = void* (*)(const char*);
using SdlStartTextInputWithProperties = bool (*)(void*, std::uint32_t);
using SdlSetTextInputArea = bool (*)(void*, const Rect*, int);
using SdlGetTextInputArea = bool (*)(void*, Rect*, int*);
using SdlDelay = void (*)(std::uint32_t);
using SdlDelayPrecise = bool (*)(std::uint64_t);

constexpr std::size_t kEventSize = 128;

void* sdlHandle() {
    static std::mutex lock;
    static void* handle = nullptr;
    static bool initialized = false;
    std::lock_guard<std::mutex> guard(lock);
    if (initialized) return handle;
    initialized = true;
#if defined(_WIN32)
    HMODULE module = GetModuleHandleA("sdl_jni.dll");
    if (module == nullptr) module = GetModuleHandleA("SDL3.dll");
    handle = module;
#elif defined(__APPLE__)
    const char* names[] = {"libsdl_jni.dylib", "libSDL3.dylib"};
    for (const char* name : names) {
        handle = dlopen(name, RTLD_NOW | RTLD_NOLOAD);
        if (handle != nullptr) break;
    }
    if (handle == nullptr) {
        const std::uint32_t count = _dyld_image_count();
        for (std::uint32_t index = 0; index < count; ++index) {
            const char* path = _dyld_get_image_name(index);
            if (path != nullptr && std::strstr(path, "libsdl_jni") != nullptr) {
                handle = dlopen(path, RTLD_NOW | RTLD_NOLOAD);
                if (handle != nullptr) break;
            }
        }
    }
#elif defined(__ANDROID__)
    handle = dlopen("libsdl_jni.so", RTLD_NOW);
#else
    const char* names[] = {"libsdl_jni.so", "libSDL3.so"};
    for (const char* name : names) {
        handle = dlopen(name, RTLD_NOW | RTLD_NOLOAD);
        if (handle != nullptr) break;
    }
    if (handle == nullptr) {
        std::FILE* maps = std::fopen("/proc/self/maps", "r");
        if (maps != nullptr) {
            char line[4096];
            while (std::fgets(line, sizeof(line), maps) != nullptr) {
                if (std::strstr(line, "libsdl_jni") == nullptr) continue;
                char* path = std::strstr(line, " /");
                if (path == nullptr) continue;
                ++path;
                const std::size_t length = std::strcspn(path, "\r\n");
                path[length] = '\0';
                handle = dlopen(path, RTLD_NOW | RTLD_NOLOAD);
                if (handle != nullptr) break;
            }
            std::fclose(maps);
        }
    }
#endif
    return handle;
}

void* sdlSymbol(const char* name) {
#if defined(_WIN32)
    HMODULE module = static_cast<HMODULE>(sdlHandle());
    if (module != nullptr) {
        void* address = reinterpret_cast<void*>(GetProcAddress(module, name));
        if (address != nullptr) return address;
    }
    return nullptr;
#else
    void* handle = sdlHandle();
    if (handle != nullptr) {
        void* address = dlsym(handle, name);
        if (address != nullptr) return address;
    }
    return dlsym(RTLD_DEFAULT, name);
#endif
}

template <typename T>
T sdlFunction(const char* name) {
    static std::mutex lock;
    static std::unordered_map<std::string, void*> cache;
    std::lock_guard<std::mutex> guard(lock);
    auto found = cache.find(name);
    if (found != cache.end()) return reinterpret_cast<T>(found->second);
    void* symbol = sdlSymbol(name);
    if (symbol != nullptr) cache.emplace(name, symbol);
    return reinterpret_cast<T>(symbol);
}

template <typename T>
T glFunction(const char* name) {
    static std::mutex lock;
    static std::unordered_map<std::string, void*> cache;
    std::lock_guard<std::mutex> guard(lock);
    auto found = cache.find(name);
    if (found != cache.end()) return reinterpret_cast<T>(found->second);
    auto resolve = sdlFunction<SdlGlGetProcAddress>("SDL_GL_GetProcAddress");
    void* address = resolve == nullptr ? nullptr : resolve(name);
    cache.emplace(name, address);
    return reinterpret_cast<T>(address);
}

bool requireGl(JNIEnv* env, void* address, const char* name) {
    if (address != nullptr) return true;
    env->ThrowNew(env->FindClass("java/lang/IllegalStateException"),
                  (std::string("OpenGL entry point ") + name + " is unavailable").c_str());
    return false;
}

using GetError = GlEnum (*)();
using GetString = const unsigned char* (*)(GlEnum);
using CreateShader = GlUint (*)(GlEnum);
using ShaderSource = void (*)(GlUint, GlSizei, const char* const*, const GlInt*);
using CompileShader = void (*)(GlUint);
using GetShaderiv = void (*)(GlUint, GlEnum, GlInt*);
using GetShaderInfoLog = void (*)(GlUint, GlSizei, GlSizei*, char*);
using DeleteShader = void (*)(GlUint);
using CreateProgram = GlUint (*)();
using AttachShader = void (*)(GlUint, GlUint);
using LinkProgram = void (*)(GlUint);
using GetProgramiv = void (*)(GlUint, GlEnum, GlInt*);
using GetProgramInfoLog = void (*)(GlUint, GlSizei, GlSizei*, char*);
using DeleteProgram = void (*)(GlUint);
using UseProgram = void (*)(GlUint);
using GetUniformLocation = GlInt (*)(GlUint, const char*);
using Uniform1i = void (*)(GlInt, GlInt);
using Uniform4fv = void (*)(GlInt, GlSizei, const GlFloat*);
using GenVertexArrays = void (*)(GlSizei, GlUint*);
using DeleteVertexArrays = void (*)(GlSizei, const GlUint*);
using BindVertexArray = void (*)(GlUint);
using GetIntegerv = void (*)(GlEnum, GlInt*);
using GenFramebuffers = void (*)(GlSizei, GlUint*);
using DeleteFramebuffers = void (*)(GlSizei, const GlUint*);
using BindFramebuffer = void (*)(GlEnum, GlUint);
using GenRenderbuffers = void (*)(GlSizei, GlUint*);
using DeleteRenderbuffers = void (*)(GlSizei, const GlUint*);
using BindRenderbuffer = void (*)(GlEnum, GlUint);
using RenderbufferStorage = void (*)(GlEnum, GlEnum, GlSizei, GlSizei);
using FramebufferRenderbuffer = void (*)(GlEnum, GlEnum, GlEnum, GlUint);
using FramebufferTexture2D = void (*)(GlEnum, GlEnum, GlEnum, GlUint, GlInt);
using CheckFramebufferStatus = GlEnum (*)(GlEnum);
using BlitFramebuffer = void (*)(GlInt, GlInt, GlInt, GlInt, GlInt, GlInt, GlInt, GlInt, GlEnum, GlEnum);
using GenTextures = void (*)(GlSizei, GlUint*);
using DeleteTextures = void (*)(GlSizei, const GlUint*);
using ActiveTexture = void (*)(GlEnum);
using BindTexture = void (*)(GlEnum, GlUint);
using TexParameteri = void (*)(GlEnum, GlEnum, GlInt);
using TexImage2D = void (*)(GlEnum, GlInt, GlInt, GlSizei, GlSizei, GlInt, GlEnum, GlEnum, const void*);
using Viewport = void (*)(GlInt, GlInt, GlSizei, GlSizei);
using ClearColor = void (*)(GlFloat, GlFloat, GlFloat, GlFloat);
using Clear = void (*)(GlEnum);
using Enable = void (*)(GlEnum);
using BlendFuncSeparate = void (*)(GlEnum, GlEnum, GlEnum, GlEnum);
using DrawArraysInstanced = void (*)(GlEnum, GlInt, GlSizei, GlSizei);
using ReadPixels = void (*)(GlInt, GlInt, GlSizei, GlSizei, GlEnum, GlEnum, void*);
using Flush = void (*)();
using FenceSync = void* (*)(GlEnum, GlUint);
using DeleteSync = void (*)(void*);
using ClientWaitSync = GlEnum (*)(void*, GlEnum, std::uint64_t);
using WaitSync = void (*)(void*, GlEnum, std::uint64_t);

template <typename T>
T* intArray(JNIEnv* env, jintArray array) {
    return array == nullptr ? nullptr : reinterpret_cast<T*>(env->GetIntArrayElements(array, nullptr));
}

void releaseIntArray(JNIEnv* env, jintArray array, jint* values) {
    if (array != nullptr && values != nullptr) env->ReleaseIntArrayElements(array, values, 0);
}

} // namespace


namespace {

struct GpuTransferBufferCreateInfo {
    std::uint32_t usage;
    std::uint32_t size;
    std::uint32_t props;
};

struct GpuTransferBufferLocation {
    void* transfer_buffer;
    std::uint32_t offset;
};

struct GpuBufferRegion {
    void* buffer;
    std::uint32_t offset;
    std::uint32_t size;
};

struct GpuTextureTransferInfo {
    void* transfer_buffer;
    std::uint32_t offset;
    std::uint32_t pixels_per_row;
    std::uint32_t rows_per_layer;
};

struct GpuTextureRegion {
    void* texture;
    std::uint32_t mip_level;
    std::uint32_t layer;
    std::uint32_t x;
    std::uint32_t y;
    std::uint32_t z;
    std::uint32_t w;
    std::uint32_t h;
    std::uint32_t d;
};

struct GpuUploadApi {
    using CreateTransfer = void* (*)(void*, const GpuTransferBufferCreateInfo*);
    using ReleaseTransfer = void (*)(void*, void*);
    using MapTransfer = void* (*)(void*, void*, bool);
    using UnmapTransfer = void (*)(void*, void*);
    using BeginCopyPass = void* (*)(void*);
    using EndCopyPass = void (*)(void*);
    using UploadBuffer = void (*)(void*, const GpuTransferBufferLocation*, const GpuBufferRegion*, bool);
    using UploadTexture = void (*)(void*, const GpuTextureTransferInfo*, const GpuTextureRegion*, bool);
    using WaitIdle = bool (*)(void*);

    CreateTransfer createTransfer = nullptr;
    ReleaseTransfer releaseTransfer = nullptr;
    MapTransfer mapTransfer = nullptr;
    UnmapTransfer unmapTransfer = nullptr;
    BeginCopyPass beginCopyPass = nullptr;
    EndCopyPass endCopyPass = nullptr;
    UploadBuffer uploadBuffer = nullptr;
    UploadTexture uploadTexture = nullptr;
    WaitIdle waitIdle = nullptr;
    bool available = false;
};

const GpuUploadApi& gpuUploadApi() {
    static const GpuUploadApi api = [] {
        GpuUploadApi value;
        value.createTransfer = sdlFunction<GpuUploadApi::CreateTransfer>("SDL_CreateGPUTransferBuffer");
        value.releaseTransfer = sdlFunction<GpuUploadApi::ReleaseTransfer>("SDL_ReleaseGPUTransferBuffer");
        value.mapTransfer = sdlFunction<GpuUploadApi::MapTransfer>("SDL_MapGPUTransferBuffer");
        value.unmapTransfer = sdlFunction<GpuUploadApi::UnmapTransfer>("SDL_UnmapGPUTransferBuffer");
        value.beginCopyPass = sdlFunction<GpuUploadApi::BeginCopyPass>("SDL_BeginGPUCopyPass");
        value.endCopyPass = sdlFunction<GpuUploadApi::EndCopyPass>("SDL_EndGPUCopyPass");
        value.uploadBuffer = sdlFunction<GpuUploadApi::UploadBuffer>("SDL_UploadToGPUBuffer");
        value.uploadTexture = sdlFunction<GpuUploadApi::UploadTexture>("SDL_UploadToGPUTexture");
        value.waitIdle = sdlFunction<GpuUploadApi::WaitIdle>("SDL_WaitForGPUIdle");
        value.available = value.createTransfer != nullptr && value.releaseTransfer != nullptr &&
            value.mapTransfer != nullptr && value.unmapTransfer != nullptr &&
            value.beginCopyPass != nullptr && value.endCopyPass != nullptr &&
            value.uploadBuffer != nullptr && value.uploadTexture != nullptr;
        return value;
    }();
    return api;
}

struct GpuUploadSlot {
    void* transfer = nullptr;
    std::uint32_t capacity = 0;
    std::uint32_t cursor = 0;
    std::vector<void*> retired;

    void releaseRetired(const GpuUploadApi& api, void* device) {
        for (void* handle : retired) {
            if (handle != nullptr) api.releaseTransfer(device, handle);
        }
        retired.clear();
    }

    void releaseAll(const GpuUploadApi& api, void* device) {
        releaseRetired(api, device);
        if (transfer != nullptr) {
            api.releaseTransfer(device, transfer);
            transfer = nullptr;
        }
        capacity = 0;
        cursor = 0;
    }
};

struct GpuUploadDeviceState {
    GpuUploadSlot slots[4];
};

std::mutex gpuUploadMutex;
std::unordered_map<void*, GpuUploadDeviceState> gpuUploadStates;

bool gpuUploadPrepare(
    const GpuUploadApi& api,
    void* device,
    int slotIndex,
    std::uint32_t length,
    std::uint32_t& outOffset,
    void*& outTransfer
) {
    if (!api.available || device == nullptr || length == 0) return false;
    if (slotIndex < 0 || slotIndex >= 4) slotIndex = 0;
    auto& slot = gpuUploadStates[device].slots[slotIndex];
    std::uint32_t offset = (slot.cursor + 255u) & ~255u;
    if (slot.transfer == nullptr || offset > slot.capacity || length > slot.capacity - offset) {
        std::uint32_t nextCapacity = 262144;
        while (nextCapacity < length) {
            if (nextCapacity >= (1u << 30)) return false;
            nextCapacity <<= 1;
        }
        GpuTransferBufferCreateInfo info{};
        info.usage = 0; // SDL_GPU_TRANSFERBUFFERUSAGE_UPLOAD
        info.size = nextCapacity;
        info.props = 0;
        void* next = api.createTransfer(device, &info);
        if (next == nullptr) return false;
        if (slot.transfer != nullptr) slot.retired.push_back(slot.transfer);
        slot.transfer = next;
        slot.capacity = nextCapacity;
        slot.cursor = 0;
        offset = 0;
    }
    slot.cursor = offset + length;
    outOffset = offset;
    outTransfer = slot.transfer;
    return true;
}

} // namespace

extern "C" {

#define COMPENCIL_JNI(name) JNIEXPORT JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_##name

JNIEXPORT jint JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_glGetError(JNIEnv* env, jclass) {
    auto function = glFunction<GetError>("glGetError");
    if (!requireGl(env, reinterpret_cast<void*>(function), "glGetError")) return 0;
    return function();
}

JNIEXPORT jstring JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_glGetString(JNIEnv* env, jclass, jint parameter) {
    auto function = glFunction<GetString>("glGetString");
    if (!requireGl(env, reinterpret_cast<void*>(function), "glGetString")) return nullptr;
    const unsigned char* value = function(static_cast<GlEnum>(parameter));
    return value == nullptr ? nullptr : env->NewStringUTF(reinterpret_cast<const char*>(value));
}

JNIEXPORT jint JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_glCreateShader(JNIEnv* env, jclass, jint type) {
    auto function = glFunction<CreateShader>("glCreateShader");
    if (!requireGl(env, reinterpret_cast<void*>(function), "glCreateShader")) return 0;
    return static_cast<jint>(function(static_cast<GlEnum>(type)));
}

JNIEXPORT void JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_glShaderSource(
    JNIEnv* env, jclass, jint shader, jstring source) {
    auto function = glFunction<ShaderSource>("glShaderSource");
    if (!requireGl(env, reinterpret_cast<void*>(function), "glShaderSource")) return;
    const char* text = source == nullptr ? nullptr : env->GetStringUTFChars(source, nullptr);
    const char* strings[1] = {text};
    function(static_cast<GlUint>(shader), 1, strings, nullptr);
    if (text != nullptr) env->ReleaseStringUTFChars(source, text);
}

JNIEXPORT void JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_glCompileShader(JNIEnv* env, jclass, jint shader) {
    auto function = glFunction<CompileShader>("glCompileShader");
    if (!requireGl(env, reinterpret_cast<void*>(function), "glCompileShader")) return;
    function(static_cast<GlUint>(shader));
}

JNIEXPORT void JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_glGetShaderiv(
    JNIEnv* env, jclass, jint shader, jint parameter, jintArray value) {
    auto function = glFunction<GetShaderiv>("glGetShaderiv");
    if (!requireGl(env, reinterpret_cast<void*>(function), "glGetShaderiv")) return;
    auto values = intArray<GlInt>(env, value);
    function(static_cast<GlUint>(shader), static_cast<GlEnum>(parameter), values);
    releaseIntArray(env, value, values);
}

JNIEXPORT void JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_glGetShaderInfoLog(
    JNIEnv* env, jclass, jint shader, jint size, jintArray length, jbyteArray log) {
    auto function = glFunction<GetShaderInfoLog>("glGetShaderInfoLog");
    if (!requireGl(env, reinterpret_cast<void*>(function), "glGetShaderInfoLog")) return;
    auto lengths = intArray<GlSizei>(env, length);
    auto logs = log == nullptr ? nullptr : reinterpret_cast<char*>(env->GetByteArrayElements(log, nullptr));
    function(static_cast<GlUint>(shader), static_cast<GlSizei>(size), lengths, logs);
    releaseIntArray(env, length, lengths);
    if (log != nullptr && logs != nullptr) env->ReleaseByteArrayElements(log, reinterpret_cast<jbyte*>(logs), 0);
}

JNIEXPORT void JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_glDeleteShader(JNIEnv* env, jclass, jint shader) {
    auto function = glFunction<DeleteShader>("glDeleteShader");
    if (!requireGl(env, reinterpret_cast<void*>(function), "glDeleteShader")) return;
    function(static_cast<GlUint>(shader));
}

JNIEXPORT jint JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_glCreateProgram(JNIEnv* env, jclass) {
    auto function = glFunction<CreateProgram>("glCreateProgram");
    if (!requireGl(env, reinterpret_cast<void*>(function), "glCreateProgram")) return 0;
    return static_cast<jint>(function());
}

JNIEXPORT void JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_glAttachShader(
    JNIEnv* env, jclass, jint program, jint shader) {
    auto function = glFunction<AttachShader>("glAttachShader");
    if (!requireGl(env, reinterpret_cast<void*>(function), "glAttachShader")) return;
    function(static_cast<GlUint>(program), static_cast<GlUint>(shader));
}

JNIEXPORT void JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_glLinkProgram(JNIEnv* env, jclass, jint program) {
    auto function = glFunction<LinkProgram>("glLinkProgram");
    if (!requireGl(env, reinterpret_cast<void*>(function), "glLinkProgram")) return;
    function(static_cast<GlUint>(program));
}

JNIEXPORT void JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_glGetProgramiv(
    JNIEnv* env, jclass, jint program, jint parameter, jintArray value) {
    auto function = glFunction<GetProgramiv>("glGetProgramiv");
    if (!requireGl(env, reinterpret_cast<void*>(function), "glGetProgramiv")) return;
    auto values = intArray<GlInt>(env, value);
    function(static_cast<GlUint>(program), static_cast<GlEnum>(parameter), values);
    releaseIntArray(env, value, values);
}

JNIEXPORT void JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_glGetProgramInfoLog(
    JNIEnv* env, jclass, jint program, jint size, jintArray length, jbyteArray log) {
    auto function = glFunction<GetProgramInfoLog>("glGetProgramInfoLog");
    if (!requireGl(env, reinterpret_cast<void*>(function), "glGetProgramInfoLog")) return;
    auto lengths = intArray<GlSizei>(env, length);
    auto logs = log == nullptr ? nullptr : reinterpret_cast<char*>(env->GetByteArrayElements(log, nullptr));
    function(static_cast<GlUint>(program), static_cast<GlSizei>(size), lengths, logs);
    releaseIntArray(env, length, lengths);
    if (log != nullptr && logs != nullptr) env->ReleaseByteArrayElements(log, reinterpret_cast<jbyte*>(logs), 0);
}

JNIEXPORT void JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_glDeleteProgram(JNIEnv* env, jclass, jint program) {
    auto function = glFunction<DeleteProgram>("glDeleteProgram");
    if (!requireGl(env, reinterpret_cast<void*>(function), "glDeleteProgram")) return;
    function(static_cast<GlUint>(program));
}

JNIEXPORT void JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_glUseProgram(JNIEnv* env, jclass, jint program) {
    auto function = glFunction<UseProgram>("glUseProgram");
    if (!requireGl(env, reinterpret_cast<void*>(function), "glUseProgram")) return;
    function(static_cast<GlUint>(program));
}

JNIEXPORT jint JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_glGetUniformLocation(
    JNIEnv* env, jclass, jint program, jstring name) {
    auto function = glFunction<GetUniformLocation>("glGetUniformLocation");
    if (!requireGl(env, reinterpret_cast<void*>(function), "glGetUniformLocation")) return -1;
    const char* text = name == nullptr ? nullptr : env->GetStringUTFChars(name, nullptr);
    jint location = static_cast<jint>(function(static_cast<GlUint>(program), text));
    if (text != nullptr) env->ReleaseStringUTFChars(name, text);
    return location;
}

JNIEXPORT void JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_glUniform1i(
    JNIEnv* env, jclass, jint location, jint value) {
    auto function = glFunction<Uniform1i>("glUniform1i");
    if (!requireGl(env, reinterpret_cast<void*>(function), "glUniform1i")) return;
    function(static_cast<GlInt>(location), static_cast<GlInt>(value));
}

JNIEXPORT void JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_glUniform4fv(
    JNIEnv* env, jclass, jint location, jint count, jfloatArray values) {
    auto function = glFunction<Uniform4fv>("glUniform4fv");
    if (!requireGl(env, reinterpret_cast<void*>(function), "glUniform4fv")) return;
    auto data = values == nullptr ? nullptr : env->GetFloatArrayElements(values, nullptr);
    function(static_cast<GlInt>(location), static_cast<GlSizei>(count), data);
    if (values != nullptr && data != nullptr) env->ReleaseFloatArrayElements(values, data, 0);
}

JNIEXPORT void JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_glGenVertexArrays(
    JNIEnv* env, jclass, jint count, jintArray names) {
    auto function = glFunction<GenVertexArrays>("glGenVertexArrays");
    if (!requireGl(env, reinterpret_cast<void*>(function), "glGenVertexArrays")) return;
    auto data = intArray<GlUint>(env, names);
    function(static_cast<GlSizei>(count), data);
    releaseIntArray(env, names, reinterpret_cast<jint*>(data));
}

JNIEXPORT void JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_glDeleteVertexArrays(
    JNIEnv* env, jclass, jint count, jintArray names) {
    auto function = glFunction<DeleteVertexArrays>("glDeleteVertexArrays");
    if (!requireGl(env, reinterpret_cast<void*>(function), "glDeleteVertexArrays")) return;
    auto data = intArray<GlUint>(env, names);
    function(static_cast<GlSizei>(count), data);
    if (names != nullptr && data != nullptr) env->ReleaseIntArrayElements(names, reinterpret_cast<jint*>(data), JNI_ABORT);
}

JNIEXPORT void JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_glBindVertexArray(JNIEnv* env, jclass, jint name) {
    auto function = glFunction<BindVertexArray>("glBindVertexArray");
    if (!requireGl(env, reinterpret_cast<void*>(function), "glBindVertexArray")) return;
    function(static_cast<GlUint>(name));
}

JNIEXPORT void JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_glGetIntegerv(
    JNIEnv* env, jclass, jint parameter, jintArray value) {
    auto function = glFunction<GetIntegerv>("glGetIntegerv");
    if (!requireGl(env, reinterpret_cast<void*>(function), "glGetIntegerv")) return;
    auto values = intArray<GlInt>(env, value);
    function(static_cast<GlEnum>(parameter), values);
    releaseIntArray(env, value, values);
}

JNIEXPORT void JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_glGenFramebuffers(
    JNIEnv* env, jclass, jint count, jintArray names) {
    auto function = glFunction<GenFramebuffers>("glGenFramebuffers");
    if (!requireGl(env, reinterpret_cast<void*>(function), "glGenFramebuffers")) return;
    auto data = intArray<GlUint>(env, names);
    function(static_cast<GlSizei>(count), data);
    releaseIntArray(env, names, reinterpret_cast<jint*>(data));
}

JNIEXPORT void JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_glDeleteFramebuffers(
    JNIEnv* env, jclass, jint count, jintArray names) {
    auto function = glFunction<DeleteFramebuffers>("glDeleteFramebuffers");
    if (!requireGl(env, reinterpret_cast<void*>(function), "glDeleteFramebuffers")) return;
    auto data = intArray<GlUint>(env, names);
    function(static_cast<GlSizei>(count), data);
    if (names != nullptr && data != nullptr) env->ReleaseIntArrayElements(names, reinterpret_cast<jint*>(data), JNI_ABORT);
}

JNIEXPORT void JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_glBindFramebuffer(
    JNIEnv* env, jclass, jint target, jint name) {
    auto function = glFunction<BindFramebuffer>("glBindFramebuffer");
    if (!requireGl(env, reinterpret_cast<void*>(function), "glBindFramebuffer")) return;
    function(static_cast<GlEnum>(target), static_cast<GlUint>(name));
}

JNIEXPORT void JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_glGenRenderbuffers(
    JNIEnv* env, jclass, jint count, jintArray names) {
    auto function = glFunction<GenRenderbuffers>("glGenRenderbuffers");
    if (!requireGl(env, reinterpret_cast<void*>(function), "glGenRenderbuffers")) return;
    auto data = intArray<GlUint>(env, names);
    function(static_cast<GlSizei>(count), data);
    releaseIntArray(env, names, reinterpret_cast<jint*>(data));
}

JNIEXPORT void JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_glDeleteRenderbuffers(
    JNIEnv* env, jclass, jint count, jintArray names) {
    auto function = glFunction<DeleteRenderbuffers>("glDeleteRenderbuffers");
    if (!requireGl(env, reinterpret_cast<void*>(function), "glDeleteRenderbuffers")) return;
    auto data = intArray<GlUint>(env, names);
    function(static_cast<GlSizei>(count), data);
    if (names != nullptr && data != nullptr) env->ReleaseIntArrayElements(names, reinterpret_cast<jint*>(data), JNI_ABORT);
}

JNIEXPORT void JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_glBindRenderbuffer(
    JNIEnv* env, jclass, jint target, jint name) {
    auto function = glFunction<BindRenderbuffer>("glBindRenderbuffer");
    if (!requireGl(env, reinterpret_cast<void*>(function), "glBindRenderbuffer")) return;
    function(static_cast<GlEnum>(target), static_cast<GlUint>(name));
}

JNIEXPORT void JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_glRenderbufferStorage(
    JNIEnv* env, jclass, jint target, jint format, jint width, jint height) {
    auto function = glFunction<RenderbufferStorage>("glRenderbufferStorage");
    if (!requireGl(env, reinterpret_cast<void*>(function), "glRenderbufferStorage")) return;
    function(static_cast<GlEnum>(target), static_cast<GlEnum>(format),
             static_cast<GlSizei>(width), static_cast<GlSizei>(height));
}

JNIEXPORT void JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_glFramebufferRenderbuffer(
    JNIEnv* env, jclass, jint target, jint attachment, jint renderbufferTarget, jint name) {
    auto function = glFunction<FramebufferRenderbuffer>("glFramebufferRenderbuffer");
    if (!requireGl(env, reinterpret_cast<void*>(function), "glFramebufferRenderbuffer")) return;
    function(static_cast<GlEnum>(target), static_cast<GlEnum>(attachment),
             static_cast<GlEnum>(renderbufferTarget), static_cast<GlUint>(name));
}

JNIEXPORT void JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_glFramebufferTexture2D(
    JNIEnv* env, jclass, jint target, jint attachment, jint textureTarget, jint texture, jint level) {
    auto function = glFunction<FramebufferTexture2D>("glFramebufferTexture2D");
    if (!requireGl(env, reinterpret_cast<void*>(function), "glFramebufferTexture2D")) return;
    function(static_cast<GlEnum>(target), static_cast<GlEnum>(attachment), static_cast<GlEnum>(textureTarget),
             static_cast<GlUint>(texture), static_cast<GlInt>(level));
}

JNIEXPORT jint JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_glCheckFramebufferStatus(
    JNIEnv* env, jclass, jint target) {
    auto function = glFunction<CheckFramebufferStatus>("glCheckFramebufferStatus");
    if (!requireGl(env, reinterpret_cast<void*>(function), "glCheckFramebufferStatus")) return 0;
    return static_cast<jint>(function(static_cast<GlEnum>(target)));
}

JNIEXPORT void JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_glBlitFramebuffer(
    JNIEnv* env, jclass, jint sx0, jint sy0, jint sx1, jint sy1,
    jint dx0, jint dy0, jint dx1, jint dy1, jint mask, jint filter) {
    auto function = glFunction<BlitFramebuffer>("glBlitFramebuffer");
    if (!requireGl(env, reinterpret_cast<void*>(function), "glBlitFramebuffer")) return;
    function(sx0, sy0, sx1, sy1, dx0, dy0, dx1, dy1,
             static_cast<GlEnum>(mask), static_cast<GlEnum>(filter));
}

JNIEXPORT void JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_glGenTextures(
    JNIEnv* env, jclass, jint count, jintArray names) {
    auto function = glFunction<GenTextures>("glGenTextures");
    if (!requireGl(env, reinterpret_cast<void*>(function), "glGenTextures")) return;
    auto data = intArray<GlUint>(env, names);
    function(static_cast<GlSizei>(count), data);
    releaseIntArray(env, names, reinterpret_cast<jint*>(data));
}

JNIEXPORT void JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_glDeleteTextures(
    JNIEnv* env, jclass, jint count, jintArray names) {
    auto function = glFunction<DeleteTextures>("glDeleteTextures");
    if (!requireGl(env, reinterpret_cast<void*>(function), "glDeleteTextures")) return;
    auto data = intArray<GlUint>(env, names);
    function(static_cast<GlSizei>(count), data);
    if (names != nullptr && data != nullptr) env->ReleaseIntArrayElements(names, reinterpret_cast<jint*>(data), JNI_ABORT);
}

JNIEXPORT void JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_glActiveTexture(JNIEnv* env, jclass, jint unit) {
    auto function = glFunction<ActiveTexture>("glActiveTexture");
    if (!requireGl(env, reinterpret_cast<void*>(function), "glActiveTexture")) return;
    function(static_cast<GlEnum>(unit));
}

JNIEXPORT void JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_glBindTexture(
    JNIEnv* env, jclass, jint target, jint name) {
    auto function = glFunction<BindTexture>("glBindTexture");
    if (!requireGl(env, reinterpret_cast<void*>(function), "glBindTexture")) return;
    function(static_cast<GlEnum>(target), static_cast<GlUint>(name));
}

JNIEXPORT void JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_glTexParameteri(
    JNIEnv* env, jclass, jint target, jint parameter, jint value) {
    auto function = glFunction<TexParameteri>("glTexParameteri");
    if (!requireGl(env, reinterpret_cast<void*>(function), "glTexParameteri")) return;
    function(static_cast<GlEnum>(target), static_cast<GlEnum>(parameter), static_cast<GlInt>(value));
}

JNIEXPORT void JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_glTexImage2D(
    JNIEnv* env, jclass, jint target, jint level, jint format, jint width, jint height,
    jint border, jint pixelFormat, jint type, jbyteArray pixels) {
    auto function = glFunction<TexImage2D>("glTexImage2D");
    if (!requireGl(env, reinterpret_cast<void*>(function), "glTexImage2D")) return;
    auto data = pixels == nullptr ? nullptr : env->GetByteArrayElements(pixels, nullptr);
    function(static_cast<GlEnum>(target), static_cast<GlInt>(level), static_cast<GlInt>(format),
             static_cast<GlSizei>(width), static_cast<GlSizei>(height), static_cast<GlInt>(border),
             static_cast<GlEnum>(pixelFormat), static_cast<GlEnum>(type), data);
    if (pixels != nullptr && data != nullptr) env->ReleaseByteArrayElements(pixels, data, JNI_ABORT);
}

JNIEXPORT void JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_glTexImage2DEmpty(
    JNIEnv* env, jclass, jint target, jint level, jint format, jint width, jint height,
    jint border, jint pixelFormat, jint type) {
    auto function = glFunction<TexImage2D>("glTexImage2D");
    if (!requireGl(env, reinterpret_cast<void*>(function), "glTexImage2D")) return;
    function(static_cast<GlEnum>(target), static_cast<GlInt>(level), static_cast<GlInt>(format),
             static_cast<GlSizei>(width), static_cast<GlSizei>(height), static_cast<GlInt>(border),
             static_cast<GlEnum>(pixelFormat), static_cast<GlEnum>(type), nullptr);
}

JNIEXPORT void JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_glViewport(
    JNIEnv* env, jclass, jint x, jint y, jint width, jint height) {
    auto function = glFunction<Viewport>("glViewport");
    if (!requireGl(env, reinterpret_cast<void*>(function), "glViewport")) return;
    function(static_cast<GlInt>(x), static_cast<GlInt>(y), static_cast<GlSizei>(width), static_cast<GlSizei>(height));
}

JNIEXPORT void JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_glClearColor(
    JNIEnv* env, jclass, jfloat r, jfloat g, jfloat b, jfloat a) {
    auto function = glFunction<ClearColor>("glClearColor");
    if (!requireGl(env, reinterpret_cast<void*>(function), "glClearColor")) return;
    function(r, g, b, a);
}

JNIEXPORT void JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_glClear(JNIEnv* env, jclass, jint mask) {
    auto function = glFunction<Clear>("glClear");
    if (!requireGl(env, reinterpret_cast<void*>(function), "glClear")) return;
    function(static_cast<GlEnum>(mask));
}

JNIEXPORT void JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_glEnable(JNIEnv* env, jclass, jint cap) {
    auto function = glFunction<Enable>("glEnable");
    if (!requireGl(env, reinterpret_cast<void*>(function), "glEnable")) return;
    function(static_cast<GlEnum>(cap));
}

JNIEXPORT void JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_glBlendFuncSeparate(
    JNIEnv* env, jclass, jint src, jint dst, jint srcAlpha, jint dstAlpha) {
    auto function = glFunction<BlendFuncSeparate>("glBlendFuncSeparate");
    if (!requireGl(env, reinterpret_cast<void*>(function), "glBlendFuncSeparate")) return;
    function(static_cast<GlEnum>(src), static_cast<GlEnum>(dst),
             static_cast<GlEnum>(srcAlpha), static_cast<GlEnum>(dstAlpha));
}

JNIEXPORT void JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_glDrawArraysInstanced(
    JNIEnv* env, jclass, jint mode, jint first, jint count, jint instances) {
    auto function = glFunction<DrawArraysInstanced>("glDrawArraysInstanced");
    if (!requireGl(env, reinterpret_cast<void*>(function), "glDrawArraysInstanced")) return;
    function(static_cast<GlEnum>(mode), static_cast<GlInt>(first),
             static_cast<GlSizei>(count), static_cast<GlSizei>(instances));
}

JNIEXPORT void JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_glReadPixels(
    JNIEnv* env, jclass, jint x, jint y, jint width, jint height, jint format, jint type, jbyteArray pixels) {
    auto function = glFunction<ReadPixels>("glReadPixels");
    if (!requireGl(env, reinterpret_cast<void*>(function), "glReadPixels")) return;
    auto data = pixels == nullptr ? nullptr : env->GetByteArrayElements(pixels, nullptr);
    function(static_cast<GlInt>(x), static_cast<GlInt>(y), static_cast<GlSizei>(width), static_cast<GlSizei>(height),
             static_cast<GlEnum>(format), static_cast<GlEnum>(type), data);
    if (pixels != nullptr && data != nullptr) env->ReleaseByteArrayElements(pixels, data, 0);
}

JNIEXPORT void JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_glFlush(JNIEnv* env, jclass) {
    auto function = glFunction<Flush>("glFlush");
    if (!requireGl(env, reinterpret_cast<void*>(function), "glFlush")) return;
    function();
}

JNIEXPORT jlong JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_glFenceSync(
    JNIEnv* env, jclass, jint condition, jint flags) {
    auto function = glFunction<FenceSync>("glFenceSync");
    if (!requireGl(env, reinterpret_cast<void*>(function), "glFenceSync")) return 0;
    void* sync = function(static_cast<GlEnum>(condition), static_cast<GlUint>(flags));
    return static_cast<jlong>(reinterpret_cast<std::uintptr_t>(sync));
}

JNIEXPORT void JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_glDeleteSync(
    JNIEnv* env, jclass, jlong sync) {
    auto function = glFunction<DeleteSync>("glDeleteSync");
    if (!requireGl(env, reinterpret_cast<void*>(function), "glDeleteSync")) return;
    function(reinterpret_cast<void*>(static_cast<std::uintptr_t>(sync)));
}

JNIEXPORT jint JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_glClientWaitSync(
    JNIEnv* env, jclass, jlong sync, jint flags, jlong timeout) {
    auto function = glFunction<ClientWaitSync>("glClientWaitSync");
    if (!requireGl(env, reinterpret_cast<void*>(function), "glClientWaitSync")) return 0;
    return static_cast<jint>(function(
        reinterpret_cast<void*>(static_cast<std::uintptr_t>(sync)),
        static_cast<GlEnum>(flags),
        static_cast<std::uint64_t>(timeout)));
}

JNIEXPORT jboolean JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_glWaitSync(
    JNIEnv*, jclass, jlong sync, jint flags, jlong timeout) {
    auto function = glFunction<WaitSync>("glWaitSync");
    if (function == nullptr) return JNI_FALSE;
    function(
        reinterpret_cast<void*>(static_cast<std::uintptr_t>(sync)),
        static_cast<GlEnum>(flags),
        static_cast<std::uint64_t>(timeout));
    return JNI_TRUE;
}

JNIEXPORT jboolean JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_startTextInputWithProperties(
    JNIEnv*, jclass, jlong window, jint properties) {
    auto function = sdlFunction<SdlStartTextInputWithProperties>("SDL_StartTextInputWithProperties");
    if (function == nullptr) return JNI_FALSE;
    return function(reinterpret_cast<void*>(window), static_cast<std::uint32_t>(properties)) ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jboolean JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_setTextInputArea(
    JNIEnv* env, jclass, jlong window, jintArray area, jint cursor) {
    auto function = sdlFunction<SdlSetTextInputArea>("SDL_SetTextInputArea");
    if (function == nullptr) return JNI_FALSE;
    if (area == nullptr) return function(reinterpret_cast<void*>(window), nullptr, 0) ? JNI_TRUE : JNI_FALSE;
    jint values[4] = {0, 0, 0, 0};
    if (env->GetArrayLength(area) < 4) return JNI_FALSE;
    env->GetIntArrayRegion(area, 0, 4, values);
    Rect rect{values[0], values[1], values[2], values[3]};
    return function(reinterpret_cast<void*>(window), &rect, cursor) ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jboolean JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_getTextInputArea(
    JNIEnv* env, jclass, jlong window, jintArray area, jintArray cursor) {
    auto function = sdlFunction<SdlGetTextInputArea>("SDL_GetTextInputArea");
    if (function == nullptr || area == nullptr || cursor == nullptr) return JNI_FALSE;
    Rect rect{0, 0, 0, 0};
    int caret = 0;
    if (!function(reinterpret_cast<void*>(window), &rect, &caret)) return JNI_FALSE;
    jint values[4] = {rect.x, rect.y, rect.width, rect.height};
    if (env->GetArrayLength(area) < 4 || env->GetArrayLength(cursor) < 1) return JNI_FALSE;
    env->SetIntArrayRegion(area, 0, 4, values);
    env->SetIntArrayRegion(cursor, 0, 1, &caret);
    return JNI_TRUE;
}

#if defined(__APPLE__)
namespace {
id macSharedApplication() {
    const auto applicationClass = objc_getClass("NSApplication");
    if (applicationClass == nullptr) return nil;
    using SharedApplication = id (*)(id, SEL);
    return reinterpret_cast<SharedApplication>(objc_msgSend)(
        reinterpret_cast<id>(applicationClass), sel_registerName("sharedApplication"));
}
}
#endif

JNIEXPORT jboolean JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_hideMacApplication(
    JNIEnv*, jclass) {
#if defined(__APPLE__)
    id application = macSharedApplication();
    if (application == nil) return JNI_FALSE;
    using Hide = void (*)(id, SEL, id);
    reinterpret_cast<Hide>(objc_msgSend)(application, sel_registerName("hide:"), nil);
    return JNI_TRUE;
#else
    return JNI_FALSE;
#endif
}

JNIEXPORT jboolean JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_isMacApplicationHidden(
    JNIEnv*, jclass) {
#if defined(__APPLE__)
    id application = macSharedApplication();
    if (application == nil) return JNI_FALSE;
    using IsHidden = bool (*)(id, SEL);
    return reinterpret_cast<IsHidden>(objc_msgSend)(application, sel_registerName("isHidden"))
        ? JNI_TRUE : JNI_FALSE;
#else
    return JNI_FALSE;
#endif
}

JNIEXPORT jboolean JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_delayPrecise(
    JNIEnv*, jclass, jlong nanos) {
    auto function = sdlFunction<SdlDelayPrecise>("SDL_DelayPrecise");
    if (function != nullptr) {
        function(static_cast<std::uint64_t>(nanos));
        return JNI_TRUE;
    }
    auto delay = sdlFunction<SdlDelay>("SDL_Delay");
    if (delay == nullptr) return JNI_FALSE;
    delay(static_cast<std::uint32_t>((nanos + 999999) / 1000000));
    return JNI_TRUE;
}

JNIEXPORT jint JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_eventInt(
    JNIEnv*, jclass, jlong event, jint offset) {
    return *reinterpret_cast<const jint*>(static_cast<const std::uint8_t*>(reinterpret_cast<const void*>(event)) + offset);
}

JNIEXPORT jlong JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_eventLong(
    JNIEnv*, jclass, jlong event, jint offset) {
    return *reinterpret_cast<const jlong*>(static_cast<const std::uint8_t*>(reinterpret_cast<const void*>(event)) + offset);
}

JNIEXPORT jfloat JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_eventFloat(
    JNIEnv*, jclass, jlong event, jint offset) {
    return *reinterpret_cast<const jfloat*>(static_cast<const std::uint8_t*>(reinterpret_cast<const void*>(event)) + offset);
}

JNIEXPORT jbyte JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_eventByte(
    JNIEnv*, jclass, jlong event, jint offset) {
    return *reinterpret_cast<const jbyte*>(static_cast<const std::uint8_t*>(reinterpret_cast<const void*>(event)) + offset);
}

JNIEXPORT jbyteArray JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_eventTextUtf8(
    JNIEnv* env, jclass, jlong event) {
    const char* text = reinterpret_cast<const TextEvent*>(reinterpret_cast<const void*>(event))->text;
    if (text == nullptr) return nullptr;
    const std::size_t length = std::strlen(text);
    jbyteArray result = env->NewByteArray(static_cast<jsize>(length));
    if (result != nullptr && length > 0) {
        env->SetByteArrayRegion(result, 0, static_cast<jsize>(length), reinterpret_cast<const jbyte*>(text));
    }
    return result;
}

JNIEXPORT jint JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_eventTextStart(
    JNIEnv*, jclass, jlong event) {
    return reinterpret_cast<const TextEvent*>(reinterpret_cast<const void*>(event))->start;
}

JNIEXPORT jint JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_eventTextLength(
    JNIEnv*, jclass, jlong event) {
    return reinterpret_cast<const TextEvent*>(reinterpret_cast<const void*>(event))->length;
}

JNIEXPORT void JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_eventSetTextStart(
    JNIEnv*, jclass, jlong event, jint value) {
    reinterpret_cast<TextEvent*>(reinterpret_cast<void*>(event))->start = value;
}

JNIEXPORT void JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_eventSetTextLength(
    JNIEnv*, jclass, jlong event, jint value) {
    reinterpret_cast<TextEvent*>(reinterpret_cast<void*>(event))->length = value;
}

JNIEXPORT void JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_eventClear(
    JNIEnv*, jclass, jlong event, jint size) {
    std::memset(reinterpret_cast<void*>(event), 0, static_cast<std::size_t>(size));
}

JNIEXPORT void JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_eventSetInt(
    JNIEnv*, jclass, jlong event, jint offset, jint value) {
    *reinterpret_cast<jint*>(static_cast<std::uint8_t*>(reinterpret_cast<void*>(event)) + offset) = value;
}

JNIEXPORT void JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_eventSetLong(
    JNIEnv*, jclass, jlong event, jint offset, jlong value) {
    *reinterpret_cast<jlong*>(static_cast<std::uint8_t*>(reinterpret_cast<void*>(event)) + offset) = value;
}

JNIEXPORT void JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_eventSetFloat(
    JNIEnv*, jclass, jlong event, jint offset, jfloat value) {
    *reinterpret_cast<jfloat*>(static_cast<std::uint8_t*>(reinterpret_cast<void*>(event)) + offset) = value;
}

JNIEXPORT void JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_eventSetByte(
    JNIEnv*, jclass, jlong event, jint offset, jbyte value) {
    *reinterpret_cast<jbyte*>(static_cast<std::uint8_t*>(reinterpret_cast<void*>(event)) + offset) = value;
}

JNIEXPORT jlong JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_eventSetTextUtf8(
    JNIEnv* env, jclass, jlong event, jbyteArray text) {
    if (text == nullptr) return 0;
    const jsize length = env->GetArrayLength(text);
    char* buffer = static_cast<char*>(std::malloc(static_cast<std::size_t>(length) + 1));
    if (buffer == nullptr) return 0;
    env->GetByteArrayRegion(text, 0, length, reinterpret_cast<jbyte*>(buffer));
    buffer[length] = '\0';
    reinterpret_cast<TextEvent*>(reinterpret_cast<void*>(event))->text = buffer;
    return reinterpret_cast<jlong>(buffer);
}

JNIEXPORT void JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_freeNative(
    JNIEnv*, jclass, jlong pointer) {
    std::free(reinterpret_cast<void*>(pointer));
}


JNIEXPORT void JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_gpuUploadFrameBegin(
    JNIEnv*, jclass, jlong device, jint slot) {
    const GpuUploadApi& api = gpuUploadApi();
    if (!api.available || device == 0) return;
    std::lock_guard<std::mutex> guard(gpuUploadMutex);
    auto found = gpuUploadStates.find(reinterpret_cast<void*>(device));
    if (found == gpuUploadStates.end()) return;
    const int index = (slot < 0 || slot >= 4) ? 0 : static_cast<int>(slot);
    auto& entry = found->second.slots[index];
    entry.releaseRetired(api, reinterpret_cast<void*>(device));
    entry.cursor = 0;
}

JNIEXPORT jboolean JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_gpuUploadBufferInCmd(
    JNIEnv* env, jclass, jlong device, jlong commandBuffer, jlong buffer,
    jbyteArray data, jint offset, jint slot) {
    if (data == nullptr) return JNI_TRUE;
    const jsize length = env->GetArrayLength(data);
    if (length <= 0) return JNI_TRUE;
    const GpuUploadApi& api = gpuUploadApi();
    if (!api.available || device == 0 || commandBuffer == 0 || buffer == 0) return JNI_FALSE;
    void* transfer = nullptr;
    std::uint32_t transferOffset = 0;
    {
        std::lock_guard<std::mutex> guard(gpuUploadMutex);
        if (!gpuUploadPrepare(
                api, reinterpret_cast<void*>(device), static_cast<int>(slot),
                static_cast<std::uint32_t>(length), transferOffset, transfer)) {
            return JNI_FALSE;
        }
        void* mapped = api.mapTransfer(
            reinterpret_cast<void*>(device), transfer, false);
        if (mapped == nullptr) return JNI_FALSE;
        env->GetByteArrayRegion(
            data, 0, length,
            reinterpret_cast<jbyte*>(static_cast<std::uint8_t*>(mapped) + transferOffset));
        api.unmapTransfer(reinterpret_cast<void*>(device), transfer);
        if (env->ExceptionCheck()) return JNI_FALSE;
    }
    void* pass = api.beginCopyPass(reinterpret_cast<void*>(commandBuffer));
    if (pass == nullptr) return JNI_FALSE;
    GpuTransferBufferLocation source{};
    source.transfer_buffer = transfer;
    source.offset = transferOffset;
    GpuBufferRegion destination{};
    destination.buffer = reinterpret_cast<void*>(buffer);
    destination.offset = static_cast<std::uint32_t>(offset);
    destination.size = static_cast<std::uint32_t>(length);
    api.uploadBuffer(pass, &source, &destination, false);
    api.endCopyPass(pass);
    return JNI_TRUE;
}

JNIEXPORT jboolean JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_gpuUploadTextureInCmd(
    JNIEnv* env, jclass, jlong device, jlong commandBuffer, jlong texture,
    jbyteArray data, jint bytesPerRow, jint pixelsPerRow, jint x, jint y,
    jint width, jint height, jint slot) {
    (void) bytesPerRow;
    if (data == nullptr) return JNI_TRUE;
    const jsize length = env->GetArrayLength(data);
    if (length <= 0) return JNI_TRUE;
    const GpuUploadApi& api = gpuUploadApi();
    if (!api.available || device == 0 || commandBuffer == 0 || texture == 0) return JNI_FALSE;
    if (pixelsPerRow <= 0 || width <= 0 || height <= 0 || x < 0 || y < 0) return JNI_FALSE;
    void* transfer = nullptr;
    std::uint32_t transferOffset = 0;
    {
        std::lock_guard<std::mutex> guard(gpuUploadMutex);
        if (!gpuUploadPrepare(
                api, reinterpret_cast<void*>(device), static_cast<int>(slot),
                static_cast<std::uint32_t>(length), transferOffset, transfer)) {
            return JNI_FALSE;
        }
        void* mapped = api.mapTransfer(
            reinterpret_cast<void*>(device), transfer, false);
        if (mapped == nullptr) return JNI_FALSE;
        env->GetByteArrayRegion(
            data, 0, length,
            reinterpret_cast<jbyte*>(static_cast<std::uint8_t*>(mapped) + transferOffset));
        api.unmapTransfer(reinterpret_cast<void*>(device), transfer);
        if (env->ExceptionCheck()) return JNI_FALSE;
    }
    void* pass = api.beginCopyPass(reinterpret_cast<void*>(commandBuffer));
    if (pass == nullptr) return JNI_FALSE;
    GpuTextureTransferInfo source{};
    source.transfer_buffer = transfer;
    source.offset = transferOffset;
    source.pixels_per_row = static_cast<std::uint32_t>(pixelsPerRow);
    source.rows_per_layer = 0;
    GpuTextureRegion destination{};
    destination.texture = reinterpret_cast<void*>(texture);
    destination.mip_level = 0;
    destination.layer = 0;
    destination.x = static_cast<std::uint32_t>(x);
    destination.y = static_cast<std::uint32_t>(y);
    destination.z = 0;
    destination.w = static_cast<std::uint32_t>(width);
    destination.h = static_cast<std::uint32_t>(height);
    destination.d = 1;
    api.uploadTexture(pass, &source, &destination, false);
    api.endCopyPass(pass);
    return JNI_TRUE;
}

JNIEXPORT void JNICALL Java_cn_enaium_compencil_platform_sdl_SdlJni_gpuUploadReleaseDevice(
    JNIEnv*, jclass, jlong device) {
    const GpuUploadApi& api = gpuUploadApi();
    if (!api.available || device == 0) return;
    std::lock_guard<std::mutex> guard(gpuUploadMutex);
    auto found = gpuUploadStates.find(reinterpret_cast<void*>(device));
    if (found == gpuUploadStates.end()) return;
    auto& state = found->second;
    for (auto& slot : state.slots) {
        slot.releaseAll(api, reinterpret_cast<void*>(device));
    }
    gpuUploadStates.erase(found);
}

} // extern "C"
