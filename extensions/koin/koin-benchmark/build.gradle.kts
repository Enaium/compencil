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
    alias(libs.plugins.kotlin.jvm)
    id("cn.enaium.compencil.compiler")
    application
}

kotlin { jvmToolchain(21) }

dependencies {
    implementation(project(":extensions:koin:koin-core"))
    implementation(project(":extensions:koin:koin-compose"))
    implementation(project(":extensions:koin:koin-compose-viewmodel"))
    implementation(project(":lifecycle-viewmodel"))
    implementation(project(":ui"))
}

application {
    applicationName = "compencil-koin-benchmark"
    mainClass.set("cn.enaium.compencil.koin.benchmark.KoinBenchmarkMainKt")
    applicationDefaultJvmArgs = listOf("-Xms256m", "-Xmx512m", "-XX:+UseSerialGC")
}

tasks.register<JavaExec>("benchmark") {
    group = "benchmark"
    description = "Measures Koin core resolution, scopes, ViewModels, and Compencil composition."
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass.set("cn.enaium.compencil.koin.benchmark.KoinBenchmarkMainKt")
    args(
        providers.gradleProperty("warmup").getOrElse("20"),
        providers.gradleProperty("samples").getOrElse("100"),
    )
    jvmArgs("-Xms256m", "-Xmx512m", "-XX:+UseSerialGC")
}
