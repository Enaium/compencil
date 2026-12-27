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

import org.gradle.api.tasks.JavaExec
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("cn.enaium.compencil.compiler")
}

kotlin {
    jvmToolchain(21)

    jvm {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_21)
        }
    }

    listOf(macosArm64(), macosX64(), linuxX64(), linuxArm64(), mingwX64()).forEach { target ->
        target.binaries.executable("mvvm") {
            entryPoint = "cn.enaium.compencil.mvvm.benchmark.main"
            baseName = "compencil-mvvm-benchmark-native"
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(projects.lifecycle)
            implementation(projects.lifecycleViewmodel)
            implementation(projects.ui)
        }
    }
}

val jvmMainCompilation = kotlin.jvm().compilations.getByName("main")
val jvmMainClasspath = jvmMainCompilation.output.allOutputs + jvmMainCompilation.runtimeDependencyFiles

tasks.register<JavaExec>("benchmark") {
    group = "benchmark"
    description = "Measures ViewModel, SavedStateHandle, Lifecycle, and Compose binding paths."
    dependsOn(jvmMainCompilation.compileTaskProvider)
    classpath = jvmMainClasspath
    mainClass.set("cn.enaium.compencil.mvvm.benchmark.MvvmBenchmarkMainKt")
    args(
        providers.gradleProperty("warmup").getOrElse("20"),
        providers.gradleProperty("samples").getOrElse("100"),
    )
    jvmArgs("-Xms256m", "-Xmx512m", "-XX:+UseSerialGC")
}
