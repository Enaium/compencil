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
    id("com.android.application")
}

android {
    namespace = "cn.enaium.compencil.samples.material.android"
    compileSdk = 37

    defaultConfig {
        applicationId = "cn.enaium.compencil.samples.material.android"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }
}

dependencies {
    implementation(project(":samples:material"))
}

val sampleProject = project.parent ?: error("${project.path} must be nested under a KMP sample project")
val nativeAbis = mapOf(
    "androidNativeArm64" to "arm64-v8a",
    "androidNativeArm32" to "armeabi-v7a",
    "androidNativeX64" to "x86_64",
    "androidNativeX86" to "x86",
)
val nativeJniLibs = layout.buildDirectory.dir("generated/compencilNativeJniLibs")
val prepareNativeJniLibs = tasks.register<org.gradle.api.tasks.Sync>("prepareCompencilNativeJniLibs") {
    into(nativeJniLibs)
    nativeAbis.forEach { (target, abi) ->
        from(sampleProject.layout.buildDirectory.dir("bin/$target/mainReleaseShared")) {
            include("libmain.so")
            into(abi)
        }
        val suffix = target.replaceFirstChar { it.uppercase() }
        dependsOn(sampleProject.tasks.named("linkMainReleaseShared$suffix"))
    }
}

androidComponents {
    onVariants { variant ->
        variant.sources.jniLibs?.addStaticSourceDirectory(nativeJniLibs.get().asFile.absolutePath)
    }
}
tasks.named("preBuild") { dependsOn(prepareNativeJniLibs) }
