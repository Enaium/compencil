/*
 * Copyright © 2017-Present the original author or authors.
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

@file:OptIn(org.koin.core.annotation.KoinInternalApi::class)

package cn.enaium.compencil.koin.compose

import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.DisposableEffect
import cn.enaium.compencil.runtime.ProvidableCompositionLocal
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.runtime.staticCompositionLocalOf
import org.koin.core.Koin
import org.koin.core.KoinApplication as KoinCoreApplication
import org.koin.core.logger.Level
import org.koin.core.scope.Scope
import org.koin.dsl.KoinAppDeclaration
import org.koin.dsl.KoinConfiguration
import org.koin.dsl.koinApplication
import org.koin.mp.KoinPlatform
import org.koin.mp.KoinPlatformTools

/** The Koin context visible to the current composition. */
val LocalKoinContext: ProvidableCompositionLocal<Koin?> =
    staticCompositionLocalOf { null }

/** The Koin scope visible to the current composition. */
val LocalKoinScopeContext: ProvidableCompositionLocal<Scope?> =
    staticCompositionLocalOf { null }

/** Returns the local Koin context or the globally started Koin context. */
@Composable
fun getKoin(): Koin = LocalKoinContext.current ?: KoinPlatform.getKoin()

/** Returns the local Koin scope or the root scope of the current context. */
@Composable
fun currentKoinScope(): Scope {
    val scoped = LocalKoinScopeContext.current
    if (scoped != null && !scoped.closed) return scoped
    return getKoin().scopeRegistry.rootScope
}

/** Provides an existing Koin context and its root scope to [content]. */
@Composable
fun KoinContext(
    koin: Koin = KoinPlatform.getKoin(),
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalKoinContext provides koin,
        LocalKoinScopeContext provides koin.scopeRegistry.rootScope,
    ) {
        content()
    }
}

/** Provides an isolated Koin application to [content]. */
@Composable
fun KoinIsolatedContext(
    context: KoinCoreApplication,
    content: @Composable () -> Unit,
) {
    KoinContext(koin = context.koin, content = content)
}

/**
 * Creates a Koin application owned by the composition, closes it when the
 * composition leaves, and provides it to [content].
 *
 * The application is composition-scoped: it is provided through
 * [LocalKoinContext] but is not installed as Koin's global default context.
 */
@Composable
fun KoinApplication(
    configuration: KoinConfiguration,
    logLevel: Level = Level.INFO,
    content: @Composable () -> Unit,
) {
    val koin = rememberKoinApplication(configuration, logLevel)
    KoinContext(koin = koin, content = content)
}

/** Compose-friendly overload for a Koin application declaration lambda. */
@Composable
fun KoinApplication(
    application: KoinAppDeclaration,
    content: @Composable () -> Unit,
) {
    val configuration = remember(application) { KoinConfiguration(application) }
    KoinApplication(configuration = configuration, content = content)
}

/**
 * Creates a local Koin application, useful for previews and isolated demos.
 */
@Composable
fun KoinApplicationPreview(
    application: KoinAppDeclaration,
    content: @Composable () -> Unit,
) {
    KoinApplication(application = application, content = content)
}

/** Deprecated alias for the multiplatform Koin application entry point. */
@Deprecated(
    "Use KoinApplication(configuration, logLevel, content)",
    ReplaceWith("KoinApplication(configuration, logLevel, content)"),
)
@Composable
fun KoinMultiplatformApplication(
    config: KoinConfiguration,
    logLevel: Level = Level.INFO,
    content: @Composable () -> Unit,
) {
    KoinApplication(configuration = config, logLevel = logLevel, content = content)
}

/**
 * Remembers a local Koin application and closes it when the composition leaves.
 */
@Composable
fun rememberKoinApplication(
    configuration: KoinConfiguration,
    logLevel: Level = Level.INFO,
): Koin {
    val application = remember(configuration, logLevel) {
        koinApplication {
            configuration.config(this)
            logger(KoinPlatformTools.defaultLogger(logLevel))
        }
    }
    DisposableEffect(application) {
        onDispose { application.close() }
    }
    return application.koin
}

/** Remembers a local Koin application from a declaration lambda. */
@Composable
fun rememberKoinApplication(application: KoinAppDeclaration): Koin {
    val configuration = remember(application) { KoinConfiguration(application) }
    return rememberKoinApplication(configuration)
}
