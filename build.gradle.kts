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

import org.gradle.api.tasks.testing.Test

plugins {
    id("org.jetbrains.kotlin.multiplatform") apply false
    id("org.jetbrains.kotlin.jvm") apply false
    id("org.jetbrains.kotlin.plugin.serialization") version libs.versions.kotlin.get() apply false
    id("com.android.kotlin.multiplatform.library") apply false
    id("com.android.application") apply false
    id("org.jetbrains.kotlinx.binary-compatibility-validator") version "0.18.2"
}

val libraryVersion = libs.versions.compencil.get()
val utilityVersions = mapOf(
    "navigation" to libs.versions.navigationUtilities.get(),
    "koin" to libs.versions.koinUtilities.get(),
    "coil" to libs.versions.coilUtilities.get(),
    "paging" to libs.versions.pagingUtilities.get(),
)

allprojects {
    group = "cn.enaium.compencil"
    version = if (project.path.startsWith(":utilities:")) {
        utilityVersions.getValue(project.path.split(':')[2])
    } else {
        libraryVersion
    }
}

subprojects {
    tasks.withType<Test>().configureEach {
        useJUnitPlatform()
    }
}

apiValidation {
    val ignored = mutableListOf(
        "material",
        "fluent",
        "tiny",
        "text",
        "webview",
        "compencil",
        "mvvm",
        "material3-benchmark",
        "fluent-benchmark",
        "compencil-bom",
        "compiler-contract",
    )
    if (providers.gradleProperty("compencilUtilities").orNull != "false") {
        ignored += listOf(
            "navigation-sample",
            "koin-sample",
            "coil-sample",
            "paging-sample",
            "navigation-benchmark",
            "koin-benchmark",
        )
    }
    ignoredProjects.addAll(ignored)
}
