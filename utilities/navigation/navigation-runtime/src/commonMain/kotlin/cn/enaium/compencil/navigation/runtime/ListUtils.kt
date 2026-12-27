/*
 * Copyright © 2025 The Android Open Source Project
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

package cn.enaium.compencil.navigation.runtime

internal inline fun <T, R> List<T>.fastMapOrMap(transform: (T) -> R): List<R> =
    if (this is RandomAccess) fastMap(transform) else map(transform)

internal inline fun <T, R> List<T>.fastMapIndexed(transform: (index: Int, T) -> R): List<R> {
    val target = ArrayList<R>(size)
    for (index in indices) target += transform(index, this[index])
    return target
}

internal inline fun <T> List<T>.fastForEachIndexed(action: (index: Int, T) -> Unit) {
    for (index in indices) action(index, this[index])
}

internal inline fun <T> List<T>.fastForEachOrForEach(action: (T) -> Unit) {
    if (this is RandomAccess) fastForEach(action) else forEach(action)
}

internal inline fun <T> List<T>.fastForEachReversedOrForEachReversed(action: (T) -> Unit) {
    if (this is RandomAccess) {
        for (index in indices.reversed()) action(this[index])
    } else {
        reversed().forEach(action)
    }
}

internal inline fun <T> List<T>.fastFilter(predicate: (T) -> Boolean): List<T> {
    val target = ArrayList<T>(size)
    for (item in this) if (predicate(item)) target += item
    return target
}

internal inline fun <T> List<T>.fastAnyOrAny(predicate: (T) -> Boolean): Boolean =
    if (this is RandomAccess) fastAny(predicate) else any(predicate)

internal fun <T> List<T>.fastToSet(): Set<T> = HashSet<T>(size).also { it.addAll(this) }

private inline fun <T> List<T>.fastForEach(action: (T) -> Unit) {
    for (index in indices) action(this[index])
}

private inline fun <T> List<T>.fastAny(predicate: (T) -> Boolean): Boolean {
    for (index in indices) if (predicate(this[index])) return true
    return false
}

private inline fun <T, R> List<T>.fastMap(transform: (T) -> R): List<R> {
    val target = ArrayList<R>(size)
    for (index in indices) target += transform(this[index])
    return target
}
