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

import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.ColorFilter
import cn.enaium.compencil.graphics.DrawCommand
import cn.enaium.compencil.graphics.FilterQuality
import cn.enaium.compencil.graphics.ImageAnimationInfo
import cn.enaium.compencil.graphics.ImageBitmap
import cn.enaium.compencil.graphics.ImageDecoder
import cn.enaium.compencil.graphics.ImageDecoders
import cn.enaium.compencil.graphics.ImageSource
import cn.enaium.compencil.renderer.SoftwareRenderer
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.theme.SystemAppearance
import cn.enaium.compencil.ui.BitmapPainter
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Constraints
import cn.enaium.compencil.ui.ContentScale
import cn.enaium.compencil.ui.LocalResources
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.Orientation
import cn.enaium.compencil.ui.Resources
import cn.enaium.compencil.ui.SemanticsNode
import cn.enaium.compencil.ui.SemanticsRole
import cn.enaium.compencil.ui.UiComposition
import cn.enaium.compencil.ui.size
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class FoundationImageAndHelpersTest {

    private class FrameDecoder : ImageDecoder {
        override val name: String = "Foundation test frames"
        override fun supports(source: ImageSource): Boolean = source.format == "foundationframes"
        override fun decode(source: ImageSource, width: Int?, height: Int?): ImageBitmap = frame(0, width, height)
        override fun animationInfo(source: ImageSource): ImageAnimationInfo = ImageAnimationInfo(3, 300)
        override fun decodeFrame(
            source: ImageSource,
            frame: Int,
            width: Int?,
            height: Int?,
        ): ImageBitmap = frame(frame, width, height)

        private fun frame(frame: Int, width: Int?, height: Int?): ImageBitmap {
            val color = when (frame.coerceIn(0, 2)) {
                0 -> Color.Red.toArgb()
                1 -> Color.Green.toArgb()
                else -> Color.Blue.toArgb()
            }
            val w = width ?: 4
            val h = height ?: 4
            return ImageBitmap(w, h, IntArray(w * h) { color })
        }
    }

    private fun findSemantics(
        node: SemanticsNode?,
        predicate: (SemanticsNode) -> Boolean,
    ): SemanticsNode? {
        if (node == null) return null
        if (predicate(node)) return node
        for (child in node.children) findSemantics(child, predicate)?.let { return it }
        return null
    }

    @Test
    fun foundationImageExposesFilterClipTintAndSemantics() {
        val bitmap = ImageBitmap.filled(4, 4, Color.White.toArgb())
        val renderer = SoftwareRenderer(4, 4, Color.Transparent)
        try {
            UiComposition().use { ui ->
                ui.density = Density(1f, 1f)
                ui.setContent {
                    Image(
                        painter = BitmapPainter(bitmap),
                        contentDescription = "tinted image",
                        modifier = Modifier.size(4.dp),
                        contentScale = ContentScale.FillBounds,
                        colorFilter = ColorFilter.tint(Color.Red),
                        filterQuality = FilterQuality.Nearest,
                        clipToBounds = false,
                    )
                }
                val list = ui.render(4, 4)
                val drawImage = list.commands.filterIsInstance<DrawCommand.DrawImage>().single()
                assertEquals(FilterQuality.Nearest, drawImage.filterQuality)
                renderer.render(list)
                assertEquals(Color.Red.toArgb(), renderer.pixels[0])
                val semantics = assertNotNull(
                    findSemantics(ui.semanticsTree()) { it.properties.contentDescription == "tinted image" },
                )
                assertEquals(SemanticsRole.Image, semantics.properties.role)
            }
        } finally {
            renderer.close()
        }
    }

    @Test
    fun foundationImageClipControlsOverflowingNoneScaleContent() {
        val bitmap = ImageBitmap.filled(4, 4, Color.Red.toArgb())
        fun overflowPixel(clipToBounds: Boolean): Int {
            val renderer = SoftwareRenderer(4, 4, Color.Transparent)
            try {
                UiComposition().use { ui ->
                    ui.density = Density(1f, 1f)
                    ui.setContent {
                        Box(Modifier.size(2.dp)) {
                            Image(
                                bitmap = bitmap,
                                contentDescription = null,
                                modifier = Modifier.size(2.dp),
                                contentScale = ContentScale.None,
                                clipToBounds = clipToBounds,
                            )
                        }
                    }
                    renderer.render(ui.render(4, 4))
                    return renderer.pixels[2 * 4 + 2]
                }
            } finally {
                renderer.close()
            }
        }
        assertEquals(Color.Transparent.toArgb(), overflowPixel(true))
        assertEquals(Color.Red.toArgb(), overflowPixel(false))
    }

    @Test
    fun foundationImageReadsResourcesAndAnimatedFrames() {
        val decoder = FrameDecoder()
        ImageDecoders.register(decoder)
        val source = ImageSource(byteArrayOf(1), format = "foundationframes", width = 4, height = 4)
        val bitmap = ImageBitmap.filled(4, 4, Color.Blue.toArgb())
        val resources = object : Resources {
            override fun getImageBitmap(id: Int): ImageBitmap? = if (id == 7) bitmap else null
        }
        val renderer = SoftwareRenderer(4, 4, Color.Transparent)
        try {
            UiComposition().use { ui ->
                ui.density = Density(1f, 1f)
                ui.setContent {
                    CompositionLocalProvider(LocalResources provides resources) {
                        Image(painterResource(7), "resource image", Modifier.size(4.dp))
                    }
                }
                renderer.render(ui.render(4, 4))
                assertEquals(Color.Blue.toArgb(), renderer.pixels[0])
                assertNotNull(findSemantics(ui.semanticsTree()) { it.properties.contentDescription == "resource image" })

                ui.setContent {
                    CompositionLocalProvider(LocalResources provides resources) {
                        Image(
                            bitmap = requireNotNull(imageResource(7)),
                            contentDescription = "bitmap image",
                            modifier = Modifier.size(4.dp),
                        )
                    }
                }
                renderer.render(ui.render(4, 4))
                assertEquals(Color.Blue.toArgb(), renderer.pixels[0])
                assertNotNull(findSemantics(ui.semanticsTree()) { it.properties.contentDescription == "bitmap image" })

                ui.setContent {
                    AnimatedImage(source, "animated image", Modifier.size(4.dp), frame = 1)
                }
                renderer.render(ui.render(4, 4))
                assertEquals(Color.Green.toArgb(), renderer.pixels[0])
            }
        } finally {
            renderer.close()
            ImageDecoders.unregister(decoder)
        }
    }

    @Test
    fun foundationIconSupportsPainterAndBitmapTint() {
        val bitmap = ImageBitmap.filled(4, 4, Color.White.toArgb())
        val renderer = SoftwareRenderer(4, 4, Color.Transparent)
        try {
            UiComposition().use { ui ->
                ui.density = Density(1f, 1f)
                ui.setContent {
                    Icon(
                        painter = BitmapPainter(bitmap),
                        contentDescription = "painter icon",
                        modifier = Modifier.size(4.dp),
                        tint = Color.Blue,
                    )
                }
                renderer.render(ui.render(4, 4))
                assertEquals(Color.Blue, Color.fromArgb(renderer.pixels[0]))
                val painterSemantics = assertNotNull(
                    findSemantics(ui.semanticsTree()) { it.properties.contentDescription == "painter icon" },
                )
                assertEquals(SemanticsRole.Image, painterSemantics.properties.role)

                ui.setContent {
                    Icon(
                        image = bitmap,
                        contentDescription = "bitmap icon",
                        modifier = Modifier.size(4.dp),
                        tint = Color.Red,
                        filterQuality = FilterQuality.Nearest,
                    )
                }
                renderer.render(ui.render(4, 4))
                assertEquals(Color.Red, Color.fromArgb(renderer.pixels[0]))
                assertNotNull(findSemantics(ui.semanticsTree()) { it.properties.contentDescription == "bitmap icon" })
            }
        } finally {
            renderer.close()
        }
    }

    @Test
    fun foundationSystemThemeFollowsHostAppearance() {
        UiComposition().use { ui ->
            var dark: Boolean? = null
            ui.systemAppearance = SystemAppearance.Dark
            ui.setContent {
                dark = isSystemInDarkTheme()
            }
            ui.render(10, 10)
            assertTrue(assertNotNull(dark))
            ui.systemAppearance = SystemAppearance.Light
            ui.render(10, 10)
            assertFalse(assertNotNull(dark))
        }
    }

    @Test
    fun scrollableContainerConstraintsRejectUnboundedMainAxis() {
        assertFailsWith<IllegalStateException> {
            checkScrollableContainerConstraints(
                Constraints(0, 100, 0, Constraints.Infinity),
                Orientation.Vertical,
            )
        }
        assertFailsWith<IllegalStateException> {
            checkScrollableContainerConstraints(
                Constraints(0, Constraints.Infinity, 0, 100),
                Orientation.Horizontal,
            )
        }
        checkScrollableContainerConstraints(Constraints(0, Constraints.Infinity, 0, 100), Orientation.Vertical)
        checkScrollableContainerConstraints(Constraints(0, 100, 0, Constraints.Infinity), Orientation.Horizontal)
        checkScrollableContainerConstraints(Constraints.fixed(10, 10), Orientation.Vertical)
        checkScrollableContainerConstraints(Constraints.fixed(10, 10), Orientation.Horizontal)
    }
}
