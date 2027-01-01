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

package cn.enaium.compencil.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ResourceCodegenTest {

    @Test
    fun parsesPropertiesAndXmlStringsAndGeneratesSafeKotlin() {
        val properties = ResourceCodegen.parseProperties(
            """
            # comment
            app.title=Hello\nWorld
            escaped=price \$5
            colon:value\:with\:colon
            """.trimIndent(),
        )
        assertEquals("Hello\nWorld", properties["app.title"])
        assertEquals("price \$5", properties["escaped"])
        assertEquals("value:with:colon", properties["colon"])

        val xml = ResourceCodegen.parseXmlStrings(
            """<resources><string name="hello">Hello &amp; "world"</string><string name="empty"></string></resources>""",
        )
        assertEquals("Hello & \"world\"", xml["hello"])
        assertEquals("", xml["empty"])

        val generated = ResourceCodegen.generate(
            ResourceCodegenSpec(
                packageName = "sample.resources",
                defaultStrings = mapOf("app.title" to "Hello \"Compencil\"", "1st-key" to "First"),
                localizedStrings = mapOf("zh-CN" to mapOf("app.title" to "你好")),
                fontResources = listOf("fonts/demo.ttf"),
            ),
        )
        assertTrue(generated.contains("package sample.resources"))
        assertTrue(generated.contains("public object GeneratedStringKeys"))
        assertTrue(generated.contains("public const val AppTitle: String = \"app.title\""))
        assertTrue(generated.contains("public const val k_1stKey: String = \"1st-key\""))
        assertTrue(generated.contains("\"fonts/demo.ttf\""))
        assertTrue(generated.contains("ResourceLocale.parse(\"zh-CN\")"))
        assertTrue(generated.contains("ResourceRegistry.install(resources)"))
        assertTrue(generated.contains("Hello \\\"Compencil\\\""))
    }
}
