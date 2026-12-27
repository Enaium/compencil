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
import cn.enaium.compencil.runtime.ProvidableCompositionLocal
import cn.enaium.compencil.runtime.compositionLocalOf
import cn.enaium.compencil.runtime.currentCompositionLocalContext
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

private fun getDefaultKoinContext(): Koin = KoinPlatform.getKoin()

private fun getDefaultRootScope(): Scope = getDefaultKoinContext().scopeRegistry.rootScope

private fun getProvidedRootScope(): Scope {
    val provided = currentCompositionLocalContext.compositionLocals[LocalKoinContext]?.value
    return provided?.scopeRegistry?.rootScope ?: getDefaultRootScope()
}

/** Deprecated compatibility local; use [LocalKoinScopeContext]. */
@Deprecated(
    "LocalKoinScope has been replaced with LocalKoinScopeContext, using " +
        "ComposeContextWrapper.getValue() to retrieve the value. See also KoinScope() " +
        "or UnboundKoinScope() Compose functions",
    level = DeprecationLevel.ERROR,
    replaceWith = ReplaceWith("LocalKoinScopeContext"),
)
val LocalKoinScope: ProvidableCompositionLocal<Scope> =
    compositionLocalOf { error("should not be used in favor of LocalKoinScopeContext") }

/** Deprecated compatibility local; use [getKoin]. */
@Deprecated(
    "LocalKoinApplication is deprecated. Use getKoin() to access the Koin instance directly.",
    level = DeprecationLevel.ERROR,
    replaceWith = ReplaceWith("getKoin()"),
)
val LocalKoinApplication: ProvidableCompositionLocal<Koin> =
    compositionLocalOf { error("should not be used in favor of getKoin()") }

/** Compatibility composition local exposing the active [Koin] instance directly. */
val LocalKoinContext: ProvidableCompositionLocal<Koin?> =
    staticCompositionLocalOf { null }

/** Composition local exposing the active Koin scope wrapper. */
val LocalKoinScopeContext: ProvidableCompositionLocal<ComposeContextWrapper<Scope>> =
    compositionLocalOf {
        ComposeContextWrapper(setValue = { getProvidedRootScope() })
    }

internal val LocalKoinApplicationContext: ProvidableCompositionLocal<ComposeContextWrapper<Koin>> =
    compositionLocalOf {
        ComposeContextWrapper(setValue = { getDefaultKoinContext() })
    }

/** Returns the local Koin context or the globally started Koin context. */
@Composable
fun getKoin(): Koin {
    LocalKoinContext.current?.let { return it }
    val wrapper = LocalKoinApplicationContext.current
    return try {
        wrapper.getValue()
    } catch (cause: Exception) {
        val reset = try {
            wrapper.resetValue()
        } catch (_: Exception) {
            null
        }
        reset ?: error("Can't get Koin context due to error: $cause")
    }
}

/** Returns the local Koin scope or the root scope of the current context. */
@Composable
fun currentKoinScope(): Scope {
    val wrapper = try {
        LocalKoinScopeContext.current
    } catch (cause: Exception) {
        error("Can't get Koin scope due to error: $cause")
    }
    return try {
        val currentScope = wrapper.getValue()
        if (currentScope.closed) {
            resetScopeOrThrow(
                wrapper,
                "Can't get Koin scope. Scope '${currentScope.id}' is closed",
            )
        } else {
            currentScope
        }
    } catch (cause: Exception) {
        resetScopeOrThrow(wrapper, "Can't get Koin scope due to error: $cause")
    }
}

private fun resetScopeOrThrow(
    wrapper: ComposeContextWrapper<Scope>,
    message: String,
): Scope {
    val reset = try {
        wrapper.resetValue()
    } catch (_: Exception) {
        null
    }
    return reset ?: error(message)
}

@Composable
private fun ProvideKoinContext(
    koin: Koin,
    scopeReset: () -> Scope,
    applicationReset: () -> Koin,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalKoinContext provides koin,
        LocalKoinApplicationContext provides ComposeContextWrapper(koin, applicationReset),
        LocalKoinScopeContext provides ComposeContextWrapper(
            koin.scopeRegistry.rootScope,
            scopeReset,
        ),
        content = content,
    )
}

/**
 * Provides an existing Koin context and its root scope to [content].
 *
 * Prefer [KoinApplication] to create an application owned by the composition.
 */
@Deprecated(
    "KoinContext is not needed anymore. This can be removed. Compose Koin context is " +
        "setup with StartKoin()",
)
@Composable
fun KoinContext(
    koin: Koin = getKoin(),
    content: @Composable () -> Unit,
) {
    ProvideKoinContext(
        koin = koin,
        scopeReset = { koin.scopeRegistry.rootScope },
        applicationReset = { koin },
        content = content,
    )
}

/** Provides an isolated Koin application to [content]. */
@Composable
fun KoinIsolatedContext(
    context: KoinCoreApplication,
    content: @Composable () -> Unit,
) {
    ProvideKoinContext(
        koin = context.koin,
        scopeReset = { context.koin.scopeRegistry.rootScope },
        applicationReset = { context.koin },
        content = content,
    )
}

/**
 * Creates or attaches a Koin application for the composition and provides it to
 * [content].
 */
@Composable
fun KoinApplication(
    configuration: KoinConfiguration,
    logLevel: Level = Level.INFO,
    content: @Composable () -> Unit,
) {
    val koin = rememberKoinMPApplication(configuration, logLevel)
    ProvideKoinContext(
        koin = koin,
        scopeReset = { koin.scopeRegistry.rootScope },
        applicationReset = { koin },
        content = content,
    )
}

/** Compose-friendly overload for a Koin application declaration lambda. */
@Deprecated(
    "Use KoinApplication(config: KoinConfiguration) with koinConfiguration { } instead " +
        "of KoinAppDeclaration lambda",
    replaceWith = ReplaceWith(
        "KoinApplication(configuration = koinConfiguration(application), content = content)",
        "org.koin.dsl.koinConfiguration",
    ),
)
@Composable
fun KoinApplication(
    application: KoinAppDeclaration,
    content: @Composable () -> Unit,
) {
    val koin = rememberKoinApplication(application)
    ProvideKoinContext(
        koin = koin,
        scopeReset = { koin.scopeRegistry.rootScope },
        applicationReset = { koin },
        content = content,
    )
}

/**
 * Creates a local Koin application for previews without installing it as the
 * global Koin context.
 */
@Composable
fun KoinApplicationPreview(
    application: KoinAppDeclaration,
    content: @Composable () -> Unit,
) {
    val koin = remember(application) {
        RememberedKoinApplication(koinApplication(application))
    }.application.koin
    ProvideKoinContext(
        koin = koin,
        scopeReset = { koin.scopeRegistry.rootScope },
        applicationReset = { koin },
        content = content,
    )
}

/** Deprecated alias for [KoinApplication]. */
@Deprecated(
    "Use KoinApplication(configuration: KoinConfiguration, logLevel: Level) instead",
    ReplaceWith("KoinApplication(configuration = config, logLevel = logLevel, content = content)"),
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
 * Remembers a Koin application created from [application] for the composition.
 */
@Composable
fun rememberKoinApplication(application: KoinAppDeclaration): Koin {
    val configuration = remember(application) { KoinConfiguration(application) }
    return rememberKoinApplication(configuration)
}

/**
 * Remembers a Koin application created from [configuration] and [logLevel].
 */
@Composable
fun rememberKoinApplication(
    configuration: KoinConfiguration,
    logLevel: Level = Level.INFO,
): Koin = rememberKoinMPApplication(configuration, logLevel)

/**
 * Remembers a multiplatform Koin application from [configuration] and
 * [logLevel].
 */
@Composable
fun rememberKoinMPApplication(
    configuration: KoinConfiguration,
    logLevel: Level = Level.INFO,
): Koin {
    val application = remember(configuration, logLevel) {
        RememberedKoinApplication(
            koinApplication {
                logger(KoinPlatformTools.defaultLogger(logLevel))
                configuration.config(this)
            },
        )
    }.application
    return application.koin
}
