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

plugins {
    id("cn.enaium.compencil.kmp")
    id("cn.enaium.compencil.compiler")
}

mavenPublishing {
    pom {
        name.set("Compencil Coil Compose")
        description.set(
            "AsyncImage, AsyncImagePainter and image request helpers for Compencil.",
        )
    }
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(project(":extensions:coil:coil"))
            api(project(":ui"))
            implementation(libs.kotlinx.atomicfu)
        }
        commonTest.dependencies {
            implementation(project(":renderer"))
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}
