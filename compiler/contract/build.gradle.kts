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
    id("cn.enaium.compencil.compiler")
}

kotlin { jvmToolchain(21) }

val compilerPluginJar by configurations.creating

dependencies {
    implementation(project(":runtime"))
    testImplementation(project(":ui"))
    testImplementation(libs.kotlin.test.junit5)
    testImplementation("org.jetbrains.kotlin:kotlin-compiler-embeddable:${libs.versions.kotlin.get()}")
    testRuntimeOnly(libs.junit.jupiter.engine)
    testRuntimeOnly(libs.junit.platform.launcher)
    compilerPluginJar("cn.enaium.compencil:compencil-compiler:${libs.versions.compencil.get()}") { isTransitive = false }
}

tasks.test {
    val fixtureClasspath = sourceSets.main.get().runtimeClasspath
    val invalidFixture = layout.projectDirectory.file("fixtures/Invalid.kt")
    inputs.file(invalidFixture)
    inputs.files(compilerPluginJar)
    inputs.files(fixtureClasspath)
    doFirst {
        systemProperty("compencil.plugin.jar", compilerPluginJar.singleFile.absolutePath)
        systemProperty("compencil.fixture.classpath", fixtureClasspath.asPath)
        systemProperty("compencil.invalid.fixture", invalidFixture.asFile.absolutePath)
    }
}
