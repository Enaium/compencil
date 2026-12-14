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
    `kotlin-dsl`
    alias(libs.plugins.gradle.plugin.publish)
}

group = "cn.enaium.compencil"
version = libs.versions.compencilGradlePlugin.get()

val compilerArtifactVersion = libs.versions.compencil.get()
val generatedPluginResources = layout.buildDirectory.dir("generated/compencilPluginResources")
val generatePluginResources = tasks.register("generateCompencilPluginResources") {
    inputs.property("compilerArtifactVersion", compilerArtifactVersion)
    outputs.dir(generatedPluginResources)
    doLast {
        val file = generatedPluginResources.get()
            .file("cn/enaium/compencil/gradle/compencil-plugin.properties").asFile
        file.parentFile.mkdirs()
        file.writeText("compilerArtifactVersion=$compilerArtifactVersion\n")
    }
}
sourceSets["main"].resources.srcDir(generatePluginResources)

repositories {
    google()
    gradlePluginPortal()
    mavenCentral()
}

dependencies {
    implementation("org.jetbrains.kotlin:kotlin-gradle-plugin:${libs.versions.kotlin.get()}")
    implementation("com.android.tools.build:gradle:${libs.versions.agp.get()}")
    implementation("com.vanniktech:gradle-maven-publish-plugin:${libs.versions.vanniktech.get()}")
}

gradlePlugin {
    website = "https://github.com/Enaium/compencil"
    vcsUrl = "https://github.com/Enaium/compencil.git"
    plugins.register("compencilCompiler") {
        id = "cn.enaium.compencil.compiler"
        implementationClass = "cn.enaium.compencil.gradle.CompencilCompilerPlugin"
        displayName = "Compencil Compiler"
        description = "Kotlin compiler plugin integration for Compencil composable functions."
        tags.add("kotlin")
        tags.add("multiplatform")
        tags.add("compose")
    }
    plugins.named("cn.enaium.compencil.kmp") {
        displayName = "Compencil KMP"
        description = "Convention plugin for Compencil Kotlin Multiplatform modules."
        tags.add("kotlin")
        tags.add("multiplatform")
        tags.add("convention")
    }
}
