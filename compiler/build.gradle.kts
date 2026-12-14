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

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.vanniktech.maven.publish)
}

group = "cn.enaium.compencil"
version = libs.versions.compencil.get()

kotlin { jvmToolchain(21) }

val signingKey = providers.gradleProperty("signingInMemoryKey")
    .orElse(providers.environmentVariable("SIGNING_IN_MEMORY_KEY"))
val signingKeyId = providers.gradleProperty("signingInMemoryKeyId")
    .orElse(providers.environmentVariable("SIGNING_IN_MEMORY_KEY_ID"))
val signingPassword = providers.gradleProperty("signingInMemoryKeyPassword")
    .orElse(providers.environmentVariable("SIGNING_IN_MEMORY_KEY_PASSWORD"))
val hasSigningKey = signingKey.isPresent

extensions.configure<com.vanniktech.maven.publish.MavenPublishBaseExtension> {
    configure(com.vanniktech.maven.publish.KotlinJvm(
        javadocJar = com.vanniktech.maven.publish.JavadocJar.Empty(),
        sourcesJar = com.vanniktech.maven.publish.SourcesJar.Sources(),
    ))
    coordinates("cn.enaium.compencil", "compencil-compiler", project.version.toString())
    pom {
        name.set("Compencil Compiler Plugin")
        description.set("The Compencil K2 compiler plugin and grouping contract.")
        url.set("https://github.com/Enaium/compencil")
        licenses {
            license {
                name.set("MIT")
                url.set("https://opensource.org/license/mit")
                distribution.set("repo")
            }
        }
        developers {
            developer {
                id.set("Enaium")
                name.set("Enaium")
            }
        }
        scm {
            url.set("https://github.com/Enaium/compencil")
            connection.set("scm:git:git@github.com:Enaium/compencil.git")
            developerConnection.set("scm:git:git@github.com:Enaium/compencil.git")
        }
    }
    publishToMavenCentral(automaticRelease = false)
    if (hasSigningKey) {
        signAllPublications()
    }
}
if (hasSigningKey) {
    extensions.configure<org.gradle.plugins.signing.SigningExtension> {
        useInMemoryPgpKeys(signingKeyId.orNull, signingKey.get(), signingPassword.orNull)
    }
}

extensions.configure<org.gradle.api.publish.PublishingExtension> {
    repositories {
        maven {
            name = "staging"
            url = rootProject.projectDir.parentFile.resolve("build/staging-repo").toURI()
        }
    }
}

dependencies {
    compileOnly("org.jetbrains.kotlin:kotlin-compiler-embeddable:${libs.versions.kotlin.get()}")
}
