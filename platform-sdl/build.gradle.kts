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

import java.io.File
import java.util.Base64
import org.gradle.api.tasks.Copy
import org.gradle.api.tasks.Exec
import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget

plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("com.android.kotlin.multiplatform.library")
    id("cn.enaium.compencil.publish")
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
            for ((suffix, label) in listOf("vert" to "rectVertex", "frag" to "rectFragment")) {
                val source = shaderDirectory.file("rect.$suffix").asFile.readText()
                val binary = shaderDirectory.file("rect.$suffix.spv").asFile.readBytes()
                appendLine("    val ${label}Source = \"\"\"$source\"\"\"")
                val metal = shaderDirectory.file("rect.$suffix.metal").asFile.readText()
                appendLine("    val ${label}Metal = \"\"\"$metal\"\"\"")
                appendLine("    val ${label}Spirv = \"${Base64.getEncoder().encodeToString(binary)}\"")
            }
            for ((suffix, label) in listOf("vert" to "gradientVertex", "frag" to "gradientFragment")) {
                val source = shaderDirectory.file("gradient.$suffix").asFile.readText()
                val binary = shaderDirectory.file("gradient.$suffix.spv").asFile.readBytes()
                appendLine("    val ${label}Source = \"\"\"$source\"\"\"")
                val metal = shaderDirectory.file("gradient.$suffix.metal").asFile.readText()
                appendLine("    val ${label}Metal = \"\"\"$metal\"\"\"")
                appendLine("    val ${label}Spirv = \"${Base64.getEncoder().encodeToString(binary)}\"")
            }
            for ((suffix, label) in listOf("vert" to "roundVertex", "frag" to "roundFragment")) {
                val source = shaderDirectory.file("round.$suffix").asFile.readText()
                val binary = shaderDirectory.file("round.$suffix.spv").asFile.readBytes()
                appendLine("    val ${label}Source = \"\"\"$source\"\"\"")
                val metal = shaderDirectory.file("round.$suffix.metal").asFile.readText()
                appendLine("    val ${label}Metal = \"\"\"$metal\"\"\"")
                appendLine("    val ${label}Spirv = \"${Base64.getEncoder().encodeToString(binary)}\"")
            }
            for ((suffix, label) in listOf("vert" to "borderVertex", "frag" to "borderFragment")) {
                val source = shaderDirectory.file("border.$suffix").asFile.readText()
                val binary = shaderDirectory.file("border.$suffix.spv").asFile.readBytes()
                appendLine("    val ${label}Source = \"\"\"$source\"\"\"")
                val metal = shaderDirectory.file("border.$suffix.metal").asFile.readText()
                appendLine("    val ${label}Metal = \"\"\"$metal\"\"\"")
                appendLine("    val ${label}Spirv = \"${Base64.getEncoder().encodeToString(binary)}\"")
            }
            for ((suffix, label) in listOf("vert" to "imageVertex", "frag" to "imageFragment")) {
                val source = shaderDirectory.file("image.$suffix").asFile.readText()
                val binary = shaderDirectory.file("image.$suffix.spv").asFile.readBytes()
                appendLine("    val ${label}Source = \"\"\"$source\"\"\"")
                val metal = shaderDirectory.file("image.$suffix.metal").asFile.readText()
                appendLine("    val ${label}Metal = \"\"\"$metal\"\"\"")
                appendLine("    val ${label}Spirv = \"${Base64.getEncoder().encodeToString(binary)}\"")
            }
            for ((suffix, label) in listOf("frag" to "maskFragment")) {
                val source = shaderDirectory.file("mask.$suffix").asFile.readText()
                val binary = shaderDirectory.file("mask.$suffix.spv").asFile.readBytes()
                appendLine("    val ${label}Source = \"\"\"$source\"\"\"")
                val metal = shaderDirectory.file("mask.$suffix.metal").asFile.readText()
                appendLine("    val ${label}Metal = \"\"\"$metal\"\"\"")
                appendLine("    val ${label}Spirv = \"${Base64.getEncoder().encodeToString(binary)}\"")
            }
            for ((suffix, label) in listOf("frag" to "blurFragment")) {
                val source = shaderDirectory.file("blur.$suffix").asFile.readText()
                val binary = shaderDirectory.file("blur.$suffix.spv").asFile.readBytes()
                appendLine("    val ${label}Source = \"\"\"$source\"\"\"")
                val metal = shaderDirectory.file("blur.$suffix.metal").asFile.readText()
                appendLine("    val ${label}Metal = \"\"\"$metal\"\"\"")
                appendLine("    val ${label}Spirv = \"${Base64.getEncoder().encodeToString(binary)}\"")
            }
            for ((suffix, label) in listOf("vert" to "blendVertex", "frag" to "blendFragment")) {
                val source = shaderDirectory.file("blend.$suffix").asFile.readText()
                val binary = shaderDirectory.file("blend.$suffix.spv").asFile.readBytes()
                appendLine("    val ${label}Source = \"\"\"$source\"\"\"")
                val metal = shaderDirectory.file("blend.$suffix.metal").asFile.readText()
                appendLine("    val ${label}Metal = \"\"\"$metal\"\"\"")
                appendLine("    val ${label}Spirv = \"${Base64.getEncoder().encodeToString(binary)}\"")
            }
            val yuvBinary = shaderDirectory.file("draw.yuv.frag.spv").asFile.readBytes()
            val yuvMetal = shaderDirectory.file("draw.yuv.frag.metal").asFile.readText()
            appendLine("    val yuvFragmentMetal = \"\"\"$yuvMetal\"\"\"")
            appendLine("    val yuvFragmentSpirv = \"${Base64.getEncoder().encodeToString(yuvBinary)}\"")
            appendLine("}")
        })
    }
}

val hostOs = System.getProperty("os.name").lowercase()
val hostArch = System.getProperty("os.arch").lowercase()
val hostJvmKey = when {
    hostOs.contains("mac") || hostOs.contains("darwin") -> "macos"
    hostOs.contains("win") -> "windows"
    else -> "linux"
} + "-" + when {
    hostArch.contains("aarch64") || hostArch.contains("arm64") -> "aarch64"
    hostArch.contains("64") -> "x86_64"
    hostArch.contains("arm") -> "arm"
    else -> "x86"
}
val nativeProject = layout.projectDirectory.dir("native")
val hostJniBuild = layout.buildDirectory.dir("native/host-$hostJvmKey")
val hostJniOutput = hostJniBuild.map { it.dir("lib") }
val generatedJniResources = layout.buildDirectory.dir("generated/jniResources")
val cmakeExecutable = sequenceOf(
    System.getenv("CMAKE"),
    "/opt/homebrew/bin/cmake",
    "/usr/local/bin/cmake",
    System.getenv("ANDROID_HOME")?.let { "$it/cmake/bin/cmake" },
    "cmake",
).filterNotNull().firstOrNull { !it.contains('/') || File(it).isFile() } ?: "cmake"

val configureHostJni by tasks.registering(Exec::class) {
    inputs.files(nativeProject.file("CMakeLists.txt"), nativeProject.file("compencil_jni.cpp"))
    outputs.dir(hostJniBuild)
    environment("JAVA_HOME", System.getProperty("java.home"))
    commandLine(
        cmakeExecutable,
        "-S", nativeProject.asFile.absolutePath,
        "-B", hostJniBuild.get().asFile.absolutePath,
        "-DCMAKE_BUILD_TYPE=Release",
        "-DCMAKE_LIBRARY_OUTPUT_DIRECTORY=${hostJniOutput.get().asFile.absolutePath}",
        *(if (hostOs.contains("mac") || hostOs.contains("darwin")) arrayOf(
            "-DCMAKE_OSX_ARCHITECTURES=" + if (hostArch.contains("aarch64") || hostArch.contains("arm64")) "arm64" else "x86_64",
        ) else emptyArray()),
    )
}

val buildHostJni by tasks.registering(Exec::class) {
    dependsOn(configureHostJni)
    inputs.files(nativeProject.file("compencil_jni.cpp"))
    outputs.dir(hostJniOutput)
    commandLine(cmakeExecutable, "--build", hostJniBuild.get().asFile.absolutePath, "--config", "Release")
}

val copyHostJni by tasks.registering(Copy::class) {
    dependsOn(buildHostJni)
    from(hostJniOutput)
    into(generatedJniResources.map { it.dir("native/$hostJvmKey") })
}

tasks.matching { it.name == "jvmProcessResources" }.configureEach {
    dependsOn(copyHostJni)
}

val androidSdkDir = sequenceOf(
    System.getenv("ANDROID_HOME"),
    System.getenv("ANDROID_SDK_ROOT"),
    "${System.getProperty("user.home")}/Library/Android/sdk",
).filterNotNull().map(::File).firstOrNull { it.isDirectory }
val androidNdkDir = sequenceOf(
    System.getenv("ANDROID_NDK_HOME"),
    System.getenv("ANDROID_NDK_ROOT"),
).filterNotNull().map(::File).firstOrNull { it.isDirectory }
    ?: androidSdkDir?.resolve("ndk")?.listFiles()?.filter { it.isDirectory }?.maxByOrNull { it.name }
val androidJniLibs = layout.projectDirectory.dir("src/androidMain/jniLibs")
val androidAbis = listOf("arm64-v8a", "armeabi-v7a", "x86_64", "x86")
val androidJniBuilds = androidAbis.map { abi ->
    val buildDir = layout.buildDirectory.dir("native/android-$abi")
    val configure = tasks.register<Exec>("configureAndroidJni${abi.replace("-", "")}") {
        inputs.files(nativeProject.file("CMakeLists.txt"), nativeProject.file("compencil_jni.cpp"))
        outputs.dir(buildDir)
        doFirst {
            val ndk = requireNotNull(androidNdkDir) {
                "Android NDK was not found. Set ANDROID_NDK_HOME or install an NDK under the Android SDK."
            }
            val hostTag = ndk.resolve("toolchains/llvm/prebuilt").listFiles()?.firstOrNull { it.isDirectory }
                ?: error("The Android NDK has no LLVM prebuilt toolchain")
            commandLine(
                cmakeExecutable,
                "-S", nativeProject.asFile.absolutePath,
                "-B", buildDir.get().asFile.absolutePath,
                "-DCMAKE_TOOLCHAIN_FILE=${ndk.resolve("build/cmake/android.toolchain.cmake").absolutePath}",
                "-DANDROID_ABI=$abi",
                "-DANDROID_PLATFORM=android-24",
                "-DANDROID_STL=c++_static",
                "-DCMAKE_BUILD_TYPE=Release",
                "-DJAVA_HOME=${hostTag.resolve("sysroot/usr").absolutePath}",
                "-DCMAKE_LIBRARY_OUTPUT_DIRECTORY=${androidJniLibs.dir(abi).asFile.absolutePath}",
            )
        }
    }
    tasks.register<Exec>("buildAndroidJni${abi.replace("-", "")}") {
        dependsOn(configure)
        inputs.files(nativeProject.file("compencil_jni.cpp"))
        outputs.dir(androidJniLibs.dir(abi))
        doFirst {
            commandLine(cmakeExecutable, "--build", buildDir.get().asFile.absolutePath, "--config", "Release")
        }
    }
}
val buildAndroidJni by tasks.registering {
    description = "Builds libcompencil_jni.so for every Android ABI."
    dependsOn(androidJniBuilds)
}
tasks.matching {
    it.name == "mergeAndroidMainJniLibFolders" || it.name == "copyAndroidMainJniLibsProjectOnly"
}.configureEach {
    dependsOn(buildAndroidJni)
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
        compileSdk = 37
        minSdk = 24
        withDeviceTest {
            instrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        }
    }

    wasmJs {
        browser {
            testTask {
                useKarma {
                    useChromeHeadless()
                }
            }
        }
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
        jvmMain.get().resources.srcDir(generatedJniResources)
        listOf(jvmMain, androidMain, wasmJsMain).forEach { it.get().kotlin.srcDir("src/sdlEventImeMain/kotlin") }
        wasmJsMain.get().dependencies {
            implementation(libs.kotlinx.browser)
        }
        jvmMain.get().kotlin.srcDir("src/jvmAndAndroidMain/kotlin")
        jvmTest.get().kotlin.srcDir("src/deviceTest/kotlin")
        androidMain.get().kotlin.srcDir("src/jvmAndAndroidMain/kotlin")
        getByName("androidDeviceTest").dependencies {
            implementation(projects.foundation)
            implementation(projects.material3)
            implementation("androidx.test:runner:1.7.0")
        }
        commonMain.dependencies {
            api(projects.platform)
            api(projects.themeCore)
            api(projects.lifecycle)
            api(projects.lifecycleViewmodel)
            api(libs.sdl.kmp)
            implementation(libs.kotlinx.atomicfu)
            implementation(projects.thorvg)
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
    dependsOn(copyHostJni)
    environment("SDL_VIDEODRIVER", "dummy")
}

tasks.withType<org.jetbrains.kotlin.gradle.targets.js.testing.KotlinJsTest>()
    .matching { it.name.endsWith("NodeTest") }
    .configureEach { filter.excludeTestsMatching("*BrowserTest*") }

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
