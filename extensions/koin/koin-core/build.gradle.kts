/*
 * Copyright © 2017-Present the original author or authors.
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
        name.set("Compencil Koin Core")
        description.set(
            "Koin 4.2.2 core ported to Compencil's multiplatform target matrix.",
        )
    }
}

kotlin {
    sourceSets {
        jsMain.dependencies {
            implementation(libs.stately.concurrency)
            implementation(libs.stately.concurrent.collections)
        }
        wasmJsMain.dependencies {
            implementation(libs.stately.concurrency)
            implementation(libs.stately.concurrent.collections)
        }
        nativeMain.dependencies {
            implementation(libs.stately.concurrency)
            implementation(libs.stately.concurrent.collections)
        }
    }
}
