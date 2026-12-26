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
    id("org.jetbrains.kotlin.jvm")
    application
}

kotlin { jvmToolchain(21) }

dependencies { implementation(projects.ui) }

application {
    applicationName = "compencil-layout"
    mainClass.set("cn.enaium.compencil.benchmarks.LayoutKt")
    applicationDefaultJvmArgs = listOf("-Xms256m", "-Xmx256m", "-XX:+UseSerialGC")
}

val windowFrames = sourceSets.create("windowFrames")
windowFrames.kotlin.srcDir(layout.projectDirectory.dir("../shared/src"))
windowFrames.kotlin.exclude("cn/enaium/compencil/benchmarks/scenarios/BenchmarkTextEngine.kt")

dependencies {
    add(windowFrames.implementationConfigurationName, projects.foundation)
    add(windowFrames.implementationConfigurationName, projects.platformSdl)
    add(windowFrames.implementationConfigurationName, projects.thorvg)
}

tasks.register<Sync>("installWindowFrames") {
    group = "application"
    description = "Installs the finite, real-window scrolling benchmark."
    dependsOn(windowFrames.classesTaskName)
    into(layout.buildDirectory.dir("windowFrames"))
    from(windowFrames.output) { into("classes") }
    from(configurations.named(windowFrames.runtimeClasspathConfigurationName)) { into("lib") }
}

tasks.register<JavaExec>("backDispatch") {
    group = "application"
    description = "Measures BackDispatcher lookup and full-chain traversal with 1000 handlers."
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass.set("cn.enaium.compencil.benchmarks.BackDispatchKt")
    jvmArgs("-Xms256m", "-Xmx256m", "-XX:+UseSerialGC")
}

tasks.register<JavaExec>("bouncingSquares") {
    group = "application"
    description = "Runs 5000 moving, edge-bouncing rectangles in a real window."
    dependsOn(windowFrames.classesTaskName)
    classpath = windowFrames.runtimeClasspath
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
    dependsOn(windowFrames.classesTaskName)
    classpath = windowFrames.runtimeClasspath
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

tasks.register<JavaExec>("graphicsModifiers") {
    group = "application"
    description = "Benchmarks animated UI nodes exercising graphics modifiers."
    dependsOn(windowFrames.classesTaskName)
    classpath = windowFrames.runtimeClasspath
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

tasks.register<JavaExec>("performanceGate") {
    group = "verification"
    description = "Runs the headless composition/render performance regression gate."
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass.set("cn.enaium.compencil.benchmarks.PerformanceGateKt")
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

tasks.register<JavaExec>("scenarios") {
    group = "application"
    description = "Runs multi-scenario UI workloads (layout, effects, text, shapes, lazy)."
    dependsOn(windowFrames.classesTaskName)
    classpath = windowFrames.runtimeClasspath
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
