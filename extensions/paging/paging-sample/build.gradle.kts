/*
 * Copyright 2020 The Android Open Source Project
 * Copyright 2026 Enaium
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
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
        namespace = "cn.enaium.compencil.paging.sample"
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
                mainClass.set("cn.enaium.compencil.paging.sample.MainKt")
                if (System.getProperty("os.name").startsWith("Mac")) {
                    applicationDefaultJvmArgs.add("-XstartOnFirstThread")
                }
            }
        }

        @OptIn(ExperimentalKotlinGradlePluginApi::class)
        mainRun {
            mainClass.set("cn.enaium.compencil.paging.sample.MainKt")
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
        desktop.binaries.executable { entryPoint = "cn.enaium.compencil.paging.sample.main" }
    }

    listOf(iosArm64(), iosX64(), iosSimulatorArm64()).forEach { ios ->
        ios.binaries.framework {
            baseName = "PagingSample"
            isStatic = false
        }
    }

    applyDefaultHierarchyTemplate()

    sourceSets {
        commonMain.dependencies {
            implementation(project(":extensions:paging:paging-compose"))
            implementation(project(":material3"))
        }
        jvmMain.get().kotlin.srcDir("src/desktopMain/kotlin")
        jvmMain.dependencies {
            implementation(project(":platform-sdl"))
            implementation(project(":thorvg"))
        }
        listOf(jsMain, wasmJsMain).forEach { sourceSet ->
            sourceSet.configure {
                dependencies {
                    implementation(project(":platform-web"))
                }
            }
        }
        nativeMain.get().kotlin.srcDir("src/desktopMain/kotlin")
        nativeMain.dependencies {
            implementation(project(":platform-sdl"))
            implementation(project(":thorvg"))
        }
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
            implementation(project(":extensions:paging:paging-testing"))
            implementation(libs.kotlinx.coroutines.test)
        }
        jvmTest.dependencies {
            implementation(libs.kotlin.test.junit5)
            implementation(project(":renderer"))
            runtimeOnly(libs.junit.jupiter.engine)
            runtimeOnly(libs.junit.platform.launcher)
        }
    }
}

tasks.withType<org.gradle.api.tasks.JavaExec>().configureEach {
    if (name == "jvmRun" && System.getProperty("os.name").startsWith("Mac")) {
        jvmArgs("-XstartOnFirstThread")
    }
}
