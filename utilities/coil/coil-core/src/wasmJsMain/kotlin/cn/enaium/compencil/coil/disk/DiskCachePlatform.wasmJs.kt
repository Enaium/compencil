/*
 * Copyright © 2026 Coil Contributors
 * Copyright © 2026 Enaium
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

@file:OptIn(kotlin.js.ExperimentalWasmJsInterop::class)

package cn.enaium.compencil.coil.disk

internal actual fun diskCachePlatformSupported(): Boolean = true

internal actual fun createDiskCache(directory: String, maxSize: Long): DiskCache =
    KeyValueDiskCache(
        directory = directory,
        maxSize = maxSize,
        storage = if (hasLocalStorage()) LocalStorageDiskCacheStorage() else InMemoryDiskCacheStorage(),
    )

private fun hasLocalStorage(): Boolean = js("typeof localStorage !== 'undefined'")

private fun localStorageGet(key: String): String? = js("localStorage.getItem(key)")

private fun localStorageSet(key: String, value: String): Unit = js("localStorage.setItem(key, value)")

private fun localStorageRemove(key: String): Unit = js("localStorage.removeItem(key)")

private class LocalStorageDiskCacheStorage : DiskCacheKeyValueStorage {
    override fun get(key: String): String? =
        runCatching { localStorageGet(key) }.getOrNull()

    override fun put(key: String, value: String) {
        runCatching { localStorageSet(key, value) }
    }

    override fun remove(key: String) {
        runCatching { localStorageRemove(key) }
    }
}
