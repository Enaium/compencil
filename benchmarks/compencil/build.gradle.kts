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
import org.gradle.api.tasks.Sync
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("org.jetbrains.kotlin.multiplatform")
}

kotlin {
    jvmToolchain(21)

    jvm {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_21)
        }
    }

    js {
        browser {
            testTask {
                useKarma {
                    useChromeHeadless()
                }
            }
        }
        binaries.executable()
    }

    wasmJs {
        browser {
            testTask {
                useKarma {
                    useChromeHeadless()
                }
            }
        }
        binaries.executable()
    }

    applyDefaultHierarchyTemplate()

    listOf(macosArm64(), macosX64(), linuxX64(), linuxArm64(), mingwX64()).forEach { target ->
        target.binaries.executable("layout") {
            entryPoint = "cn.enaium.compencil.benchmarks.native.layout.main"
            baseName = "compencil-layout-native"
        }
        target.binaries.executable("backDispatch") {
            entryPoint = "cn.enaium.compencil.benchmarks.native.backdispatch.main"
            baseName = "compencil-back-dispatch-native"
        }
        target.binaries.executable("performanceGate") {
            entryPoint = "cn.enaium.compencil.benchmarks.native.gate.main"
            baseName = "compencil-performance-gate-native"
        }
        target.binaries.executable("offscreen") {
            entryPoint = "cn.enaium.compencil.benchmarks.native.offscreen.main"
            baseName = "compencil-offscreen-native"
        }
        target.binaries.executable("bouncingSquares") {
            entryPoint = "cn.enaium.compencil.benchmarks.main"
            baseName = "compencil-bouncing-native"
        }
        target.binaries.executable("bouncingComponents") {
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
        target.binaries.executable("windowFrames") {
            entryPoint = "cn.enaium.compencil.benchmarks.native.windowframes.main"
            baseName = "compencil-window-frames-native"
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(projects.ui)
            implementation(projects.foundation)
        }
        val sdlMain by creating {
            dependsOn(commonMain.get())
            dependencies {
                implementation(projects.platformSdl)
                implementation(projects.renderer)
                implementation(projects.thorvg)
                implementation(libs.kotlinx.io.core)
            }
        }
        val browserMain by creating {
            dependsOn(commonMain.get())
            dependencies {
                implementation(projects.platformWeb)
                implementation(libs.kotlinx.browser)
            }
        }
        jvmMain.get().dependsOn(sdlMain)
        nativeMain.get().dependsOn(sdlMain)
        jsMain.get().dependsOn(browserMain)
        wasmJsMain.get().dependsOn(browserMain)
        val browserTest by creating {
            dependsOn(commonTest.get())
            dependencies {
                implementation(libs.kotlin.test)
                implementation(libs.kotlinx.coroutines.test)
            }
        }
        jsTest.get().dependsOn(browserTest)
        wasmJsTest.get().dependsOn(browserTest)
    }
}

val jvmMainCompilation = kotlin.jvm().compilations.getByName("main")
val jvmMainClasspath = jvmMainCompilation.output.allOutputs + jvmMainCompilation.runtimeDependencyFiles

tasks.register<JavaExec>("backDispatch") {
    group = "application"
    description = "Measures BackDispatcher lookup and full-chain traversal with 1000 handlers."
    dependsOn(jvmMainCompilation.compileTaskProvider)
    classpath = jvmMainClasspath
    mainClass.set("cn.enaium.compencil.benchmarks.BackDispatchJvmKt")
    jvmArgs("-Xms256m", "-Xmx256m", "-XX:+UseSerialGC")
}

tasks.register<JavaExec>("performanceGate") {
    group = "verification"
    description = "Runs the headless composition/render performance regression gate."
    dependsOn(jvmMainCompilation.compileTaskProvider)
    classpath = jvmMainClasspath
    mainClass.set("cn.enaium.compencil.benchmarks.PerformanceGateJvmKt")
    args(
        listOfNotNull(
            providers.gradleProperty("warmup").orNull?.let { "--warmup=$it" },
            providers.gradleProperty("samples").orNull?.let { "--samples=$it" },
            providers.gradleProperty("gateMedianMs").orNull?.let { "--median-budget-ms=$it" },
            providers.gradleProperty("gateP95Ms").orNull?.let { "--p95-budget-ms=$it" },
        ),
    )
    jvmArgs("-Xms256m", "-Xmx256m", "-XX:+UseSerialGC")
}

tasks.register<JavaExec>("bouncingSquares") {
    group = "application"
    description = "Runs 5000 moving, edge-bouncing rectangles in a real window."
    dependsOn(jvmMainCompilation.compileTaskProvider)
    classpath = jvmMainClasspath
    mainClass.set("cn.enaium.compencil.benchmarks.BouncingSquaresKt")
    args(
        providers.gradleProperty("warmup").getOrElse("120"),
        providers.gradleProperty("samples").getOrElse("600"),
    )
    jvmArgs("-Xms512m", "-Xmx512m", "-XX:+UseSerialGC")
    if (System.getProperty("os.name").startsWith("Mac")) jvmArgs("-XstartOnFirstThread")
}

tasks.register<JavaExec>("bouncingComponents") {
    group = "application"
    description = "Runs 3000 moving, edge-bouncing UI components in a real window."
    dependsOn(jvmMainCompilation.compileTaskProvider)
    classpath = jvmMainClasspath
    mainClass.set("cn.enaium.compencil.benchmarks.components.BouncingComponentsKt")
    args(
        listOfNotNull(
            providers.gradleProperty("warmup").getOrElse("60"),
            providers.gradleProperty("samples").getOrElse("180"),
            providers.gradleProperty("count").orNull,
        ),
    )
    jvmArgs("-Xms768m", "-Xmx768m", "-XX:+UseSerialGC")
    if (System.getProperty("os.name").startsWith("Mac")) jvmArgs("-XstartOnFirstThread")
}

tasks.register<JavaExec>("soak") {
    group = "verification"
    description = "Runs a bounded 5,000-square heap/frame stability soak and fails on retained-heap growth."
    dependsOn(jvmMainCompilation.compileTaskProvider)
    classpath = jvmMainClasspath
    mainClass.set("cn.enaium.compencil.benchmarks.SoakJvmKt")
    args(
        listOfNotNull(
            providers.gradleProperty("warmup").orNull?.let { "--warmup=$it" },
            providers.gradleProperty("frames").orNull?.let { "--frames=$it" },
            providers.gradleProperty("count").orNull?.let { "--count=$it" },
            providers.gradleProperty("gcEvery").orNull?.let { "--gc-every=$it" },
            providers.gradleProperty("maxRetainedGrowthMb").orNull?.let { "--max-retained-growth-mb=$it" },
        ),
    )
    jvmArgs("-Xms512m", "-Xmx512m", "-XX:+UseSerialGC")
}

tasks.register<JavaExec>("snapshotStress") {
    group = "verification"
    description = "Runs a multi-writer snapshot collection-merge stress benchmark."
    dependsOn(jvmMainCompilation.compileTaskProvider)
    classpath = jvmMainClasspath
    mainClass.set("cn.enaium.compencil.benchmarks.SnapshotStressJvmKt")
    args(
        listOfNotNull(
            providers.gradleProperty("threads").orNull?.let { "--threads=$it" },
            providers.gradleProperty("iterations").orNull?.let { "--iterations=$it" },
            providers.gradleProperty("warmup").orNull?.let { "--warmup=$it" },
        ),
    )
    jvmArgs("-Xms512m", "-Xmx512m", "-XX:+UseSerialGC")
}

tasks.register<JavaExec>("soakWindow") {
    group = "verification"
    description = "Runs a bounded 5,000-square real-window GPU soak with jitter, GC, memory, and recovery metrics."
    dependsOn(jvmMainCompilation.compileTaskProvider)
    classpath = jvmMainClasspath
    mainClass.set("cn.enaium.compencil.benchmarks.WindowSoakJvmKt")
    args(
        listOfNotNull(
            providers.gradleProperty("warmup").orNull?.let { "--warmup=$it" },
            providers.gradleProperty("frames").orNull?.let { "--frames=$it" },
            providers.gradleProperty("count").orNull?.let { "--count=$it" },
            providers.gradleProperty("maxRetainedGrowthMb").orNull?.let { "--max-retained-growth-mb=$it" },
            providers.gradleProperty("backend").orNull?.let { "--backend=$it" },
        ),
    )
    jvmArgs("-Xms512m", "-Xmx768m", "-XX:+UseSerialGC")
    if (System.getProperty("os.name").startsWith("Mac")) jvmArgs("-XstartOnFirstThread")
}

tasks.register<JavaExec>("offscreen") {
    group = "application"
    description = "Benchmarks external offscreen frame pooling, UI display lists, CPU fallback, and OpenGL zero-copy drawing."
    dependsOn(jvmMainCompilation.compileTaskProvider)
    classpath = jvmMainClasspath
    mainClass.set("cn.enaium.compencil.benchmarks.OffscreenJvmKt")
    args(
        listOfNotNull(
            providers.gradleProperty("warmup").orNull?.let { "--warmup=$it" },
            providers.gradleProperty("samples").orNull?.let { "--samples=$it" },
            providers.gradleProperty("width").orNull?.let { "--width=$it" },
            providers.gradleProperty("height").orNull?.let { "--height=$it" },
            providers.gradleProperty("cpuWidth").orNull?.let { "--cpu-width=$it" },
            providers.gradleProperty("cpuHeight").orNull?.let { "--cpu-height=$it" },
            providers.gradleProperty("backend").orNull?.let { "--backend=$it" },
        ),
    )
    jvmArgs("-Xms512m", "-Xmx512m", "-XX:+UseSerialGC")
    if (System.getProperty("os.name").startsWith("Mac")) jvmArgs("-XstartOnFirstThread")
}

tasks.register<JavaExec>("graphicsModifiers") {
    group = "application"
    description = "Benchmarks animated UI nodes exercising graphics modifiers."
    dependsOn(jvmMainCompilation.compileTaskProvider)
    classpath = jvmMainClasspath
    mainClass.set("cn.enaium.compencil.benchmarks.graphicsmodifiers.GraphicsModifiersKt")
    args(
        listOfNotNull(
            providers.gradleProperty("warmup").getOrElse("120"),
            providers.gradleProperty("samples").getOrElse("600"),
            providers.gradleProperty("headless").orNull?.takeIf { it.toBoolean() }?.let { "headless" },
            providers.gradleProperty("count").orNull,
            providers.gradleProperty("backend").orNull?.let { "--backend=$it" },
            providers.gradleProperty("unfocused").orNull?.let { "--unfocused=$it" },
        ),
    )
    jvmArgs("-Xms768m", "-Xmx768m", "-XX:+UseSerialGC")
    if (System.getProperty("os.name").startsWith("Mac")) jvmArgs("-XstartOnFirstThread")
}

tasks.register<JavaExec>("scenarios") {
    group = "application"
    description = "Runs multi-scenario UI workloads (layout, effects, text, shapes, lazy)."
    dependsOn(jvmMainCompilation.compileTaskProvider)
    classpath = jvmMainClasspath
    mainClass.set("cn.enaium.compencil.benchmarks.scenarios.ScenariosKt")
    args(
        listOfNotNull(
            providers.gradleProperty("scenario").getOrElse("layout"),
            providers.gradleProperty("warmup").getOrElse("60"),
            providers.gradleProperty("samples").getOrElse("180"),
            providers.gradleProperty("backend").orNull?.let { "--backend=$it" },
        ),
    )
    jvmArgs("-Xms768m", "-Xmx768m", "-XX:+UseSerialGC")
    if (System.getProperty("os.name").startsWith("Mac")) jvmArgs("-XstartOnFirstThread")
}

tasks.register<Sync>("installWindowFrames") {
    group = "application"
    description = "Installs the finite, real-window scrolling benchmark."
    dependsOn(jvmMainCompilation.compileTaskProvider)
    into(layout.buildDirectory.dir("windowFrames"))
    from(jvmMainCompilation.output.allOutputs) { into("classes") }
    from(jvmMainCompilation.runtimeDependencyFiles) { into("lib") }
}

val layoutDistDir = layout.buildDirectory.dir("install/compencil-layout")
tasks.register<Sync>("installDist") {
    group = "distribution"
    description = "Installs the layout benchmark distribution."
    dependsOn(jvmMainCompilation.compileTaskProvider)
    into(layoutDistDir)
    from(jvmMainCompilation.output.allOutputs) { into("classes") }
    from(jvmMainCompilation.runtimeDependencyFiles) { into("lib") }
    val unixScript = layoutDistDir.map { it.file("bin/compencil-layout") }
    val windowsScript = layoutDistDir.map { it.file("bin/compencil-layout.bat") }
    outputs.file(unixScript)
    outputs.file(windowsScript)
    doLast {
        val unix = unixScript.get().asFile
        unix.parentFile.mkdirs()
        unix.writeText(
            """
            |#!/bin/sh
            |APP_HOME=${'$'}(CDPATH= cd -- "${'$'}(dirname -- "${'$'}0")/.." && pwd)
            |if [ -n "${'$'}JAVA_HOME" ]; then
            |    JAVA="${'$'}JAVA_HOME/bin/java"
            |else
            |    JAVA=java
            |fi
            |exec "${'$'}JAVA" -Xms256m -Xmx256m -XX:+UseSerialGC -cp "${'$'}APP_HOME/classes:${'$'}APP_HOME/lib/*" cn.enaium.compencil.benchmarks.LayoutJvmKt "${'$'}@"
            |""".trimMargin(),
        )
        unix.setExecutable(true)
        val windows = windowsScript.get().asFile
        windows.writeText(
            """
            |@echo off
            |set APP_HOME=%~dp0..
            |if defined JAVA_HOME (
            |  set JAVA_EXE=%JAVA_HOME%\bin\java.exe
            |) else (
            |  set JAVA_EXE=java
            |)
            |"%JAVA_EXE%" -Xms256m -Xmx256m -XX:+UseSerialGC -cp "%APP_HOME%\classes;%APP_HOME%\lib\*" cn.enaium.compencil.benchmarks.LayoutJvmKt %*
            |""".trimMargin(),
        )
    }
}
