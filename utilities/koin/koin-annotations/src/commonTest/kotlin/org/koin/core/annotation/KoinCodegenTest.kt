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

package org.koin.core.annotation

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class KoinCodegenTest {

    @Test
    fun scansAnnotationsAndGeneratesModuleWithoutCompilerPlugin() {
        val source = """
            @Module
            class AppModule {
                @Single(createdAtStart = true)
                fun provideRepo(@Named("remote") client: HttpClient): Repository = Repository(client)
            }

            @Single(binds = [Service::class])
            class Service(@Property("endpoint") val endpoint: String)

            @Factory
            class Presenter(val repository: Repository)
        """.trimIndent()
        val spec = KoinCodegen.scan(source, "sample.di", "App")
        assertEquals(3, spec.definitions.size)
        val generated = KoinCodegen.generate(spec)
        assertTrue(generated.contains("public val AppModule: Module"))
        assertTrue(generated.contains("buildSingle(kclass = Repository::class"))
        assertTrue(generated.contains("buildSingle(kclass = Service::class"))
        assertTrue(generated.contains(".bind(Service::class)"))
        assertTrue(generated.contains("getProperty(\"endpoint\")"))
        assertTrue(generated.contains("get(qualifier = named(\"remote\"))"))
        assertTrue(generated.contains("buildFactory(kclass = Presenter::class"))
        assertTrue(generated.contains("get()"))
    }

    @Test
    fun generatesScopedDefinitionsAndIncludes() {
        val spec = KoinModuleCodegenSpec(
            packageName = "sample.di",
            moduleName = "Feature",
            includes = listOf("CoreModule"),
            definitions = listOf(
                KoinDefinitionSpec(
                    type = "Session",
                    kind = KoinDefinitionKind.Scoped,
                    scope = "UserScope::class",
                    binds = listOf("AutoCloseable"),
                ),
            ),
        )
        val generated = KoinCodegen.generate(spec)
        assertTrue(generated.contains("includes(CoreModule)"))
        assertTrue(generated.contains("scope(typeQualifier(UserScope::class))"))
        assertTrue(generated.contains("buildScoped(kclass = Session::class"))
        assertTrue(generated.contains(".bind(AutoCloseable::class)"))
        assertTrue(generated.contains("public val FeatureModule: Module"))
    }
}
