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

import com.vanniktech.maven.publish.JavaPlatform
import com.vanniktech.maven.publish.JavadocJar
import com.vanniktech.maven.publish.KotlinMultiplatform
import com.vanniktech.maven.publish.MavenPublishBaseExtension
import com.vanniktech.maven.publish.SourcesJar
import org.gradle.api.publish.PublishingExtension
import org.gradle.plugins.signing.SigningExtension

apply(plugin = "com.vanniktech.maven.publish")

val signingKey = providers.gradleProperty("signingInMemoryKey")
    .orElse(providers.environmentVariable("SIGNING_IN_MEMORY_KEY"))
val signingKeyId = providers.gradleProperty("signingInMemoryKeyId")
    .orElse(providers.environmentVariable("SIGNING_IN_MEMORY_KEY_ID"))
val signingPassword = providers.gradleProperty("signingInMemoryKeyPassword")
    .orElse(providers.environmentVariable("SIGNING_IN_MEMORY_KEY_PASSWORD"))
val hasSigningKey = signingKey.isPresent
val utilityLicense = project.path.startsWith(":utilities:")

extensions.configure<MavenPublishBaseExtension> {
    if (plugins.hasPlugin("java-platform")) {
        configure(JavaPlatform())
    } else {
        configure(
            KotlinMultiplatform(
                javadocJar = JavadocJar.Empty(),
                sourcesJar = SourcesJar.Sources(),
            ),
        )
    }
    coordinates("cn.enaium.compencil", project.name, project.version.toString())
    pom {
        name.set("Compencil ${project.name}")
        description.set("Compencil Kotlin Multiplatform module ${project.name}.")
        url.set("https://github.com/Enaium/compencil")
        licenses {
            license {
                name.set(if (utilityLicense) "Apache-2.0" else "MIT")
                url.set(
                    if (utilityLicense) {
                        "https://www.apache.org/licenses/LICENSE-2.0"
                    } else {
                        "https://opensource.org/license/mit"
                    },
                )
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
    publishToMavenCentral(automaticRelease = true)
    if (hasSigningKey) {
        signAllPublications()
    }
}

if (hasSigningKey) {
    extensions.configure<SigningExtension> {
        useInMemoryPgpKeys(signingKeyId.orNull, signingKey.get(), signingPassword.orNull)
    }
}

extensions.configure<PublishingExtension> {
    repositories {
        maven {
            name = "staging"
            url = rootProject.layout.buildDirectory.dir("staging-repo").get().asFile.toURI()
        }
    }
}
