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
import cn.enaium.compencil.runtime.DisposableEffect
import cn.enaium.compencil.runtime.LaunchedEffect
import cn.enaium.compencil.runtime.Recomposer
import cn.enaium.compencil.runtime.compositionLocalOf
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.key
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.rememberCoroutineScope
import java.io.ByteArrayOutputStream
import java.io.PrintStream
import java.nio.file.Files
import kotlin.test.*
import org.jetbrains.kotlin.cli.common.ExitCode
import org.jetbrains.kotlin.cli.jvm.K2JVMCompiler
import kotlinx.coroutines.Job

private object Observations {
    val state = mutableStateOf(0)
    val local = compositionLocalOf { "default" }
    val results = mutableListOf<String>()
}

@Composable
private fun readChild(multiplier: Int) {
    Observations.results.add("${Observations.local.current}:${Observations.state.value * multiplier}")
}

private class UnstableHolder(var value: Int)

@Composable
private fun readUnstableChild(holder: UnstableHolder) {
    Observations.results.add("unstable:${holder.value}:${Observations.state.value}")
}

class CompilerContractTest {
    @Test
    fun stateRestartsTheChildAndParametersAndLocalsInvalidateSkippedCalls() {
        Observations.results.clear()
        Observations.state.value = 2
        Recomposer().use { recomposer ->
            val multiplier = mutableStateOf(3)
            val prefix = mutableStateOf("initial")
            val enabled = mutableStateOf(true)
            var parents = 0
            val scope = recomposer.createHeadlessScope {
                parents++
                CompositionLocalProvider(Observations.local provides prefix.value) {
                    if (enabled.value) readChild(multiplier.value)
                }
            }
            scope.recomposeNow()
            scope.recomposeNow()
            assertEquals(listOf("initial:6"), Observations.results)
            Observations.state.value = 4
            assertTrue(recomposer.performRecompose())
            assertEquals(2, parents)
            multiplier.value = 5
            recomposer.performRecompose()
            prefix.value = "changed"
            recomposer.performRecompose()
            assertEquals(listOf("initial:6", "initial:12", "initial:20", "changed:20"), Observations.results)
            enabled.value = false
            recomposer.performRecompose()
            Observations.state.value = 8
            assertFalse(recomposer.performRecompose())
        }
    }

    @Test
    fun unstableParameterChildrenKeepRestartScopesButDoNotSkipParentUpdates() {
        Observations.results.clear()
        Observations.state.value = 1
        val holder = UnstableHolder(1)
        val parentTick = mutableStateOf(0)
        var parents = 0
        Recomposer().use { recomposer ->
            val scope = recomposer.createHeadlessScope {
                parents++
                parentTick.value
                readUnstableChild(holder)
            }
            scope.recomposeNow()
            assertEquals(listOf("unstable:1:1"), Observations.results)
            Observations.state.value = 2
            assertTrue(recomposer.performRecompose())
            assertEquals(1, parents, "state change in a child should not recompose its parent")
            assertEquals("unstable:1:2", Observations.results.last())
            holder.value = 9
            parentTick.value = 1
            assertTrue(recomposer.performRecompose())
            assertEquals(2, parents)
            assertEquals("unstable:9:2", Observations.results.last())
            assertEquals(3, Observations.results.size)
        }
    }

    @Test
    fun externalCallsLambdasAndConditionalExitsRetainTheirOwnGroups() {
        Composition().use { composition ->
            val enabled = mutableStateOf(true)
            val fail = mutableStateOf(false)
            val calls = mutableListOf<List<Any>>()
            val dropped = mutableListOf<Any>()
            val delegate: Content = LibraryContent()
            composition.setContent {
                val branch = if (enabled.value) {
                    val value = token()
                    DisposableEffect(Unit) { onDispose { dropped.add(value) } }
                    value
                } else Unit
                val lambda: @Composable () -> Any = { token() }
                val siblings = twice(lambda)
                val handled = try { delegate.render(fail.value) } catch (_: IllegalStateException) { Unit }
                calls.add(listOf(branch, siblings.first, siblings.second, handled, earlyExit(enabled.value), token()))
            }
            val original = calls.single()
            assertNotSame(original[1], original[2])
            enabled.value = false
            fail.value = true
            assertTrue(composition.recomposer.performRecompose())
            assertEquals(listOf(original[0]), dropped)
            val second = calls.last()
            assertSame(original[1], second[1])
            assertSame(original[2], second[2])
            assertSame(Unit, second[3])
            assertNotSame(original[4], second[4])
            assertSame(original[5], second[5])
            enabled.value = true
            fail.value = false
            composition.recomposer.performRecompose()
            assertNotSame(original[0], calls.last()[0])
            assertSame(original[5], calls.last()[5])
        }
    }

    @Test
    fun loopOccurrencesArePositionalAndExplicitKeysFollowItems() {
        Composition().use { composition ->
            val order = mutableStateOf(listOf(1, 2, 3))
            val positions = mutableListOf<List<Any>>()
            val identities = mutableListOf<Map<Int, Any>>()
            composition.setContent {
                val positional = mutableListOf<Any>()
                val keyed = mutableMapOf<Int, Any>()
                for (id in order.value) {
                    positional.add(token())
                    key(id) { keyed[id] = token() }
                }
                positions.add(positional)
                identities.add(keyed)
            }
            order.value = listOf(3, 1)
            composition.recomposer.performRecompose()
            assertNotSame(positions[0][0], positions[0][1])
            assertEquals(positions[0].take(2), positions[1])
            assertSame(identities[0][3], identities[1][3])
            assertSame(identities[0][1], identities[1][1])
        }
    }

    @Test
    fun separateKeyCallsCanUseTheSameKeyAndCallableReference() {
        Composition().use { composition ->
            val first = mutableStateOf(true)
            val tokens = mutableListOf<Any>()
            val reference: @Composable () -> Any = ::token
            val record: @Composable () -> Unit = { tokens.add(reference()) }
            composition.setContent {
                if (first.value) key(7, content = record)
                key(7, content = record)
            }
            assertNotSame(tokens[0], tokens[1])
            first.value = false
            composition.recomposer.performRecompose()
            assertSame(tokens[1], tokens[2])
        }
    }

    @Test
    fun exitsDuringArgumentEvaluationKeepFollowingCallsInTheirOwnGroup() {
        Composition().use { composition ->
            val mode = mutableStateOf(0)
            val tokens = mutableListOf<Any>()
            composition.setContent {
                try { leaveDuringArgumentEvaluation(mode.value) } catch (_: IllegalStateException) { }
                tokens.add(token())
            }
            for (exit in 1..4) {
                mode.value = exit
                composition.recomposer.performRecompose()
                assertSame(tokens.first(), tokens.last(), "exit $exit")
            }
        }
    }

    @Test
    fun forgottenGroupsCancelTheirScopeAndPendingLaunch() {
        Recomposer().use { recomposer ->
            val enabled = mutableStateOf(true)
            lateinit var job: Job
            var launches = 0
            val scope = recomposer.createScope {
                if (enabled.value) {
                    job = rememberCoroutineScope().coroutineContext[Job]!!
                    LaunchedEffect(Unit) { launches++ }
                }
            }
            scope.recomposeNow()
            enabled.value = false
            scope.recomposeNow()
            recomposer.performRecompose()
            assertTrue(job.isCancelled)
            assertEquals(0, launches)
        }
    }

    @Test
    fun compilerRejectsCallsOutsideCompositionAtTheirSourceLines() {
        val output = ByteArrayOutputStream()
        val destination = Files.createTempDirectory("compencil-invalid").toFile()
        try {
            val result = K2JVMCompiler().exec(PrintStream(output), "-no-stdlib", "-no-reflect",
                "-classpath", System.getProperty("compencil.fixture.classpath"),
                "-Xplugin=${System.getProperty("compencil.plugin.jar")}", "-d", destination.path,
                System.getProperty("compencil.invalid.fixture"))
            val messages = output.toString(Charsets.UTF_8)
            assertEquals(ExitCode.COMPILATION_ERROR, result, messages)
            assertEquals(4, messages.lineSequence().count { "requires a @Composable context" in it }, messages)
            assertEquals(2, messages.lineSequence().count { "requires a @Composable function type" in it }, messages)
            assertTrue("storing a @composable callback" in messages.lowercase(), messages)
            assertTrue("cannot suspend during a composition pass" in messages, messages)
            assertTrue("Invalid.kt:" in messages, messages)
        } finally {
            destination.deleteRecursively()
        }
    }
}
