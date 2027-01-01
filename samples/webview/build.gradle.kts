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
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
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
    id("cn.enaium.compencil.compiler")
}

kotlin {
    jvmToolchain(21)

    android {
        namespace = "cn.enaium.compencil.samples.webview"
        compileSdk = 37
        minSdk = 26
    }

    listOf(iosArm64(), iosX64(), iosSimulatorArm64()).forEach { ios ->
        ios.binaries.framework {
            baseName = "WebViewSample"
            isStatic = false
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(projects.material3)
            implementation(projects.foundation)
        }
        androidMain.dependencies {
            implementation(projects.platformSdl)
        }
        iosMain.dependencies {
            implementation(projects.platformSdl)
        }
    }
}
