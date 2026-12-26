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

import android.app.Application
import kotlin.jvm.java
import kotlin.reflect.KClass

@Suppress("UNCHECKED_CAST")
internal actual fun createSavedStateViewModel(
    modelClass: KClass<*>,
    extras: CreationExtras,
): ViewModel {
    val javaClass = modelClass.java
    val application = extras[APPLICATION_KEY]
    val handle by lazy { extras.createSavedStateHandle() }

    if (application != null) {
        javaClass.declaredConstructors
            .firstOrNull {
                it.parameterTypes.contentEquals(
                    arrayOf(Application::class.java, SavedStateHandle::class.java),
                )
            }
            ?.let { constructor ->
                constructor.isAccessible = true
                return constructor.newInstance(application, handle) as ViewModel
            }
    }
    javaClass.declaredConstructors
        .firstOrNull { it.parameterTypes.contentEquals(arrayOf(SavedStateHandle::class.java)) }
        ?.let { constructor ->
            constructor.isAccessible = true
            return constructor.newInstance(handle) as ViewModel
        }
    if (application != null) {
        javaClass.declaredConstructors
            .firstOrNull { it.parameterTypes.contentEquals(arrayOf(Application::class.java)) }
            ?.let { constructor ->
                constructor.isAccessible = true
                return constructor.newInstance(application) as ViewModel
            }
    }
    return javaClass.getDeclaredConstructor().let { constructor ->
        constructor.isAccessible = true
        constructor.newInstance() as ViewModel
    }
}
