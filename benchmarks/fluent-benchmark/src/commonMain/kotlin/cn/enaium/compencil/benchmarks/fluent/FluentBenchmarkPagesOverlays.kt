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

package cn.enaium.compencil.benchmarks.fluent

import cn.enaium.compencil.fluent2.Button
import cn.enaium.compencil.fluent2.Dialog
import cn.enaium.compencil.fluent2.DialogActions
import cn.enaium.compencil.fluent2.DialogBody
import cn.enaium.compencil.fluent2.DialogContent
import cn.enaium.compencil.fluent2.DialogSurface
import cn.enaium.compencil.fluent2.DialogTitle
import cn.enaium.compencil.fluent2.FluentButtonAppearance
import cn.enaium.compencil.fluent2.FluentTheme
import cn.enaium.compencil.fluent2.MenuButton
import cn.enaium.compencil.fluent2.MenuItem
import cn.enaium.compencil.foundation.GridCells
import cn.enaium.compencil.foundation.LazyVerticalGrid
import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.RoundedCornerShape
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Column
import cn.enaium.compencil.ui.HorizontalArrangement
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.VerticalArrangement
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.fillMaxSize
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.height
import cn.enaium.compencil.ui.padding

/**
 * Overlay stress page: a scrolling grid of component triggers with many
 * Fluent menus open at once, plus a stack of modal dialogs whose enter
 * animations are repeatedly retriggered by the dynamic workload.
 */
@Composable
internal fun OverlaysBenchmark(state: BenchmarkPageState) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = Modifier.fillMaxSize(),
        state = state.overlaysGridState,
        verticalArrangement = VerticalArrangement.spacedBy(4.dp),
        horizontalArrangement = HorizontalArrangement.spacedBy(4.dp),
    ) {
        items(
            count = BenchmarkCounts.OVERLAY_ITEMS,
            key = { "overlay-cell-$it" },
            contentType = { "overlay-cell" },
        ) { index ->
            OverlayMenuCell(index, state)
        }
    }
    OverlayDialogHost(state)
}

@Composable
private fun OverlayMenuCell(index: Int, state: BenchmarkPageState) {
    FluentCardProbe(state.counters)
    val typography = FluentTheme.typography
    val colors = FluentTheme.colors
    val triggerShape = RoundedCornerShape(FluentTheme.radii.small)
    val expanded = (index % 2) == 0
    Column(
        Modifier.fillMaxWidth().padding(4.dp),
        horizontalAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.fillMaxWidth().height(260.dp),
            verticalArrangement = VerticalArrangement.Center,
        ) {
            MenuButton(
                open = expanded,
                onOpenChange = {},
                modifier = Modifier.fillMaxWidth(),
                content = {
                    Box(
                        Modifier.fillMaxWidth()
                            .height(32.dp)
                            .background(colors.neutralBackground3, triggerShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("Menu ${index + 1}", style = typography.caption1, maxLines = 1)
                    }
                },
                menuContent = {
                    repeat(BenchmarkCounts.OVERLAY_MENU_ITEMS) { itemIndex ->
                        MenuItem(
                            text = "Action ${itemIndex + 1}",
                            onClick = {},
                        )
                    }
                },
            )
        }
    }
}

@Composable
private fun OverlayDialogHost(state: BenchmarkPageState) {
    val phase = state.dynamic.textPhase
    repeat(BenchmarkCounts.OVERLAY_DIALOGS) { index ->
        val open = ((phase + index) % 3) != 0
        if (open) {
            FluentCardProbe(state.counters)
            Dialog(onDismissRequest = {}) {
                OverlayDialogContent(index, state)
            }
        }
    }
}

@Composable
private fun OverlayDialogContent(index: Int, state: BenchmarkPageState) {
    DialogSurface {
        DialogBody {
            DialogTitle("Overlay layer ${index + 1}")
            DialogContent("Scrolling overlay stress · update ${state.dynamic.textPhase}")
            DialogActions {
                Button(
                    onClick = {},
                    appearance = FluentButtonAppearance.Secondary,
                ) {
                    Text("Dismiss")
                }
                Button(
                    onClick = {},
                    appearance = FluentButtonAppearance.Primary,
                ) {
                    Text("Confirm")
                }
            }
        }
    }
}
