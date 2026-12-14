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

package cn.enaium.compencil.navigation.runtime

import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.SaveableStateHolder
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.runtime.rememberSaveableStateHolder

/** Remembers the saved-state decorator used to wrap [NavEntry] content. */
@Composable
fun <T : Any> rememberSaveableStateHolderNavEntryDecorator(
    saveableStateHolder: SaveableStateHolder = rememberSaveableStateHolder(),
): SaveableStateHolderNavEntryDecorator<T> =
    remember(saveableStateHolder) { SaveableStateHolderNavEntryDecorator(saveableStateHolder) }

/**
 * Keeps `rememberSaveable` values scoped to each entry's content key and
 * discards them when the entry is popped.
 */
class SaveableStateHolderNavEntryDecorator<T : Any>(
    saveableStateHolder: SaveableStateHolder,
) : NavEntryDecorator<T>(
    onPop = { contentKey -> saveableStateHolder.removeState(contentKey) },
    decorate = { entry ->
        saveableStateHolder.SaveableStateProvider(entry.contentKey) {
            entry.Content()
        }
    },
)
