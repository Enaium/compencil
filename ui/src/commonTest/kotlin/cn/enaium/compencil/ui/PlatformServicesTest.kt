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
import cn.enaium.compencil.runtime.CompositionLocalProvider
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PlatformServicesTest {

    @Test
    fun uriAndHapticLocalsCanBeOverriddenByComposition() {
        val opened = mutableListOf<String>()
        val haptics = mutableListOf<HapticFeedbackType>()
        var resolvedUriHandler: UriHandler? = null
        var resolvedHaptic: HapticFeedback? = null
        UiComposition().use { ui ->
            ui.setContent {
                CompositionLocalProvider(
                    LocalUriHandler provides UriHandler { opened.add(it) },
                    LocalHapticFeedback provides object : HapticFeedback {
                        override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
                            haptics.add(hapticFeedbackType)
                        }
                    },
                ) {
                    resolvedUriHandler = LocalUriHandler.current
                    resolvedHaptic = LocalHapticFeedback.current
                }
            }
            ui.render(10, 10)
        }
        resolvedUriHandler!!.openUri("https://example.com")
        resolvedHaptic!!.performHapticFeedback(HapticFeedbackType.Confirm)
        assertEquals(listOf("https://example.com"), opened)
        assertEquals(listOf(HapticFeedbackType.Confirm), haptics)
    }

    @Test
    fun viewConfigurationLocalFeedsPointerInputScope() {
        val custom = object : ViewConfiguration {
            override val touchSlop: Float get() = 24f
            override val longPressTimeoutMillis: Long get() = 700L
            override val doubleTapTimeoutMillis: Long get() = 250L
        }
        var observedSlop = 0f
        var observedTimeout = 0L
        var ran = false
        UiComposition().use { ui ->
            ui.setContent {
                CompositionLocalProvider(LocalViewConfiguration provides custom) {
                    Box(
                        Modifier.size(50.dp) .pointerInput(Unit) {
                            ran = true
                            observedSlop = viewConfiguration.touchSlop
                            observedTimeout = viewConfiguration.longPressTimeoutMillis
                        },
                    ) {}
                }
            }
            ui.render(50, 50)
        }
        assertTrue(ran)
        assertEquals(24f, observedSlop)
        assertEquals(700L, observedTimeout)
        assertEquals(250L, custom.doubleTapTimeoutMillis)
    }

    @Test
    fun defaultsAreNoOpServicesAndDefaultViewConfiguration() {
        assertTrue(LocalUriHandler.defaultValue === NoOpUriHandler)
        assertTrue(LocalHapticFeedback.defaultValue === NoOpHapticFeedback)
        assertEquals(ViewConfiguration.Default.touchSlop, LocalViewConfiguration.defaultValue.touchSlop)
    }
}
