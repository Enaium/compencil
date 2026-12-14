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
}

mavenPublishing {
    pom {
        name.set("Compencil Coil Network Core")
        description.set(
            "NetworkClient, NetworkFetcher and HTTP request APIs for the Compencil Coil port; " +
                "transport engines are provided by the application.",
        )
    }
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(project(":extensions:coil:coil-core"))
            implementation(libs.kotlinx.atomicfu)
        }
        commonTest.dependencies {
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}
