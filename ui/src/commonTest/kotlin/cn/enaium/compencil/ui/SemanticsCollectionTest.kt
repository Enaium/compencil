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

import cn.enaium.compencil.geometry.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class SemanticsCollectionTest {

    @Test
    fun collectionItemErrorAndMaxLengthReachTheSemanticsTree() {
        UiComposition().use { ui ->
            ui.setContent {
                Column(
                    Modifier.size(120.dp, 80.dp).semantics(mergeDescendants = true) {
                        collectionInfo(rowCount = 2, columnCount = 3, hierarchical = true)
                        error("Choose an item")
                        maxTextLength(32)
                    },
                ) {
                    Box(
                        Modifier.size(20.dp, 20.dp).semantics {
                            collectionItemInfo(rowIndex = 1, rowSpan = 1, columnIndex = 2, columnSpan = 2)
                        },
                    ) {}
                }
            }
            ui.render(120, 80)
            val root = assertNotNull(ui.semanticsTree())
            val collection = root.children.single()
            val properties = collection.properties
            assertEquals(CollectionInfo(rowCount = 2, columnCount = 3, hierarchical = true), properties.collectionInfo)
            assertEquals(CollectionItemInfo(rowIndex = 1, rowSpan = 1, columnIndex = 2, columnSpan = 2), properties.collectionItemInfo)
            assertEquals("Choose an item", properties.error)
            assertEquals(32, properties.maxTextLength)
        }
    }

    @Test
    fun semanticsConfigurationBuildsCollectionAndEditorProperties() {
        val properties = SemanticsConfiguration().apply {
            role = SemanticsRole.Grid
            collectionInfo(rowCount = 4, columnCount = 5)
            collectionItemInfo(rowIndex = 0, rowSpan = 2, columnIndex = 1, columnSpan = 3)
            error("Invalid cell")
            maxTextLength(64)
        }.build()
        assertEquals(CollectionInfo(rowCount = 4, columnCount = 5, hierarchical = false), properties.collectionInfo)
        assertEquals(CollectionItemInfo(rowIndex = 0, rowSpan = 2, columnIndex = 1, columnSpan = 3), properties.collectionItemInfo)
        assertEquals("Invalid cell", properties.error)
        assertEquals(64, properties.maxTextLength)
    }
}
