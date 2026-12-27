/*
 * Copyright 2026 The Android Open Source Project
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

package cn.enaium.compencil.navigation.runtime.result

import cn.enaium.compencil.navigation.runtime.NavEntry
import cn.enaium.compencil.navigation.runtime.NavEntryDecorator
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.remember

/**
 * Returns a [ResultEventBusNavEntryDecorator] that is remembered across recompositions.
 *
 * @param resultEventBus The [ResultEventBus] to be provided by the [LocalResultEventBus]
 */
@Composable
public fun <T : Any> rememberResultEventBusNavEntryDecorator(
    resultEventBus: ResultEventBus = rememberResultEventBus()
): ResultEventBusNavEntryDecorator<T> = remember { ResultEventBusNavEntryDecorator(resultEventBus) }

/**
 * Wraps the content of a [NavEntry] with a [LocalResultEventBus] to provide the ability to pass
 * results to previous entries on the navigation backstack.
 */
public class ResultEventBusNavEntryDecorator<T : Any>(
    private val bus: ResultEventBus = ResultEventBus()
) :
    NavEntryDecorator<T>(
        onPop = {},
        decorate = { entry ->
            CompositionLocalProvider(LocalResultEventBus provides bus) { entry.Content() }
        },
    )
