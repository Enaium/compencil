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
}

kotlin {
    jvmToolchain(21)

    listOf(macosArm64(), macosX64(), linuxX64(), linuxArm64(), mingwX64()).forEach { target ->
        target.binaries.executable {
            entryPoint = "cn.enaium.compencil.benchmarks.main"
            baseName = "compencil-bouncing-native"
        }
        target.binaries.executable("components") {
            entryPoint = "cn.enaium.compencil.benchmarks.components.main"
            baseName = "compencil-components-native"
        }
        target.binaries.executable("graphicsModifiers") {
            entryPoint = "cn.enaium.compencil.benchmarks.graphicsmodifiers.main"
            baseName = "compencil-graphics-modifiers-native"
        }
        target.binaries.executable("scenarios") {
            entryPoint = "cn.enaium.compencil.benchmarks.scenarios.main"
            baseName = "compencil-scenarios-native"
        }
    }

    sourceSets {
        commonMain.get().kotlin.srcDir(layout.projectDirectory.dir("../shared/src"))
        commonMain.dependencies {
            implementation(projects.foundation)
            implementation(projects.platformSdl)
            implementation(projects.thorvg)
        }
    }
}
