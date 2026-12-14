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
    alias(libs.plugins.kotlin.jvm)
    id("cn.enaium.compencil.compiler")
    application
}

kotlin { jvmToolchain(21) }

dependencies {
    implementation(project(":extensions:navigation:navigation-ui"))
}

application {
    applicationName = "compencil-navigation-benchmark"
    mainClass.set("cn.enaium.compencil.navigation.benchmark.BenchmarkMainKt")
    applicationDefaultJvmArgs = listOf("-Xms256m", "-Xmx512m", "-XX:+UseSerialGC")
}

tasks.register<JavaExec>("benchmark") {
    group = "benchmark"
    description = "Measures Navigation first composition and back-stack recomposition."
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass.set("cn.enaium.compencil.navigation.benchmark.BenchmarkMainKt")
    args(
        providers.gradleProperty("warmup").getOrElse("20"),
        providers.gradleProperty("samples").getOrElse("100"),
    )
    jvmArgs("-Xms256m", "-Xmx512m", "-XX:+UseSerialGC")
}
