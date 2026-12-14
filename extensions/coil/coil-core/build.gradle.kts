/*
 * Copyright © 2026 Coil Contributors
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

import org.jetbrains.kotlin.gradle.plugin.KotlinPlatformType

plugins {
    id("cn.enaium.compencil.kmp")
}

mavenPublishing {
    pom {
        name.set("Compencil Coil Core")
        description.set(
            "Coil 3.7 image loading pipeline, requests, caches and fetchers for Compencil.",
        )
    }
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(project(":graphics"))
            api(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.atomicfu)
            implementation(libs.kotlinx.io.core)
        }

        commonTest.dependencies {
            implementation(libs.kotlinx.coroutines.test)
        }

        // ThorVG is the vector/raster backend for the desktop, Android, native
        // and WasmJS targets. Keeping it in a shared source set prevents the
        // core API from depending on a renderer.
        val thorvgMain by creating {
            dependsOn(commonMain.get())
            dependencies {
                implementation(project(":thorvg"))
            }
        }
        targets.forEach { target ->
            if (target.platformType == KotlinPlatformType.common) return@forEach
            if (target.name in setOf("js", "wasmWasi", "tvosX64", "watchosArm32")) return@forEach
            target.compilations.getByName("main").defaultSourceSet.dependsOn(thorvgMain)
        }

        jsMain.dependencies {
            implementation(libs.kotlinx.browser)
        }

        // kotlinx-io provides a real file system on every Kotlin/Native target,
        // including Android Native. WASM deliberately opts out.
        val nativeMain by creating {
            dependsOn(commonMain.get())
        }
        targets.forEach { target ->
            if (target.platformType == KotlinPlatformType.native) {
                target.compilations.getByName("main").defaultSourceSet.dependsOn(nativeMain)
            }
        }
    }
}
