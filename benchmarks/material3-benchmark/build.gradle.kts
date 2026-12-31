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
import org.gradle.api.tasks.testing.Test
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("com.android.kotlin.multiplatform.library")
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
        target.binaries.executable("materialBenchmark") {
            entryPoint = "cn.enaium.compencil.benchmarks.material3.main"
            baseName = "compencil-material3-benchmark-native"
        }
    }

    android {
        namespace = "cn.enaium.compencil.benchmarks.material3"
        compileSdk = 37
        minSdk = 24
        withDeviceTest {
            instrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        }
    }

    applyDefaultHierarchyTemplate()

    sourceSets {
        commonMain.dependencies {
            implementation(projects.ui)
            implementation(projects.foundation)
            implementation(projects.material3)
            implementation(projects.runtime)
            implementation(projects.graphics)
            implementation(projects.geometry)
            implementation(projects.animation)
            implementation(libs.kotlinx.io.core)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
        jvmTest.dependencies {
            implementation(libs.kotlin.test.junit5)
            runtimeOnly(libs.junit.jupiter.engine)
            runtimeOnly(libs.junit.platform.launcher)
        }
        getByName("androidDeviceTest").dependencies {
            implementation(projects.platformSdl)
            implementation("androidx.test:runner:1.7.0")
        }
    }
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
    maxHeapSize = "1g"
}

val jvmMainCompilation = kotlin.jvm().compilations.getByName("main")
val jvmMainClasspath = jvmMainCompilation.output.allOutputs + jvmMainCompilation.runtimeDependencyFiles

tasks.register<JavaExec>("benchmark") {
    group = "benchmark"
    description = "Runs the headless Material 3 scrolling stress benchmark and writes JSON reports."
    dependsOn(jvmMainCompilation.compileTaskProvider)
    workingDir = rootProject.projectDir
    classpath = jvmMainClasspath
    mainClass.set("cn.enaium.compencil.benchmarks.material3.MaterialBenchmarkJvmKt")
    args(
        listOfNotNull(
            providers.gradleProperty("scenario").orNull?.let { "--scenario=$it" },
            providers.gradleProperty("page").orNull?.let { "--page=$it" },
            providers.gradleProperty("frames").orNull?.let { "--frames=$it" },
            providers.gradleProperty("duration").orNull?.let { "--duration=$it" },
            providers.gradleProperty("warmup").orNull?.let { "--warmup=$it" },
            providers.gradleProperty("refreshRate").orNull?.let { "--refresh-rate=$it" },
            providers.gradleProperty("workload").orNull?.let { "--workload=$it" },
            providers.gradleProperty("output").orNull?.let { "--output=$it" },
            if (providers.gradleProperty("gate").orNull == "true") "--gate" else null,
            if (providers.gradleProperty("trace").orNull == "true") "--trace" else null,
        ),
    )
    jvmArgs("-Xms512m", "-Xmx1g", "-XX:+UseSerialGC")
}
