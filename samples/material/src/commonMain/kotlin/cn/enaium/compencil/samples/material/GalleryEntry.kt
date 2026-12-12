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

package cn.enaium.compencil.samples.material

import cn.enaium.compencil.runtime.Composable

internal enum class GalleryCategory { Actions, Inputs, Navigation, Surfaces, Feedback, Layout, Display, Motion }

internal enum class GalleryArt {
    Buttons, Fab, Selection, Switch, Slider, Field, Chips, Card, List, AppBar, Navigation, Tabs,
    Dialog, Snackbar, Badge, Progress, Divider, Layout, Type, Artwork, Grid, Scroll, Motion,
}

internal data class GalleryEntry(
    val title: String,
    val category: GalleryCategory,
    val art: GalleryArt,
    val summary: String,
    val components: List<String>,
    val demo: @Composable () -> Unit,
) {
    fun matches(query: String): Boolean = title.contains(query, ignoreCase = true) ||
        components.any { it.contains(query, ignoreCase = true) } || summary.contains(query, ignoreCase = true)
}
