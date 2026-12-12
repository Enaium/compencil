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

package cn.enaium.compencil.platform.sdl

import java.io.File
import java.io.FileOutputStream

internal object SdlJniLoader {
    fun load() {
        if (System.getProperty("java.vm.name")?.contains("Dalvik") == true) {
            System.loadLibrary("compencil_jni")
            return
        }
        val key = "${platformName()}-${architecture()}"
        val name = System.mapLibraryName("compencil_jni")
        val resource = "/native/$key/$name"
        val stream = SdlJniLoader::class.java.getResourceAsStream(resource)
            ?: error("Compencil JNI library is missing for $key. Rebuild platform-sdl on this host.")
        val suffix = name.substring(name.lastIndexOf('.'))
        val file = File.createTempFile("compencil_jni", suffix).apply { deleteOnExit() }
        stream.use { input -> FileOutputStream(file).use { output -> input.copyTo(output) } }
        System.load(file.absolutePath)
    }

    private fun platformName(): String {
        val os = System.getProperty("os.name").lowercase()
        return when {
            os.contains("mac") || os.contains("darwin") -> "macos"
            os.contains("win") -> "windows"
            else -> "linux"
        }
    }

    private fun architecture(): String {
        val arch = System.getProperty("os.arch").lowercase()
        return when {
            arch.contains("aarch64") || arch.contains("arm64") -> "aarch64"
            arch.contains("64") -> "x86_64"
            arch.contains("arm") -> "arm"
            else -> "x86"
        }
    }
}
