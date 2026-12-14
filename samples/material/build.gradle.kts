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

import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.io.File

plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("com.android.kotlin.multiplatform.library")
    id("cn.enaium.compencil.compiler")
}

kotlin {
    jvmToolchain(21)

    val konanBase = System.getenv("KONAN_DATA_DIR")
        ?: (project.findProperty("konan.data.dir") as? String)
        ?: "${System.getProperty("user.home")}/.konan"
    fun konanAndroidLibDir(abi: String): String? {
        val toolchain = File(konanBase, "dependencies").listFiles()
            ?.firstOrNull { it.isDirectory && it.name.matches(Regex("target-toolchain-.*-android_ndk")) }
            ?: return null
        val triple = when (abi) {
            "arm64-v8a" -> "aarch64-linux-android"
            "armeabi-v7a" -> "arm-linux-androideabi"
            "x86_64" -> "x86_64-linux-android"
            "x86" -> "i686-linux-android"
            else -> return null
        }
        return "$toolchain/sysroot/usr/lib/$triple/26"
    }
    androidNativeArm64 {
        binaries.sharedLib("main") {
            konanAndroidLibDir("arm64-v8a")?.let { linkerOpts("-L$it") }
            linkerOpts("-Wl,--allow-multiple-definition")
        }
    }
    androidNativeArm32 {
        binaries.sharedLib("main") {
            konanAndroidLibDir("armeabi-v7a")?.let { linkerOpts("-L$it") }
            linkerOpts("-Wl,--allow-multiple-definition")
        }
    }
    androidNativeX64 {
        binaries.sharedLib("main") {
            konanAndroidLibDir("x86_64")?.let { linkerOpts("-L$it") }
            linkerOpts("-Wl,--allow-multiple-definition")
        }
    }
    androidNativeX86 {
        binaries.sharedLib("main") {
            konanAndroidLibDir("x86")?.let { linkerOpts("-L$it") }
            linkerOpts("-Wl,--allow-multiple-definition")
        }
    }

    android {
        namespace = "cn.enaium.compencil.samples.material"
        compileSdk = 37
        minSdk = 24
    }

    jvm {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_21)
        }

        @OptIn(ExperimentalKotlinGradlePluginApi::class)
        binaries {
            executable {
                mainClass.set("cn.enaium.compencil.samples.material.MainKt")
                if (System.getProperty("os.name").startsWith("Mac")) {
                    applicationDefaultJvmArgs.add("-XstartOnFirstThread")
                }
            }
        }

        @OptIn(ExperimentalKotlinGradlePluginApi::class)
        mainRun {
            mainClass.set("cn.enaium.compencil.samples.material.MainKt")
        }
    }

    js {
        browser()
        binaries.executable()
    }

    wasmJs {
        browser()
        binaries.executable()
    }

    listOf(macosArm64(), macosX64(), linuxX64(), linuxArm64(), mingwX64()).forEach { desktop ->
        desktop.binaries.executable { entryPoint = "cn.enaium.compencil.samples.material.main" }
    }

    listOf(iosArm64(), iosX64(), iosSimulatorArm64()).forEach { ios ->
        ios.binaries.framework {
            baseName = "MaterialGallery"
            isStatic = false
        }
    }

    applyDefaultHierarchyTemplate()

    sourceSets {
        commonMain.dependencies {
            implementation(project(":material3"))
            implementation(project(":foundation"))
            implementation(project(":animation"))
            implementation(project(":theme-core"))
        }
        jvmMain.get().kotlin.srcDir("src/desktopMain/kotlin")
        jvmMain.dependencies {
            implementation(project(":platform-sdl"))
            implementation(project(":thorvg"))
        }
        val jsMain by getting {
            dependencies {
                implementation(project(":platform-web"))
            }
        }
        val wasmJsMain by getting {
            dependencies {
                implementation(project(":platform-web"))
            }
        }
        val nativeMain by getting {
            kotlin.srcDir("src/desktopMain/kotlin")
            dependencies {
                implementation(project(":platform-sdl"))
                implementation(project(":thorvg"))
            }
        }
        val nativeTest by getting {
            kotlin.srcDir("src/desktopTest/kotlin")
            dependencies { implementation(project(":renderer")) }
        }
        jvmTest.get().kotlin.srcDir("src/desktopTest/kotlin")
        val androidMain by getting {
            dependencies {
                implementation(project(":platform-sdl"))
            }
        }
        val androidNative = findByName("androidNativeMain") ?: create("androidNativeMain")
        androidNative.dependsOn(getByName("nativeMain"))
        listOf("androidNativeArm64Main", "androidNativeArm32Main", "androidNativeX64Main", "androidNativeX86Main")
            .forEach { getByName(it).dependsOn(androidNative) }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
        jvmTest.dependencies {
            implementation(project(":renderer"))
            implementation(project(":thorvg"))
            implementation(libs.kotlin.test.junit5)
            runtimeOnly(libs.junit.jupiter.engine)
            runtimeOnly(libs.junit.platform.launcher)
        }
    }
}

tasks.withType(org.gradle.api.tasks.JavaExec::class.java).configureEach {
    if (name == "jvmRun" && System.getProperty("os.name").startsWith("Mac")) {
        jvmArgs("-XstartOnFirstThread")
    }
}
