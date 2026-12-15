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

plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("cn.enaium.compencil.publish")
}

// Embed the lexical factory at Kotlin compile time. Both KLIBs carry the
// implementation, including the shaders, into an independently linked app.
val generateBrowserGpuFactory by tasks.registering {
    val sources = listOf("glsl", "wgsl", "scene", "webgl", "webgpu", "browser")
        .map { layout.projectDirectory.file("gpu/$it.js") }
    val binding = layout.projectDirectory.file("src/commonMain/kotlin/cn/enaium/compencil/platform/web/BrowserGpu.kt")
    val destination = layout.buildDirectory.dir("generated/browserGpu")
    inputs.files(sources, binding).withPathSensitivity(PathSensitivity.RELATIVE)
    outputs.dir(destination)
    doLast {
        val notice = binding.asFile.readText().substringBefore("package cn.enaium")
        val body = sources.joinToString("\n") { it.asFile.readText() }
        val factory = "(function(hostCanvas, preferredBackend) {\n$body\nreturn new BrowserGpu(hostCanvas, preferredBackend);\n})"
        val literal = factory.replace("\\", "\\\\").replace("\"", "\\\"").replace("$", "\\$").replace("\n", "\\n")
        destination.get().file("cn/enaium/compencil/platform/web/BrowserGpuFactory.kt").asFile.apply {
            parentFile.mkdirs()
            writeText(notice + "package cn.enaium.compencil.platform.web\n\ninternal const val BrowserGpuFactory = \"$literal\"\n")
        }
    }
}

kotlin {
    jvmToolchain(21)

    js {
        browser { testTask { useKarma { useChromeHeadless() } } }
        nodejs()
    }

    wasmJs {
        browser { testTask { useKarma { useChromeHeadless() } } }
        nodejs()
    }

    sourceSets {
        commonMain.dependencies {
            api(projects.platform)
            implementation(projects.themeCore)
            implementation("org.jetbrains.kotlinx:kotlinx-browser:0.5.0")
        }
        jsMain { kotlin.srcDir(generateBrowserGpuFactory) }
        wasmJsMain { kotlin.srcDir(generateBrowserGpuFactory) }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}

tasks.withType<org.jetbrains.kotlin.gradle.targets.js.testing.KotlinJsTest>()
    .matching { it.name.endsWith("NodeTest") }
    .configureEach { filter.excludeTestsMatching("*BrowserTest*") }
