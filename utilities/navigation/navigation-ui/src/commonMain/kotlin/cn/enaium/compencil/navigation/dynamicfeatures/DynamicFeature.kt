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

package cn.enaium.compencil.navigation.dynamicfeatures

import cn.enaium.compencil.navigation.runtime.EntryProviderScope
import cn.enaium.compencil.navigation.runtime.NavEntry
import cn.enaium.compencil.navigation.runtime.entryProvider
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.LaunchedEffect
import cn.enaium.compencil.runtime.State
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember

/** Install lifecycle of a dynamically delivered navigation feature module. */
sealed interface DynamicFeatureInstallState {
    data object NotInstalled : DynamicFeatureInstallState
    data class Installing(val progress: Float = 0f) : DynamicFeatureInstallState
    data object Installed : DynamicFeatureInstallState
    data class Failed(val reason: String) : DynamicFeatureInstallState
}

/**
 * Portable installer contract. Hosts bridge this to Play Feature Delivery,
 * server-driven downloads, or an in-memory provider in tests.
 */
fun interface DynamicFeatureInstaller {
    fun install(moduleName: String, onStateChanged: (DynamicFeatureInstallState) -> Unit)
}

/** Registers the destinations owned by a feature module. */
fun interface DynamicFeatureModuleEntryProvider<T : Any> {
    fun EntryProviderScope<T>.buildEntries()
}

/**
 * Declares a feature module and the destination that should be shown while
 * its code is installing. [initialKey] is the destination an application
 * navigates to when triggering installation.
 */
class DynamicFeatureModule<T : Any>(
    val initialKey: T,
    val moduleName: String,
    val entryProvider: DynamicFeatureModuleEntryProvider<T>,
    val loadingContent: @Composable (DynamicFeatureInstallState) -> Unit = {},
)

/** Testable resolver for one or more [DynamicFeatureModule] instances. */
class DynamicFeatureEntryResolver<T : Any>(
    modules: List<DynamicFeatureModule<T>>,
    private val stateFor: (String) -> DynamicFeatureInstallState,
    private val fallback: (T) -> NavEntry<T> = {
        throw IllegalStateException("Unknown screen $it")
    },
) {
    private val entries: List<Pair<DynamicFeatureModule<T>, (T) -> NavEntry<T>>> = modules.map { module ->
        module to entryProvider<T>(fallback = { throw ModuleKeyNotFound(it) }) {
            with(module.entryProvider) { buildEntries() }
        }
    }
    fun resolve(key: T): NavEntry<T> {
        for ((module, provider) in entries) {
            val base = try {
                provider(key)
            } catch (_: ModuleKeyNotFound) {
                continue
            }
            val state = stateFor(module.moduleName)
            return if (state is DynamicFeatureInstallState.Installed) {
                base
            } else {
                NavEntry(navEntry = base) { module.loadingContent(state) }
            }
        }
        return fallback(key)
    }
}

private class ModuleKeyNotFound(val key: Any) : IllegalStateException("Unknown feature destination $key")

/**
 * Creates a destination resolver whose feature destinations show
 * [DynamicFeatureModule.loadingContent] until [installer] reports
 * [DynamicFeatureInstallState.Installed].
 */
@Composable
fun <T : Any> rememberDynamicFeatureEntryProvider(
    modules: List<DynamicFeatureModule<T>>,
    installer: DynamicFeatureInstaller,
    autoInstall: Boolean = true,
    fallback: (T) -> NavEntry<T> = {
        throw IllegalStateException("Unknown screen $it")
    },
): (T) -> NavEntry<T> {
    val states = modules.associate { module ->
        module.moduleName to remember(module.moduleName) {
            mutableStateOf<DynamicFeatureInstallState>(DynamicFeatureInstallState.NotInstalled)
        }
    }
    LaunchedEffect(modules, installer, autoInstall) {
        if (!autoInstall) return@LaunchedEffect
        for (module in modules) {
            val state = states[module.moduleName] ?: continue
            if (state.value is DynamicFeatureInstallState.Installed) continue
            state.value = DynamicFeatureInstallState.Installing()
            installer.install(module.moduleName) { next -> state.value = next }
        }
    }
    val resolver = remember(modules, states) {
        DynamicFeatureEntryResolver(modules, stateFor = { name ->
            states[name]?.value ?: DynamicFeatureInstallState.NotInstalled
        }, fallback = fallback)
    }
    return remember(resolver) { { key -> resolver.resolve(key) } }
}
