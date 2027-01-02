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
    id("com.android.kotlin.multiplatform.library")
    id("cn.enaium.compencil.publish")
}

kotlin {
    jvmToolchain(21)

    jvm {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_21)
        }
    }

    android {
        namespace = "cn.enaium.compencil.thorvg"
        compileSdk = 37
        minSdk = 24
        withDeviceTest {
            instrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        }
    }

    wasmJs {
        browser()
        nodejs()
    }

    macosArm64()
    macosX64()
    linuxX64()
    linuxArm64 {
        compilations.getByName("main").cinterops.create("thorvgArm64Atomics")
    }
    mingwX64()
    iosArm64()
    iosX64()
    iosSimulatorArm64()
    tvosArm64()
    tvosSimulatorArm64()
    watchosArm64()
    watchosX64()
    watchosSimulatorArm64()
    watchosDeviceArm64()
    androidNativeArm64()
    androidNativeArm32()
    androidNativeX64()
    androidNativeX86()

    sourceSets {
        listOf(appleMain, linuxMain, androidNativeMain).forEach {
            it.get().kotlin.srcDir("src/unixMain/kotlin")
        }
        commonMain.dependencies {
            api(projects.graphics)
            api(libs.thorvg.kmp)
        }
        jvmMain.get().kotlin.srcDir("src/harfbuzzMain/kotlin")
        androidMain.get().kotlin.srcDir("src/harfbuzzMain/kotlin")
        nativeMain.get().kotlin.srcDir("src/harfbuzzMain/kotlin")
        jvmMain.get().kotlin.srcDir("src/jvmAndroidMain/kotlin")
        androidMain.get().kotlin.srcDir("src/jvmAndroidMain/kotlin")
        jvmMain.dependencies {
            implementation(libs.harfbuzz.kmp)
            implementation(projects.renderer)
        }
        androidMain.dependencies {
            implementation(libs.harfbuzz.kmp)
            implementation(projects.renderer)
        }
        nativeMain.dependencies {
            implementation(libs.harfbuzz.kmp)
            implementation(projects.renderer)
        }
        getByName("androidDeviceTest").dependencies {
            implementation("androidx.test:runner:1.7.0")
            implementation("junit:junit:4.13.2")
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
        jvmTest.dependencies {
            implementation(projects.renderer)
            implementation(libs.kotlin.test.junit5)
            runtimeOnly(libs.junit.jupiter.engine)
            runtimeOnly(libs.junit.platform.launcher)
        }
    }
}
