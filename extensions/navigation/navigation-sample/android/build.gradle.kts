/*
 * Copyright © 2025 The Android Open Source Project
 * Copyright © 2026 Enaium
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

plugins {
    id("com.android.application")
}

android {
    namespace = "cn.enaium.compencil.navigation.sample.android"
    compileSdk = 37

    defaultConfig {
        applicationId = "cn.enaium.compencil.navigation.sample.android"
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
    implementation(project(":extensions:navigation:navigation-sample"))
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
