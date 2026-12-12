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

import java.util.Base64
import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget

plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("com.android.kotlin.multiplatform.library")
}

// The checked-in SPIR-V keeps normal builds independent of the host shader SDK.
// Regenerate each stage with glslc -std=450 -O draw.<stage> -o draw.<stage>.spv.
// For the Metal fallback convert each .spv with MoltenVKShaderConverter -Iv -mv 2.0 -si <spv> -mo <metal>.
val shaderDirectory = layout.projectDirectory.dir("src/shaders")
val generatedShaders = layout.buildDirectory.dir("generated/compencilShaders")
val embedDeviceShaders by tasks.registering {
    inputs.dir(shaderDirectory)
    inputs.file("build.gradle.kts")
    outputs.dir(generatedShaders)
    doLast {
        val file = generatedShaders.get().file("cn/enaium/compencil/platform/sdl/DeviceShaders.kt").asFile
        file.parentFile.mkdirs()
        val notice = inputs.files.single { it.name == "build.gradle.kts" }.readText().substringBefore("*/") + "*/\n\n"
        file.writeText(buildString {
            append(notice)
            appendLine("package cn.enaium.compencil.platform.sdl")
            appendLine("internal object DeviceShaders {")
            for ((suffix, label) in listOf("vert" to "vertex", "frag" to "fragment")) {
                val source = shaderDirectory.file("draw.$suffix").asFile.readText()
                val binary = shaderDirectory.file("draw.$suffix.spv").asFile.readBytes()
                appendLine("    val ${label}Source = \"\"\"$source\"\"\"")
                val metal = shaderDirectory.file("draw.$suffix.metal").asFile.readText()
                appendLine("    val ${label}Metal = \"\"\"$metal\"\"\"")
                appendLine("    val ${label}Spirv = \"${Base64.getEncoder().encodeToString(binary)}\"")
            }
            appendLine("}")
        })
    }
}

kotlin {
    jvmToolchain(21)

    jvm {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_21)
        }
    }

    android {
        namespace = "cn.enaium.compencil.platform.sdl"
        compileSdk = 36
        minSdk = 24
        withDeviceTest {
            instrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        }
    }

    wasmJs {
        browser()
        nodejs()
    }

    listOf(macosArm64(), macosX64()).forEach { target ->
        target.compilations.getByName("main").defaultSourceSet.kotlin.srcDir("src/appkitMain/kotlin")
        val probe = target.compilations.getByName("test")
        probe.defaultSourceSet.kotlin.srcDir("src/deviceTest/kotlin")
        target.binaries.executable("deviceRendererProbe", listOf(org.jetbrains.kotlin.gradle.plugin.mpp.NativeBuildType.DEBUG)) {
            compilation = probe
            entryPoint = "cn.enaium.compencil.platform.sdl.main"
        }
    }
    linuxX64()
    linuxArm64 {
        compilations.getByName("main").cinterops.create("sdlArm64Atomics")
    }
    mingwX64()
    listOf(iosArm64(), iosX64(), iosSimulatorArm64(), tvosArm64(), tvosSimulatorArm64()).forEach { target ->
        target.compilations.getByName("main").apply {
            defaultSourceSet.kotlin.srcDir("src/uikitMain/kotlin")
            cinterops.create("compencilUIKitAccessibility")
        }
        target.compilations.getByName("test").defaultSourceSet.kotlin.srcDir("src/uikitTest/kotlin")
    }
    androidNativeArm64()
    androidNativeArm32()
    androidNativeX64()
    androidNativeX86()

    // sdl-kmp publishes its raw SDL bindings in the individual native target libraries.
    targets.withType<KotlinNativeTarget>().configureEach {
        val main = compilations.getByName("main").defaultSourceSet
        main.kotlin.srcDir("src/nativeInterop/kotlin")
        if (konanTarget.family == org.jetbrains.kotlin.konan.target.Family.IOS) {
            main.kotlin.srcDir("src/iosInteropMain/kotlin")
        } else {
            main.kotlin.srcDir("src/sdlEventImeMain/kotlin")
        }
    }

    sourceSets {
        commonMain.get().kotlin.srcDir(embedDeviceShaders)
        listOf(jvmMain, androidMain, wasmJsMain).forEach { it.get().kotlin.srcDir("src/sdlEventImeMain/kotlin") }
        jvmMain.get().kotlin.srcDir("src/jvmAndAndroidMain/kotlin")
        jvmTest.get().kotlin.srcDir("src/deviceTest/kotlin")
        androidMain.get().kotlin.srcDir("src/jvmAndAndroidMain/kotlin")
        jvmMain.dependencies { implementation("net.java.dev.jna:jna:5.18.1") }
        androidMain.dependencies { implementation("net.java.dev.jna:jna:5.18.1@aar") }
        getByName("androidDeviceTest").dependencies {
            implementation(project(":foundation"))
            implementation("androidx.test:runner:1.7.0")
        }
        commonMain.dependencies {
            api(project(":platform"))
            api(libs.sdl.kmp)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
        jvmTest.dependencies {
            implementation(libs.kotlin.test.junit5)
            runtimeOnly(libs.junit.jupiter.engine)
            runtimeOnly(libs.junit.platform.launcher)
        }
    }
}

tasks.withType<org.gradle.api.tasks.testing.Test>().configureEach {
    environment("SDL_VIDEODRIVER", "dummy")
}

val deviceProbeCompilation = kotlin.jvm().compilations.getByName("test")
tasks.register<JavaExec>("deviceRendererProbe") {
    group = "verification"
    description = "Renders, reads pixels, resizes and presents using the exact -PcompencilGpu backend."
    dependsOn(deviceProbeCompilation.compileTaskProvider)
    mainClass.set("cn.enaium.compencil.platform.sdl.DeviceRendererProbeKt")
    classpath = deviceProbeCompilation.output.allOutputs + deviceProbeCompilation.runtimeDependencyFiles
    args(providers.gradleProperty("compencilGpu").getOrElse("Vulkan"))
    if (System.getProperty("os.name").startsWith("Mac")) jvmArgs("-XstartOnFirstThread")
}
