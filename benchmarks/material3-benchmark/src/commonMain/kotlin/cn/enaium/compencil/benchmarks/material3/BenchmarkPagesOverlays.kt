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

package cn.enaium.compencil.benchmarks.material3

import cn.enaium.compencil.foundation.GridCells
import cn.enaium.compencil.foundation.LazyVerticalGrid
import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.RoundedCornerShape
import cn.enaium.compencil.material3.Button
import cn.enaium.compencil.material3.Dialog
import cn.enaium.compencil.material3.DropdownMenu
import cn.enaium.compencil.material3.DropdownMenuItem
import cn.enaium.compencil.material3.MaterialTheme
import cn.enaium.compencil.material3.Surface
import cn.enaium.compencil.material3.TextButton
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Column
import cn.enaium.compencil.ui.HorizontalArrangement
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.Row
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.VerticalArrangement
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.boundsInRoot
import cn.enaium.compencil.ui.clickable
import cn.enaium.compencil.ui.fillMaxSize
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.height
import cn.enaium.compencil.ui.onPlaced
import cn.enaium.compencil.ui.padding

/**
 * Overlay stress page: a scrolling grid of component triggers with many
 * dropdown menus open at once, plus a stack of modal dialogs whose enter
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
    BenchmarkCardProbe(state.counters)
    val type = MaterialTheme.typography
    val scheme = MaterialTheme.colorScheme
    val anchor = remember { mutableStateOf(Rect.Empty) }
    val expanded = (index % 2) == 0
    Column(
        Modifier.fillMaxWidth().padding(4.dp),
        horizontalAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.fillMaxWidth().height(260.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier.fillMaxWidth()
                    .height(32.dp)
                    .background(scheme.secondaryContainer, RoundedCornerShape(4.dp))
                    .onPlaced { anchor.value = it.boundsInRoot() }
                    .clickable {},
                contentAlignment = Alignment.Center,
            ) {
                Text("Menu ${index + 1}", style = type.labelSmall, maxLines = 1)
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = {},
            anchor = anchor,
            offset = 2.dp,
        ) {
            repeat(BenchmarkCounts.OVERLAY_MENU_ITEMS) { itemIndex ->
                DropdownMenuItem(
                    text = "Action ${itemIndex + 1}",
                    onClick = {},
                )
            }
        }
    }
}

@Composable
private fun OverlayDialogHost(state: BenchmarkPageState) {
    val phase = state.dynamic.textPhase
    repeat(BenchmarkCounts.OVERLAY_DIALOGS) { index ->
        val open = ((phase + index) % 3) != 0
        if (open) {
            BenchmarkCardProbe(state.counters)
            Dialog(onDismissRequest = {}) {
                OverlayDialogContent(index, state)
            }
        }
    }
}

@Composable
private fun OverlayDialogContent(index: Int, state: BenchmarkPageState) {
    val scheme = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    Surface(
        modifier = Modifier.padding(20.dp),
        shape = MaterialTheme.shapes.large,
        color = scheme.surfaceContainerHigh,
        tonalElevation = 2.dp,
    ) {
        Column(
            Modifier.padding(20.dp),
            verticalArrangement = VerticalArrangement.spacedBy(8.dp),
        ) {
            Text("Overlay layer ${index + 1}", style = type.titleMedium)
            Text(
                "Scrolling overlay stress · update ${state.dynamic.textPhase}",
                style = type.bodySmall,
            )
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = HorizontalArrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Center,
            ) {
                Button(onClick = {}, elevation = 0.dp) { Text("Confirm") }
                TextButton(onClick = {}) { Text("Dismiss") }
            }
        }
    }
}
