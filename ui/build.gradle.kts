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
    id("cn.enaium.compencil.kmp")
    id("cn.enaium.compencil.compiler")
}
kotlin {
    targets.withType<org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget>().configureEach {
        val family = konanTarget.family
        if (family == org.jetbrains.kotlin.konan.target.Family.IOS ||
            family == org.jetbrains.kotlin.konan.target.Family.TVOS
        ) {
            compilations.getByName("main").defaultSourceSet.kotlin.srcDir("src/uikitMain/kotlin")
        }
    }
    sourceSets {
        commonMain.dependencies {
            api(projects.geometry)
            api(projects.runtime)
            api(projects.graphics)
            api(projects.themeCore)
            api(projects.lifecycle)
            api(projects.lifecycleViewmodel)
            implementation(libs.kotlinx.atomicfu)
        }
        commonTest.dependencies {
            implementation(projects.renderer)
        }
    }
}
