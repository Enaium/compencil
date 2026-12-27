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
    id("cn.enaium.compencil.kmp")
    id("cn.enaium.compencil.compiler")
    id("org.jetbrains.kotlin.plugin.serialization")
}

mavenPublishing {
    pom {
        name.set("Compencil Navigation Runtime")
        description.set(
            "Observable back stack, navigation keys, entries, metadata, " +
                "entry providers and saveable state decorators for Compencil.",
        )
    }
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.runtime)
            api(projects.lifecycleViewmodel)
            api(libs.kotlinx.serialization.core)
            api(libs.kotlinx.serialization.json)
        }
        commonTest.dependencies {
            implementation(projects.ui)
            implementation(projects.renderer)
        }
    }
}
