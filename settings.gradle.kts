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

enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

pluginManagement {
    repositories {
        google()
        gradlePluginPortal()
        mavenCentral()
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "compencil"

includeBuild("build-logic")
includeBuild("compiler")

include(":geometry")
include(":runtime")
include(":lifecycle")
include(":lifecycle-viewmodel")
include(":theme-core")
include(":graphics")
include(":renderer")
include(":ui")
include(":animation")
include(":foundation")
include(":material3")
include(":fluent2")
include(":theme")
include(":platform")
include(":platform-sdl")
include(":platform-web")
include(":thorvg")
include(":testing")
include(":compencil-bom")
// CI opts out of utilities so core test and publish gates stay focused.
if (providers.gradleProperty("compencilUtilities").orNull != "false") {
    include(":utilities:navigation:navigation-runtime")
    include(":utilities:navigation:navigation-ui")
    include(":utilities:navigation:navigation-benchmark")
    include(":utilities:navigation:navigation-sample")
    include(":utilities:navigation:navigation-sample:android")
    include(":utilities:koin:koin-core")
    include(":utilities:koin:koin-annotations")
    include(":utilities:koin:koin-core-annotations")
    include(":utilities:koin:koin-core-coroutines")
    include(":utilities:koin:koin-compose")
    include(":utilities:koin:koin-test")
    include(":utilities:koin:koin-compose-navigation3")
    include(":utilities:koin:koin-compose-viewmodel")
    include(":utilities:koin:koin-benchmark")
    include(":utilities:koin:koin-sample")
    include(":utilities:koin:koin-sample:android")
    include(":utilities:coil:coil-core")
    include(":utilities:coil:coil")
    include(":utilities:coil:coil-compose")
    include(":utilities:coil:coil-network-core")
    include(":utilities:coil:coil-network-cache-control")
    include(":utilities:coil:coil-sample")
    include(":utilities:coil:coil-sample:android")
    include(":utilities:paging:paging-common")
    include(":utilities:paging:paging-compose")
    include(":utilities:paging:paging-testing")
    include(":utilities:paging:paging-sample")
    include(":utilities:paging:paging-sample:android")
}
include(":samples:material")
include(":samples:material:android")
include(":samples:fluent")
include(":samples:fluent:android")
include(":samples:tiny")
include(":samples:tiny:android")
include(":samples:webview")
include(":samples:webview:android")
include(":samples:text")
include(":samples:text:android")
include(":benchmarks:compencil")
include(":benchmarks:mvvm")
include(":benchmarks:material3-benchmark")
include(":benchmarks:fluent-benchmark")
include(":compiler-contract")
project(":compiler-contract").projectDir = file("compiler/contract")
