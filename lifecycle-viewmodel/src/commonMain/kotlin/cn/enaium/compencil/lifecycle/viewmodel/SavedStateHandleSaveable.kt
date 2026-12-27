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

import cn.enaium.compencil.runtime.MutableState
import cn.enaium.compencil.runtime.Saver
import cn.enaium.compencil.runtime.SaverScope
import cn.enaium.compencil.runtime.autoSaver
import cn.enaium.compencil.runtime.mutableStateOf
import kotlin.jvm.JvmName
import kotlin.properties.PropertyDelegateProvider
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty

/** Opt-in marker for the SavedStateHandle/Saver interoperability APIs. */
@RequiresOptIn(level = RequiresOptIn.Level.WARNING)
@Retention(AnnotationRetention.BINARY)
@Target(AnnotationTarget.FUNCTION)
annotation class SavedStateHandleSaveableApi

private object SavedStateHandleSaverScope : SaverScope {
    override fun canBeSaved(value: Any): Boolean = SavedStateHandle.validateValue(value)
}

@Suppress("UNCHECKED_CAST")
private fun <T : Any, S : Any> saveWithSaver(saver: Saver<T, out Any>, value: T): S? =
    (saver as Saver<T, S>).save.invoke(SavedStateHandleSaverScope, value)

@Suppress("UNCHECKED_CAST")
private fun <T : Any, S : Any> restoreWithSaver(saver: Saver<T, out Any>, saved: Any?): T? =
    if (saved == null) null else (saver as Saver<T, S>).restore(saved as S)

private fun <T : Any> restoreSavedValue(saved: Map<*, *>?, saver: Saver<T, out Any>): T? =
    saved?.get("value")?.let { restoreWithSaver<T, Any>(saver, it) }

@SavedStateHandleSaveableApi
fun <T : Any> SavedStateHandle.saveable(
    key: String,
    saver: Saver<T, out Any> = autoSaver(),
    init: () -> T,
): T {
    val saved = get<Map<*, *>>(key)?.get("value")
    val value = restoreWithSaver<T, Any>(saver, saved) ?: init()
    setSavedStateProvider(key) {
        mapOf("value" to saveWithSaver<T, Any>(saver, value))
    }
    return value
}

@SavedStateHandleSaveableApi
@JvmName("saveableMutableState")
fun <T : Any> SavedStateHandle.saveable(
    key: String,
    stateSaver: Saver<T, out Any>,
    init: () -> MutableState<T>,
): MutableState<T> {
    val saved = get<Map<*, *>>(key)?.get("value")
    val state = restoreWithSaver<T, Any>(stateSaver, saved)
        ?.let { mutableStateOf(it) }
        ?: init()
    setSavedStateProvider(key) {
        mapOf("value" to saveWithSaver<T, Any>(stateSaver, state.value))
    }
    return state
}

@SavedStateHandleSaveableApi
@Suppress("UNCHECKED_CAST")
fun <T : Any> SavedStateHandle.saveable(
    saver: Saver<T, out Any> = autoSaver(),
    init: () -> T,
): PropertyDelegateProvider<Any?, ReadWriteProperty<Any?, T>> =
    PropertyDelegateProvider { thisRef, property ->
        val key = delegateKey(thisRef, property)
        val saved = get<Map<*, *>>(key)
        val savedState = saved?.takeIf { it.containsKey("state") }
        var current: T = if (savedState != null) {
            val initial = init()
            val state = initial as? MutableState<Any?>
            if (state != null) {
                state.value = savedState["state"]
                initial
            } else {
                restoreSavedValue(saved, saver) ?: initial
            }
        } else {
            restoreSavedValue(saved, saver) ?: init()
        }
        setSavedStateProvider(key) {
            val value = current
            if (value is MutableState<*>) {
                mapOf("state" to value.value)
            } else {
                mapOf("value" to saveWithSaver<T, Any>(saver, value))
            }
        }
        object : ReadWriteProperty<Any?, T> {
            override fun getValue(thisRef: Any?, property: KProperty<*>): T = current

            override fun setValue(thisRef: Any?, property: KProperty<*>, value: T) {
                current = value
            }
        }
    }

@SavedStateHandleSaveableApi
@JvmName("saveableMutableStateDelegateDefault")
fun <T : Any, M : MutableState<T>> SavedStateHandle.saveable(
    init: () -> M,
): PropertyDelegateProvider<Any?, ReadWriteProperty<Any?, T>> =
    saveable<T, M>(stateSaver = autoSaver(), init = init)

@SavedStateHandleSaveableApi
@JvmName("saveableMutableStateDelegate")
fun <T : Any, M : MutableState<T>> SavedStateHandle.saveable(
    stateSaver: Saver<T, out Any>,
    init: () -> M,
): PropertyDelegateProvider<Any?, ReadWriteProperty<Any?, T>> =
    PropertyDelegateProvider { thisRef, property ->
        val state = saveable(
            key = delegateKey(thisRef, property),
            stateSaver = stateSaver,
            init = init,
        )
        object : ReadWriteProperty<Any?, T> {
            override fun getValue(thisRef: Any?, property: KProperty<*>): T = state.value

            override fun setValue(thisRef: Any?, property: KProperty<*>, value: T) {
                state.value = value
            }
        }
    }

private fun delegateKey(thisRef: Any?, property: KProperty<*>): String {
    val prefix = thisRef?.let { it::class.toString() + "." } ?: ""
    return prefix + property.name
}
