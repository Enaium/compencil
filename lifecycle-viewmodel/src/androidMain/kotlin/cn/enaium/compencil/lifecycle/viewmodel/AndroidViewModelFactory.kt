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
import java.lang.reflect.Constructor
import kotlin.jvm.java
import kotlin.reflect.KClass

/** CreationExtras key carrying the Android [Application] for AndroidViewModel factories. */
val APPLICATION_KEY: CreationExtras.Key<Application> = CreationExtras.Key()

/**
 * Creates Android ViewModels that take an [Application] constructor argument.
 *
 * When [application] is omitted, the value is read from [APPLICATION_KEY] in
 * the creation extras. Plain no-argument ViewModels are created through the
 * platform default factory.
 */
open class AndroidViewModelFactory(
    private val application: Application? = null,
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: KClass<T>, extras: CreationExtras): T {
        val resolvedApplication = application ?: extras[APPLICATION_KEY]
        val javaClass = modelClass.java
        if (resolvedApplication != null) {
            findConstructor(javaClass, Application::class.java)?.let { constructor ->
                return constructor.newInstance(resolvedApplication) as T
            }
        }
        findConstructor(javaClass)?.let { constructor ->
            return constructor.newInstance() as T
        }
        if (resolvedApplication == null && hasApplicationConstructor(javaClass)) {
            throw IllegalArgumentException(
                "Cannot create ${modelClass.qualifiedName ?: modelClass}: " +
                    "AndroidViewModelFactory requires an Application via its constructor " +
                    "or CreationExtras[$APPLICATION_KEY].",
            )
        }
        return createDefaultViewModel(modelClass) as T
    }

    private fun findConstructor(
        javaClass: Class<*>,
        vararg parameterTypes: Class<*>,
    ): Constructor<*>? = javaClass.declaredConstructors.firstOrNull {
        it.parameterTypes.contentEquals(parameterTypes)
    }?.apply { isAccessible = true }

    private fun hasApplicationConstructor(javaClass: Class<*>): Boolean =
        javaClass.declaredConstructors.any {
            it.parameterTypes.contentEquals(arrayOf(Application::class.java))
        }

    companion object {
        /** CreationExtras key carrying the Android [Application]. */
        val APPLICATION_KEY: CreationExtras.Key<Application>
            get() = cn.enaium.compencil.lifecycle.viewmodel.APPLICATION_KEY

        /** Returns a factory bound to [application]. */
        @JvmStatic
        fun getInstance(application: Application): AndroidViewModelFactory =
            AndroidViewModelFactory(application)
    }
}

/**
 * Creates an Android [SavedStateViewModelFactory] that can construct
 * `(Application, SavedStateHandle)` ViewModels without requiring the caller to
 * inject [APPLICATION_KEY] separately.
 */
fun SavedStateViewModelFactory(application: Application): ViewModelProvider.Factory =
    ApplicationSavedStateViewModelFactory(application)

private class ApplicationSavedStateViewModelFactory(
    private val application: Application,
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: KClass<T>, extras: CreationExtras): T {
        val merged = MutableCreationExtras(extras).apply {
            this[APPLICATION_KEY] = application
        }
        return SavedStateViewModelFactory().create(modelClass, merged)
    }
}
