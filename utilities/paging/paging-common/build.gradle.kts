/*
 * Copyright 2017 The Android Open Source Project
 * Copyright 2026 Enaium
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
    id("cn.enaium.compencil.kmp")
}

mavenPublishing {
    pom {
        name.set("Compencil Paging Common")
        description.set(
            "AndroidX Paging 3.5.3 core, Pager, RemoteMediator, transforms, load states, and JVM/Android legacy Paging 2 compatibility for Compencil.",
        )
    }
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.atomicfu)
        }

        // Legacy Paging 2 compatibility API and Executor-based transforms are
        // shared by the JVM and Android targets through an extra source directory
        // that keeps the default KMP hierarchy template intact for other targets.
        jvmMain {
            kotlin.srcDir("src/jvmAndAndroidMain/kotlin")
            dependencies {
                api(libs.androidx.arch.core.common)
            }
        }
        androidMain {
            kotlin.srcDir("src/jvmAndAndroidMain/kotlin")
            dependencies {
                api(libs.androidx.arch.core.common)
            }
        }

        commonTest.dependencies {
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}
