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

import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("com.android.kotlin.multiplatform.library")
    id("cn.enaium.compencil.compiler")
}

kotlin {
    jvmToolchain(21)

    android {
        namespace = "cn.enaium.compencil.navigation.sample"
        compileSdk = 37
        minSdk = 24
    }

    jvm {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_21)
        }

        @OptIn(ExperimentalKotlinGradlePluginApi::class)
        binaries {
            executable {
                mainClass.set("cn.enaium.compencil.navigation.sample.MainKt")
                if (System.getProperty("os.name").startsWith("Mac")) {
                    applicationDefaultJvmArgs.add("-XstartOnFirstThread")
                }
            }
        }

        @OptIn(ExperimentalKotlinGradlePluginApi::class)
        mainRun {
            mainClass.set("cn.enaium.compencil.navigation.sample.MainKt")
        }
    }

    js {
        browser()
        binaries.executable()
    }

    wasmJs {
        browser()
        binaries.executable()
    }

    listOf(macosArm64(), macosX64(), linuxX64(), linuxArm64(), mingwX64()).forEach { desktop ->
        desktop.binaries.executable { entryPoint = "cn.enaium.compencil.navigation.sample.main" }
    }

    listOf(iosArm64(), iosX64(), iosSimulatorArm64()).forEach { ios ->
        ios.binaries.framework {
            baseName = "NavigationSample"
            isStatic = false
        }
    }

    applyDefaultHierarchyTemplate()

    sourceSets {
        commonMain.dependencies {
            implementation(project(":extensions:navigation:navigation-ui"))
            implementation(project(":material3"))
        }
        jvmMain.get().kotlin.srcDir("src/desktopMain/kotlin")
        jvmMain.dependencies {
            implementation(project(":platform-sdl"))
            implementation(project(":thorvg"))
        }
        listOf(jsMain, wasmJsMain).forEach { sourceSet ->
            sourceSet.configure {
                dependencies {
                    implementation(project(":platform-web"))
                }
            }
        }
        nativeMain.get().kotlin.srcDir("src/desktopMain/kotlin")
        nativeMain.dependencies {
            implementation(project(":platform-sdl"))
            implementation(project(":thorvg"))
        }
        val androidMain by getting {
            dependencies {
                implementation(project(":platform-sdl"))
            }
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(project(":renderer"))
        }
    }
}

tasks.withType<org.gradle.api.tasks.JavaExec>().configureEach {
    if (name == "jvmRun" && System.getProperty("os.name").startsWith("Mac")) {
        jvmArgs("-XstartOnFirstThread")
    }
}
