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

package cn.enaium.compencil.contract

import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.Composition
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.Recomposer
import cn.enaium.compencil.runtime.mutableIntStateOf
import cn.enaium.compencil.runtime.staticCompositionLocalOf
import kotlin.test.Test
import kotlin.test.assertEquals

private val LocalStaticProbe = staticCompositionLocalOf { 0 }
private var staticChildRuns = 0
private var staticSeen = -1
private val staticChildDriver = mutableIntStateOf(0)

@Composable
private fun staticProbeChild() {
    staticChildRuns++
    staticSeen = LocalStaticProbe.current
    staticChildDriver.intValue
}

class CompilerParityExtraTest {

    @Test
    fun staticLocalChangesDoNotRestartSkippedChildren() {
        staticChildRuns = 0
        staticSeen = -1
        staticChildDriver.intValue = 0
        val staticValue = mutableIntStateOf(1)
        val parentTick = mutableIntStateOf(0)
        Recomposer().use { recomposer ->
            val scope = recomposer.createHeadlessScope {
                parentTick.intValue
                CompositionLocalProvider(LocalStaticProbe provides staticValue.intValue) {
                    staticProbeChild()
                }
            }
            scope.recomposeNow()
            assertEquals(1, staticChildRuns)
            assertEquals(1, staticSeen)
            staticValue.intValue = 2
            recomposer.performRecompose()
            assertEquals(1, staticChildRuns)
            assertEquals(1, staticSeen)
            staticChildDriver.intValue = 1
            recomposer.performRecompose()
            assertEquals(2, staticChildRuns)
            assertEquals(2, staticSeen)
        }
    }

    @Test
    fun genericComposableCompilesAndRunsWithRemember() {
        val values = ArrayList<String>()
        Composition().use { composition ->
            composition.setContent {
                genericComposable("first") { values.add("$it:${it.length}") }
            }
            assertEquals(listOf("first:5"), values)
        }
    }
}
