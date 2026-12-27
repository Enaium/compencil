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

package cn.enaium.compencil.lifecycle.viewmodel

import cn.enaium.compencil.lifecycle.LifecycleState
import cn.enaium.compencil.lifecycle.LocalLifecycleOwner
import cn.enaium.compencil.lifecycle.MutableLifecycleOwner
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.Composition
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.HostDefaultKey
import cn.enaium.compencil.runtime.HostDefaultProvider
import cn.enaium.compencil.runtime.LocalHostDefaultProvider
import cn.enaium.compencil.runtime.currentCompositeKeyHashCode
import kotlin.test.Test
import kotlin.test.assertNotSame
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.test.assertTrue

class ViewModelComposeTest {

    @Test
    fun rememberedOwnerClearsViewModelsWhenCompositionLeaves() {
        val parent = ViewModelStoreOwnerImpl()
        val lifecycleOwner = MutableLifecycleOwner(LifecycleState.RESUMED)
        var scoped: TestViewModel? = null
        val composition = Composition()
        try {
            composition.setContent {
                CompositionLocalProvider(
                    LocalViewModelStoreOwner provides parent,
                    LocalLifecycleOwner provides lifecycleOwner,
                ) {
                    val owner = rememberViewModelStoreOwner()
                    scoped = viewModel<TestViewModel>(viewModelStoreOwner = owner) { TestViewModel() }
                }
            }
            val viewModel = scoped
            composition.close()
            assertTrue(viewModel!!.cleared)
        } finally {
            parent.clear()
        }
    }

    @Test
    fun compositeCallSiteKeyIsStableAcrossCompositions() {
        val keys = mutableListOf<Int>()
        val content: @Composable () -> Unit = { keys += currentCompositeKeyHashCode() }

        Composition().use { it.setContent(content) }
        Composition().use { it.setContent(content) }

        assertEquals(keys.first(), keys.last())
    }

    @Test
    fun providersAtDifferentCallSitesUseDistinctState() {
        val parent = ViewModelStoreOwnerImpl()
        val lifecycleOwner = MutableLifecycleOwner(LifecycleState.RESUMED)
        val composition = Composition()
        var providerA: ViewModelStoreProvider? = null
        var providerB: ViewModelStoreProvider? = null
        try {
            composition.setContent {
                CompositionLocalProvider(
                    LocalViewModelStoreOwner provides parent,
                    LocalLifecycleOwner provides lifecycleOwner,
                ) {
                    val a = rememberViewModelStoreProvider()
                    val b = rememberViewModelStoreProvider()
                    providerA = a
                    providerB = b
                }
            }

            val ownerA = providerA!!.getOrCreateOwner("external")
            val ownerB = providerB!!.getOrCreateOwner("external")
            assertNotSame(ownerA.viewModelStore, ownerB.viewModelStore)
        } finally {
            composition.close()
            parent.clear()
        }
    }

    @Test
    fun hostDefaultProviderResolvesLocalViewModelStoreOwner() {
        val owner = ViewModelStoreOwnerImpl()
        val provider = object : HostDefaultProvider {
            @Suppress("UNCHECKED_CAST")
            override fun <T> getHostDefault(key: HostDefaultKey<T>): T? =
                if (key === ViewModelStoreOwnerHostDefaultKey) owner as T? else null
        }
        var resolved: ViewModelStoreOwner? = null
        var created: TestViewModel? = null
        val composition = Composition()
        try {
            composition.setContent {
                CompositionLocalProvider(LocalHostDefaultProvider provides provider) {
                    resolved = LocalViewModelStoreOwner.current
                    created = viewModel<TestViewModel> { TestViewModel() }
                }
            }
            assertSame(owner, resolved)
            assertSame(created, ViewModelProvider.create(owner)[TestViewModel::class])
        } finally {
            composition.close()
            owner.clear()
        }
    }

    @Test
    fun viewModelUsesTheAmbientOwnerAndSurvivesRecomposition() {
        val owner = ViewModelStoreOwnerImpl()
        val composition = Composition()
        try {
            var first: TestViewModel? = null
            @Composable
            fun content() {
                CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
                    first = viewModel<TestViewModel> { TestViewModel() }
                }
            }
            composition.setContent { content() }
            val remembered = first
            composition.setContent { content() }
            assertSame(remembered, first)
        } finally {
            composition.close()
            owner.clear()
        }
    }

    private class TestViewModel : ViewModel() {
        var cleared = false
        override fun onCleared() {
            cleared = true
        }
    }
}
