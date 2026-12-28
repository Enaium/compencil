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

package cn.enaium.compencil.foundation

import cn.enaium.compencil.foundation.lazy.layout.LazyLayout
import cn.enaium.compencil.foundation.lazy.layout.LazyLayoutItemProvider
import cn.enaium.compencil.foundation.lazy.layout.LazyLayoutMeasurePolicy
import cn.enaium.compencil.foundation.text.BasicText
import cn.enaium.compencil.foundation.text.BasicTextField
import cn.enaium.compencil.foundation.text.TextAutoSize
import cn.enaium.compencil.foundation.text.input.TextFieldLineLimits
import cn.enaium.compencil.foundation.text.selection.DisableSelection
import cn.enaium.compencil.foundation.text.selection.SelectionContainer
import cn.enaium.compencil.foundation.text.selection.SelectionState
import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.IntOffset
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.ImageBitmap
import cn.enaium.compencil.graphics.text.TextStyle
import cn.enaium.compencil.graphics.text.sp
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Constraints
import cn.enaium.compencil.ui.boundsInRoot
import cn.enaium.compencil.ui.Key
import cn.enaium.compencil.ui.KeyEvent
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.PointerButton
import cn.enaium.compencil.ui.PointerEvent
import cn.enaium.compencil.ui.PointerEventType
import cn.enaium.compencil.ui.PopupPositionProvider
import cn.enaium.compencil.ui.SemanticsNode
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.TextInputState
import cn.enaium.compencil.ui.TextRange
import cn.enaium.compencil.ui.UiComposition
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.height
import cn.enaium.compencil.ui.offset
import cn.enaium.compencil.ui.onPlaced
import cn.enaium.compencil.ui.semantics
import cn.enaium.compencil.ui.size
import cn.enaium.compencil.ui.width
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FoundationComponentsTest {

    private fun findNode(
        node: SemanticsNode?,
        predicate: (SemanticsNode) -> Boolean,
    ): SemanticsNode? {
        if (node == null) return null
        if (predicate(node)) return node
        for (child in node.children) findNode(child, predicate)?.let { return it }
        return null
    }

    @Test
    fun foundationBasicTextImageAndCanvasExposeContentAndSemantics() {
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            val bitmap = ImageBitmap.filled(4, 4, Color.Red.toArgb())
            var textLayout: cn.enaium.compencil.graphics.text.TextLayoutResult? = null
            ui.setContent {
                Box(Modifier.size(120.dp, 80.dp)) {
                    BasicText(
                        text = "Hello",
                        modifier = Modifier.semantics { label = "basic" },
                        style = TextStyle(fontSize = 20.sp),
                        onTextLayout = { textLayout = it },
                    )
                    Image(
                        bitmap = bitmap,
                        contentDescription = "red image",
                        modifier = Modifier.offset(x = 50.dp).size(10.dp),
                    )
                    Canvas(
                        modifier = Modifier.offset(y = 30.dp).size(10.dp),
                        contentDescription = "drawing",
                    ) {
                        drawRect(Rect(0f, 0f, size.width, size.height), Color.Blue)
                    }
                }
            }
            ui.render(120, 80)
            val root = ui.semanticsTree()
            assertNotNull(findNode(root) { it.properties.label == "basic" })
            assertNotNull(findNode(root) { it.properties.contentDescription == "red image" })
            assertNotNull(findNode(root) { it.properties.contentDescription == "drawing" })
            assertNotNull(textLayout)
        }
    }

    @Test
    fun autoSizeTextChoosesLargestStepThatFits() {
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            var layout: cn.enaium.compencil.graphics.text.TextLayoutResult? = null
            ui.setContent {
                BasicText(
                    text = "WWWWWWWWWW",
                    modifier = Modifier.width(50.dp).height(40.dp),
                    style = TextStyle(fontSize = 8.sp),
                    autoSize = TextAutoSize.StepBased(8.sp, 30.sp, 1.sp),
                    onTextLayout = { layout = it },
                )
            }
            ui.render(50, 40)
            val result = assertNotNull(layout)
            assertTrue(result.layout.width <= 50)
            assertTrue(result.layout.height <= 40)
            assertTrue(result.layout.width > 0)
            assertTrue(result.layout.lineHeight > 10)
        }
    }

    @Test
    fun selectionStateCanSelectReadAndClearAnnotatedText() {
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            val state = SelectionState()
            ui.setContent {
                SelectionContainer(state, Modifier.size(200.dp, 80.dp)) {
                    Text("Alpha Beta")
                }
            }
            ui.render(200, 80)
            assertEquals(listOf("Alpha Beta"), state.selectableTexts.map { it.text })
            state.selectAll()
            assertEquals(listOf("Alpha Beta"), state.selectedTexts.map { it.text })
            state.clear()
            assertTrue(state.selectedTexts.isEmpty())
            state.select(TextRange(0, 5))
            assertEquals(listOf("Alpha"), state.selectedTexts.map { it.text })
            state.extendSelectionByWord()
            assertEquals(listOf("Alpha Beta"), state.selectedTexts.map { it.text })
        }
    }

    @Test
    fun disableSelectionHidesTextFromEnclosingSelectionContainer() {
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            val state = SelectionState()
            ui.setContent {
                SelectionContainer(state, Modifier.size(200.dp, 80.dp)) {
                    DisableSelection { Text("Secret") }
                    Text("Visible")
                }
            }
            ui.render(200, 80)
            assertEquals(listOf("Visible"), state.selectableTexts.map { it.text })
        }
    }

    @Test
    fun togglingDisableSelectionUpdatesSelectableTexts() {
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            val state = SelectionState()
            val hidden = mutableStateOf(true)
            ui.setContent {
                SelectionContainer(state, Modifier.size(200.dp, 80.dp)) {
                    if (hidden.value) {
                        DisableSelection { Text("Secret") }
                    } else {
                        Text("Secret")
                    }
                    Text("Visible")
                }
            }
            ui.render(200, 80)
            assertEquals(listOf("Visible"), state.selectableTexts.map { it.text })
            hidden.value = false
            ui.render(200, 80)
            assertEquals(setOf("Secret", "Visible"), state.selectableTexts.map { it.text }.toSet())
        }
    }

    @Test
    fun basicTooltipIsVisibleAndDismissedThroughState() {
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            val state = BasicTooltipState(initialIsVisible = true)
            assertTrue(state.isPersistent)
            var tooltipComposed = false
            ui.setContent {
                BasicTooltipBox(
                    positionProvider = PopupPositionProvider { _, _, _, _ -> IntOffset.Zero },
                    tooltip = {
                        tooltipComposed = true
                        Text("Tooltip body")
                    },
                    state = state,
                    modifier = Modifier.size(80.dp, 40.dp),
                ) {
                    Text("Trigger")
                }
            }
            ui.render(200, 100)
            assertTrue(tooltipComposed)
            assertNotNull(findNode(ui.semanticsTree()) { it.properties.label == "Tooltip body" })
            state.dismiss()
            ui.render(200, 100)
            assertFalse(state.isVisible)
            assertNull(findNode(ui.semanticsTree()) { it.properties.label == "Tooltip body" })
        }
    }

    @Test
    fun contextMenuStateOpensAndClosesMenuPopup() {
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            val state = ContextMenuState()
            ui.setContent {
                ContextMenuArea(
                    state = state,
                    contextMenu = { Text("Context entry") },
                ) {
                    Text("Area")
                }
            }
            ui.render(200, 100)
            assertNotNull(findNode(ui.semanticsTree()) { it.properties.label == "Area" })
            state.open()
            ui.render(200, 100)
            assertNotNull(findNode(ui.semanticsTree()) { it.properties.label == "Context entry" })
            state.close()
            ui.render(200, 100)
            assertFalse(state.isOpen)
        }
    }

    @Test
    fun contextMenuAreaOpensOnSecondaryClickAndListItemsCloseMenu() {
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            var clicked = false
            ui.setContent {
                ContextMenuArea(
                    items = {
                        listOf(
                            ContextMenuItem("Entry") {
                                clicked = true
                            },
                        )
                    },
                ) {
                    Box(Modifier.size(120.dp, 60.dp)) {
                        Text("Area")
                    }
                }
            }
            ui.render(200, 100)
            ui.pointerEvent(
                PointerEvent(
                    type = PointerEventType.Press,
                    position = cn.enaium.compencil.geometry.Offset(20f, 20f),
                    button = PointerButton.Secondary,
                    uptimeMillis = 0,
                ),
            )
            ui.render(200, 100)
            val entry = assertNotNull(findNode(ui.semanticsTree()) { it.properties.label == "Entry" })
            entry.properties.onClick?.invoke()
            ui.render(200, 100)
            assertTrue(clicked)
            assertNull(findNode(ui.semanticsTree()) { it.properties.label == "Entry" })
        }
    }

    @Test
    fun textFieldLineLimitsMatchLineBasedApi() {
        val defaults = assertNotNull(TextFieldLineLimits.Default as? TextFieldLineLimits.MultiLine)
        assertEquals(1, defaults.minHeightInLines)
        assertEquals(Int.MAX_VALUE, defaults.maxHeightInLines)
        assertEquals("TextFieldLineLimits.SingleLine", TextFieldLineLimits.SingleLine.toString())
        assertFailsWith<IllegalArgumentException> {
            TextFieldLineLimits.MultiLine(minHeightInLines = 3, maxHeightInLines = 2)
        }
    }

    @Test
    fun lazyItemsIndexedAndArrayOverloadsWorkAcrossLayouts() {
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            ui.setContent {
                Box(Modifier.size(200.dp, 200.dp)) {
                    LazyColumn(Modifier.size(80.dp, 120.dp)) {
                        itemsIndexed(listOf("a", "b")) { index, value ->
                            Box(Modifier.fillMaxWidth().height(20.dp).semantics { label = "$index$value" }) {}
                        }
                        items(arrayOf("c")) { value ->
                            Box(Modifier.fillMaxWidth().height(20.dp).semantics { label = value }) {}
                        }
                    }
                    LazyVerticalGrid(
                        columns = GridCells.FixedSize(30.dp),
                        modifier = Modifier.offset(x = 90.dp).size(90.dp, 120.dp),
                    ) {
                        itemsIndexed(arrayOf("x", "y", "z")) { index, value ->
                            Box(Modifier.size(20.dp).semantics { label = "$index$value" }) {}
                        }
                    }
                }
            }
            ui.render(200, 200)
            val root = ui.semanticsTree()
            assertNotNull(findNode(root) { it.properties.label == "0a" })
            assertNotNull(findNode(root) { it.properties.label == "1b" })
            assertNotNull(findNode(root) { it.properties.label == "c" })
            assertNotNull(findNode(root) { it.properties.label == "0x" })
        }
    }

    @Test
    fun pagerStateExposesLayoutInfoAndSnapDistance() {
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            val state = PagerState(0) { 4 }
            ui.setContent {
                HorizontalPager(state, Modifier.size(100.dp, 50.dp)) { page ->
                    Box(Modifier.fillMaxWidth().height(50.dp).semantics { label = "page$page" }) {}
                }
            }
            ui.render(100, 50)
            val info = state.layoutInfo
            assertEquals(100, info.pageSize)
            assertTrue(info.visiblePagesInfo.isNotEmpty())
            val snap = PagerSnapDistance.atMost(1)
            assertEquals(2, snap.calculateTargetPage(1, 5, 100f, 100, 0))
            assertEquals(0, snap.calculateTargetPage(1, -5, -100f, 100, 0))
        }
    }

    @Test
    fun rememberPagerStateAppliesInitialPageOffsetFraction() {
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            var pager: PagerState? = null
            ui.setContent {
                val state = rememberPagerState(
                    initialPage = 1,
                    initialPageOffsetFraction = 0.25f,
                    pageCount = { 4 },
                )
                pager = state
                HorizontalPager(state, Modifier.size(100.dp, 50.dp)) { page ->
                    Box(Modifier.fillMaxWidth().height(50.dp).semantics { label = "offset$page" }) {}
                }
            }
            ui.render(100, 50)
            val state = assertNotNull(pager)
            assertEquals(1, state.currentPage)
            assertTrue(abs(state.currentPageOffsetFraction - 0.25f) < 0.02f)
        }
    }

    @Test
    fun pagerInvokesSuppliedFlingBehaviorOnDragRelease() {
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            val state = PagerState(0) { 3 }
            var invoked = false
            val fling = FlingBehavior { velocity ->
                invoked = velocity != 0f
                0f
            }
            ui.setContent {
                HorizontalPager(
                    state = state,
                    modifier = Modifier.size(100.dp, 50.dp),
                    flingBehavior = fling,
                ) { page ->
                    Box(Modifier.fillMaxWidth().height(50.dp).semantics { label = "fling$page" }) {}
                }
            }
            ui.render(100, 50)
            ui.pointerEvent(
                PointerEvent(
                    PointerEventType.Press,
                    cn.enaium.compencil.geometry.Offset(90f, 25f),
                    uptimeMillis = 0,
                ),
            )
            ui.pointerEvent(
                PointerEvent(
                    PointerEventType.Move,
                    cn.enaium.compencil.geometry.Offset(20f, 25f),
                    uptimeMillis = 20,
                ),
            )
            ui.pointerEvent(
                PointerEvent(
                    PointerEventType.Release,
                    cn.enaium.compencil.geometry.Offset(20f, 25f),
                    uptimeMillis = 30,
                ),
            )
            ui.render(100, 50)
            assertTrue(invoked)
        }
    }

    @Test
    fun fixedSizeGridUsesExactCellCrossSize() {
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            var grid: LazyGridState? = null
            ui.setContent {
                val state = rememberLazyGridState()
                grid = state
                LazyVerticalGrid(
                    columns = GridCells.FixedSize(30.dp),
                    modifier = Modifier.width(100.dp).height(100.dp),
                    state = state,
                ) {
                    items(4) { index ->
                        Box(Modifier.size(20.dp).semantics { label = "fixed$index" }) {}
                    }
                }
            }
            ui.render(100, 100)
            val info = assertNotNull(grid).layoutInfo
            assertEquals(3, info.columns)
            assertEquals(listOf(30, 30, 30), info.visibleItems.take(3).map { it.crossAxisSize })
        }
    }

    @Test
    fun publicLazyLayoutComposesItemProvider() {
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            val provider = object : LazyLayoutItemProvider {
                override val itemCount: Int = 3
                override fun getKey(index: Int): Any = "key-$index"
                @Composable
                override fun Item(index: Int, key: Any) {
                    Box(Modifier.size(60.dp, 20.dp).semantics { label = "lazy$index" }) {}
                }
            }
            ui.setContent {
                LazyLayout(
                    itemProvider = { provider },
                    modifier = Modifier.size(60.dp, 60.dp),
                    measurePolicy = LazyLayoutMeasurePolicy { scope, constraints ->
                        val placeables = (0 until provider.itemCount).flatMap { index ->
                            scope.compose(index).map { it.measure(Constraints(0, constraints.maxWidth, 0, constraints.maxHeight)) }
                        }
                        val width = placeables.maxOfOrNull { it.width } ?: 0
                        val height = placeables.sumOf { it.height }
                        scope.layout(width, height, cn.enaium.compencil.ui.Placement { x, y ->
                            var top = y
                            for (placeable in placeables) {
                                placeable.place(x, top)
                                top += placeable.height
                            }
                        })
                    },
                )
            }
            ui.render(60, 60)
            val root = ui.semanticsTree()
            assertNotNull(findNode(root) { it.properties.label == "lazy0" })
            assertNotNull(findNode(root) { it.properties.label == "lazy2" })
        }
    }

    @Test
    fun foundationTextFieldTypingSequenceKeepsCursorAtEnd() {
        UiComposition().use { ui ->
            val value = mutableStateOf("")
            ui.setContent {
                cn.enaium.compencil.ui.Column {
                    BasicTextField(
                        value = value.value,
                        onValueChange = { value.value = it },
                        modifier = Modifier.width(120.dp).height(30.dp),
                        singleLine = true,
                    )
                    Text(value.value)
                }
            }
            ui.render(160, 60)
            ui.keyEvent(KeyEvent(Key.Tab, true))
            ui.render(160, 60)
            for ((input, expected) in listOf("1" to "1", "2" to "12", "3" to "123")) {
                ui.textInput(input)
                ui.render(160, 60)
                assertEquals(expected, value.value)
                assertEquals(TextInputState(expected, TextRange(expected.length)), ui.textInputState)
            }
        }
    }

    @Test
    fun marqueeSpacingAndLayoutWork() {
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            var bounds: cn.enaium.compencil.geometry.Rect? = null
            ui.setContent {
                Box(Modifier.size(40.dp, 20.dp)) {
                    BasicText(
                        text = "A long marquee line that overflows",
                        modifier = Modifier
                            .onPlaced { bounds = it.boundsInRoot() }
                            .basicMarquee(
                                iterations = 2,
                                spacing = MarqueeSpacing.fractionOfContainer(0.25f),
                                velocity = 30.dp,
                            ),
                    )
                }
            }
            ui.render(40, 20)
            ui.sendFrame(0L)
            ui.sendFrame(16_000_000L)
            ui.render(40, 20)
            val placed = assertNotNull(bounds)
            assertEquals(40f, placed.width)
            assertEquals(0f, placed.left)
        }
    }
}
