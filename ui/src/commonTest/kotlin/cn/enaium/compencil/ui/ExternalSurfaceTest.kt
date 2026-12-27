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

import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.DisplayList
import cn.enaium.compencil.graphics.DrawCommand
import cn.enaium.compencil.graphics.ExternalFrame
import cn.enaium.compencil.graphics.ExternalFrameLease
import cn.enaium.compencil.graphics.ExternalFrameListenerHandle
import cn.enaium.compencil.graphics.ExternalFrameSource
import cn.enaium.compencil.graphics.ExternalImageHandle
import cn.enaium.compencil.graphics.ManagedExternalFrameLease
import cn.enaium.compencil.graphics.OffscreenFrameInfo
import cn.enaium.compencil.graphics.OffscreenFramePool
import cn.enaium.compencil.graphics.OffscreenFrameSize
import cn.enaium.compencil.renderer.SoftwareRenderer
import cn.enaium.compencil.runtime.mutableStateOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class ExternalSurfaceTest {

    private fun publishColor(pool: OffscreenFramePool, color: Color, rotation: Int = 0) {
        val writer = assertNotNull(pool.acquireWriteFrame())
        val image = (writer.handle as ExternalImageHandle.Cpu).image
        image.pixels.fill(color.toArgb())
        writer.publish(
            OffscreenFrameInfo(
                size = pool.size,
                presentationTimeNanos = pool.frameSequence,
                rotationDegrees = rotation,
            ),
        )
    }

    private fun externalCommand(list: DisplayList): DrawCommand.DrawExternalFrame =
        list.commands.filterIsInstance<DrawCommand.DrawExternalFrame>().single()

    @Test
    fun externalSurfaceDrawsLatestFrameWithoutRecomposition() {
        val pool = OffscreenFramePool(size = OffscreenFrameSize(4, 4))
        val renderer = SoftwareRenderer(4, 4, Color.Transparent)
        try {
            publishColor(pool, Color.Red)
            UiComposition().use { ui ->
                ui.density = Density(1f, 1f)
                var compositions = 0
                ui.setContent {
                    compositions++
                    ExternalSurface(pool, Modifier.size(4.dp))
                }
                val firstList = ui.render(4, 4)
                val first = externalCommand(firstList)
                assertEquals(1L, first.frame.sequence)
                renderer.render(firstList)
                assertEquals(Color.Red.toArgb(), renderer.pixels[0])
                val initialCompositions = compositions
                assertTrue(initialCompositions >= 1)

                publishColor(pool, Color.Blue)
                assertTrue(ui.hasFrameWork)
                val secondList = ui.render(4, 4)
                val second = externalCommand(secondList)
                assertEquals(2L, second.frame.sequence)
                renderer.render(secondList)
                assertEquals(Color.Blue.toArgb(), renderer.pixels[0])
                assertEquals(
                    initialCompositions,
                    compositions,
                    "Publishing a video frame must not recompose the UI",
                )
            }
            assertEquals(0, pool.stats.leasedSlots)
        } finally {
            renderer.close()
            pool.close()
        }
    }

    @Test
    fun externalSurfaceHandlesRotationAndDisposal() {
        val pool = OffscreenFramePool(size = OffscreenFrameSize(4, 2))
        try {
            publishColor(pool, Color.Green, rotation = 90)
            UiComposition().use { ui ->
                ui.density = Density(1f, 1f)
                ui.setContent {
                    ExternalSurface(pool, Modifier.size(8.dp))
                }
                val list = ui.render(8, 8)
                assertTrue(list.commands.any { it is DrawCommand.PushTransform })
                val command = externalCommand(list)
                // A quarter turn swaps the destination dimensions before the rotation transform.
                assertEquals(8f, command.destination.width)
                assertEquals(4f, command.destination.height)

                ui.setContent { Box(Modifier.size(1.dp)) {} }
                ui.render(8, 8)
                assertEquals(0, pool.stats.leasedSlots)
            }
        } finally {
            pool.close()
        }
    }

    @Test
    fun externalSurfaceUsesConfiguredFrameDispatcher() {
        val pool = OffscreenFramePool(size = OffscreenFrameSize(4, 4))
        try {
            publishColor(pool, Color.Red)
            val queued = ArrayDeque<() -> Unit>()
            UiComposition().use { ui ->
                ui.density = Density(1f, 1f)
                ui.externalFrameDispatcher = { queued.add(it) }
                ui.setContent {
                    ExternalSurface(pool, Modifier.size(4.dp))
                }
                ui.render(4, 4)
                publishColor(pool, Color.Blue)
                publishColor(pool, Color.Green)
                assertEquals(1, queued.size)
                queued.removeFirst().invoke()
                val list = ui.render(4, 4)
                assertEquals(3L, externalCommand(list).frame.sequence)
            }
        } finally {
            pool.close()
        }
    }

    @Test
    fun frameSizeChangeInvalidatesLayoutButNotComposition() {
        val listeners = ArrayList<() -> Unit>()
        var current: ExternalFrame? = ExternalFrame(
            OffscreenFrameInfo(OffscreenFrameSize(4, 4)),
            ExternalImageHandle.Custom(cn.enaium.compencil.graphics.OffscreenGraphicsApi.Cpu, 1L),
        )
        val source = object : ExternalFrameSource {
            override val latestFrameInfo: OffscreenFrameInfo? get() = current?.info
            override val frameSequence: Long get() = current?.sequence ?: 0L
            override fun acquireLatestFrame(): ExternalFrameLease? =
                current?.let { ManagedExternalFrameLease(it) }
            override fun addFrameAvailableListener(listener: () -> Unit): ExternalFrameListenerHandle {
                listeners.add(listener)
                return ExternalFrameListenerHandle { listeners.remove(listener) }
            }
        }
        fun publish(width: Int, height: Int, sequence: Long) {
            current = ExternalFrame(
                OffscreenFrameInfo(OffscreenFrameSize(width, height)),
                ExternalImageHandle.Custom(cn.enaium.compencil.graphics.OffscreenGraphicsApi.Cpu, sequence),
                sequence,
            )
            listeners.toList().forEach { it() }
        }
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            var compositions = 0
            ui.setContent {
                compositions++
                Box(Modifier.size(20.dp)) {
                    ExternalSurface(source)
                }
            }
            ui.render(20, 20)
            val surface = ui.root.children.single().children.single()
            assertEquals(4, surface.width)
            assertEquals(4, surface.height)
            val initialCompositions = compositions
            publish(8, 6, 1L)
            ui.render(20, 20)
            assertEquals(8, surface.width)
            assertEquals(6, surface.height)
            assertEquals(initialCompositions, compositions)
        }
    }

    @Test
    fun asyncDispatcherDelayedFrameSizeChangeStillInvalidatesLayout() {
        val queued = ArrayDeque<() -> Unit>()
        var current: ExternalFrame? = ExternalFrame(
            OffscreenFrameInfo(OffscreenFrameSize(4, 4)),
            ExternalImageHandle.Custom(cn.enaium.compencil.graphics.OffscreenGraphicsApi.Cpu, 1L),
        )
        val listeners = ArrayList<() -> Unit>()
        val source = object : ExternalFrameSource {
            override val latestFrameInfo: OffscreenFrameInfo? get() = current?.info
            override val frameSequence: Long get() = current?.sequence ?: 0L
            override fun acquireLatestFrame(): ExternalFrameLease? =
                current?.let { ManagedExternalFrameLease(it) }
            override fun addFrameAvailableListener(listener: () -> Unit): ExternalFrameListenerHandle {
                listeners.add(listener)
                return ExternalFrameListenerHandle { listeners.remove(listener) }
            }
        }
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            ui.externalFrameDispatcher = { queued.add(it) }
            ui.setContent {
                Box(Modifier.size(20.dp)) {
                    ExternalSurface(source)
                }
            }
            ui.render(20, 20)
            val surface = ui.root.children.single().children.single()
            assertEquals(4, surface.width)
            assertEquals(4, surface.height)
            current = ExternalFrame(
                OffscreenFrameInfo(OffscreenFrameSize(8, 6)),
                ExternalImageHandle.Custom(cn.enaium.compencil.graphics.OffscreenGraphicsApi.Cpu, 2L),
                1L,
            )
            listeners.toList().forEach { it() }
            assertEquals(1, queued.size)
            // A host render triggered by another invalidation before the queued
            // callback runs must not absorb the pending layout change.
            ui.render(20, 20)
            assertEquals(4, surface.width)
            queued.removeFirst().invoke()
            ui.render(20, 20)
            assertEquals(8, surface.width)
            assertEquals(6, surface.height)
        }
    }

    @Test
    fun zeroAlphaReleasesTheLeaseAndResumesWhenVisible() {
        val pool = OffscreenFramePool(size = OffscreenFrameSize(4, 4))
        try {
            publishColor(pool, Color.Red)
            val alpha = mutableStateOf(1f)
            UiComposition().use { ui ->
                ui.density = Density(1f, 1f)
                ui.setContent {
                    ExternalSurface(pool, Modifier.size(4.dp), alpha = alpha.value)
                }
                val visible = ui.render(4, 4)
                assertEquals(1L, externalCommand(visible).frame.sequence)
                assertEquals(1, pool.stats.leasedSlots)
                alpha.value = 0f
                val hidden = ui.render(4, 4)
                assertTrue(hidden.commands.none { it is DrawCommand.DrawExternalFrame })
                assertEquals(0, pool.stats.leasedSlots)
                alpha.value = 1f
                assertEquals(1L, externalCommand(ui.render(4, 4)).frame.sequence)
                assertEquals(1, pool.stats.leasedSlots)
            }
        } finally {
            pool.close()
        }
    }

    @Test
    fun failedFrameAcquisitionReleasesThePreviousLease() {
        var current: ExternalFrame? = ExternalFrame(
            OffscreenFrameInfo(OffscreenFrameSize(4, 4)),
            ExternalImageHandle.Custom(cn.enaium.compencil.graphics.OffscreenGraphicsApi.Cpu, 1L),
            sequence = 1L,
        )
        val listeners = ArrayList<() -> Unit>()
        var releases = 0
        val source = object : ExternalFrameSource {
            override val latestFrameInfo: OffscreenFrameInfo? get() = current?.info
            override val frameSequence: Long get() = current?.sequence ?: 0L
            override fun acquireLatestFrame(): ExternalFrameLease? =
                current?.let { frame -> ManagedExternalFrameLease(frame) { releases++ } }
            override fun addFrameAvailableListener(listener: () -> Unit): ExternalFrameListenerHandle {
                listeners.add(listener)
                return ExternalFrameListenerHandle { listeners.remove(listener) }
            }
        }
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            ui.setContent {
                ExternalSurface(source, Modifier.size(4.dp))
            }
            ui.render(4, 4)
            assertEquals(0, releases)
            current = null
            listeners.toList().forEach { it() }
            val list = ui.render(4, 4)
            assertTrue(list.commands.none { it is DrawCommand.DrawExternalFrame })
            assertEquals(1, releases)
        }
    }

    @Test
    fun externalSurfaceExposesImageSemantics() {
        val pool = OffscreenFramePool(size = OffscreenFrameSize(8, 8))
        try {
            publishColor(pool, Color.Red)
            UiComposition().use { ui ->
                ui.setContent {
                    ExternalSurface(
                        frameSource = pool,
                        modifier = Modifier.size(8.dp),
                        contentDescription = "Video",
                    )
                }
                ui.render(8, 8)
                val node = assertNotNull(ui.semanticsTree())
                fun find(node: SemanticsNode?): SemanticsNode? {
                    if (node == null) return null
                    if (node.properties.contentDescription == "Video") return node
                    for (child in node.children) find(child)?.let { return it }
                    return null
                }
                assertNotNull(find(node))
            }
        } finally {
            pool.close()
        }
    }
}
