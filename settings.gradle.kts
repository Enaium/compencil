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
// CI opts out of extensions so core test and publish gates stay focused.
if (providers.gradleProperty("compencilExtensions").orNull != "false") {
    include(":extensions:navigation:navigation-runtime")
    include(":extensions:navigation:navigation-ui")
    include(":extensions:navigation:navigation-benchmark")
    include(":extensions:navigation:navigation-sample")
    include(":extensions:navigation:navigation-sample:android")
    include(":extensions:koin:koin-core")
    include(":extensions:koin:koin-compose")
    include(":extensions:koin:koin-compose-viewmodel")
    include(":extensions:koin:koin-benchmark")
    include(":extensions:koin:koin-sample")
    include(":extensions:koin:koin-sample:android")
    include(":extensions:coil:coil-core")
    include(":extensions:coil:coil")
    include(":extensions:coil:coil-compose")
    include(":extensions:coil:coil-network-core")
    include(":extensions:coil:coil-network-cache-control")
    include(":extensions:coil:coil-sample")
    include(":extensions:coil:coil-sample:android")
    include(":extensions:paging:paging-common")
    include(":extensions:paging:paging-compose")
    include(":extensions:paging:paging-testing")
    include(":extensions:paging:paging-sample")
    include(":extensions:paging:paging-sample:android")
}
include(":samples:material")
include(":samples:material:android")
include(":samples:fluent")
include(":samples:fluent:android")
include(":samples:tiny")
include(":samples:tiny:android")
include(":benchmarks:compencil")
include(":benchmarks:native")
include(":compiler-contract")
project(":compiler-contract").projectDir = file("compiler/contract")
