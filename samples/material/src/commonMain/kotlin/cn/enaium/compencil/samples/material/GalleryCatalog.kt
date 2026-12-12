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

import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.material3.MaterialTheme
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.MutableState
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.staticCompositionLocalOf
import cn.enaium.compencil.theme.ThemeState
import cn.enaium.compencil.ui.*

internal enum class GalleryLibrary(val title: String) {
    Material("Material 3"), Foundation("Foundation");

    val families: List<GalleryEntry> by lazy {
        when (this) {
            Material -> materialEntries
            Foundation -> foundationEntries
        }.sortedBy { it.title }
    }
    val categories by lazy { GalleryCategory.entries.filter { category -> families.any { it.category == category } } }
    val apiCount by lazy { families.flatMap { it.components }.distinct().size }
}

internal class GalleryNavigation(val theme: ThemeState) {
    var library by mutableStateOf(GalleryLibrary.Material)
        private set
    var category by mutableStateOf<GalleryCategory?>(null)
        private set
    var current by mutableStateOf<GalleryEntry?>(null)
        private set
    var query by mutableStateOf("")
        private set
    val dark: Boolean get() = theme.isDark
    val overlay = mutableStateOf<(@Composable () -> Unit)?>(null)

    fun selectLibrary(next: GalleryLibrary) {
        library = next
        query = ""
        filter(null)
    }

    fun filter(next: GalleryCategory?) {
        category = next
        open(null)
    }

    fun search(text: String) {
        query = text
        open(null)
    }

    fun open(entry: GalleryEntry?) {
        overlay.value = null
        current = entry
    }
}

internal val LocalGalleryOverlay = staticCompositionLocalOf<MutableState<(@Composable () -> Unit)?>> {
    error("A gallery overlay requires MaterialGalleryApp")
}

@Composable
internal fun SampleGroup(title: String, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(bottom = 16.dp), horizontalAlignment = Alignment.TopStart) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.height(10.dp))
        content()
    }
}

@Composable
internal fun SampleNote(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
