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

package cn.enaium.compencil.navigation.ui

import cn.enaium.compencil.animation.AnimatedContent
import cn.enaium.compencil.animation.AnimatedContentScope
import cn.enaium.compencil.animation.AnimatedContentTransitionScope
import cn.enaium.compencil.animation.ContentTransform
import cn.enaium.compencil.animation.MutableContentTransform
import cn.enaium.compencil.animation.SharedTransitionScope
import cn.enaium.compencil.animation.SizeTransform
import cn.enaium.compencil.animation.TransformValues
import cn.enaium.compencil.animation.fadeIn
import cn.enaium.compencil.animation.fadeOut
import cn.enaium.compencil.animation.scaleOut
import cn.enaium.compencil.animation.spring
import cn.enaium.compencil.animation.togetherWith
import cn.enaium.compencil.animation.tween
import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.IntSize
import cn.enaium.compencil.lifecycle.Lifecycle
import cn.enaium.compencil.lifecycle.LifecycleEventObserver
import cn.enaium.compencil.lifecycle.LifecycleOwner
import cn.enaium.compencil.lifecycle.LifecycleRegistry
import cn.enaium.compencil.lifecycle.LifecycleState
import cn.enaium.compencil.lifecycle.LocalLifecycleOwner
import cn.enaium.compencil.lifecycle.rememberLifecycleOwner
import cn.enaium.compencil.navigation.event.NavigationEvent
import cn.enaium.compencil.navigation.event.NavigationEventTransitionState
import cn.enaium.compencil.navigation.event.compose.NavigationEventState
import cn.enaium.compencil.navigation.runtime.NavEntry
import cn.enaium.compencil.navigation.runtime.NavEntryDecorator
import cn.enaium.compencil.navigation.runtime.NavMetadataKey
import cn.enaium.compencil.navigation.runtime.get
import cn.enaium.compencil.navigation.runtime.rememberDecoratedNavEntries
import cn.enaium.compencil.navigation.runtime.rememberSaveableStateHolderNavEntryDecorator
import cn.enaium.compencil.navigation.runtime.rememberViewModelStoreNavEntryDecorator
import cn.enaium.compencil.navigation.scene.LocalCurrentScene
import cn.enaium.compencil.navigation.scene.LocalEntriesToExcludeFromCurrentScene
import cn.enaium.compencil.navigation.scene.NavigationBackHandler
import cn.enaium.compencil.navigation.scene.OverlayScene
import cn.enaium.compencil.navigation.scene.Scene
import cn.enaium.compencil.navigation.scene.SceneDecoratorStrategy
import cn.enaium.compencil.navigation.scene.SceneInfo
import cn.enaium.compencil.navigation.scene.SceneState
import cn.enaium.compencil.navigation.scene.SceneStrategy
import cn.enaium.compencil.navigation.scene.SinglePaneSceneStrategy
import cn.enaium.compencil.navigation.scene.rememberNavigationEventState
import cn.enaium.compencil.navigation.scene.rememberSceneState
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.DisposableEffect
import cn.enaium.compencil.runtime.SideEffect
import cn.enaium.compencil.runtime.compositionLocalOf
import cn.enaium.compencil.runtime.key
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.runtime.rememberCoroutineScope
import cn.enaium.compencil.runtime.rememberUpdatedState
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.GraphicsLayerScope
import cn.enaium.compencil.ui.LocalInlineLayoutContent
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.graphicsLayer
import cn.enaium.compencil.ui.onSizeChanged
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import kotlin.reflect.KClass

/** Metadata keys and helpers understood by [NavDisplay]. */
object NavDisplay {

    /** Metadata key defining the forward transition for a scene. */
    object TransitionKey :
        NavMetadataKey<AnimatedContentTransitionScope<Scene<*>>.() -> ContentTransform>

    /** Metadata key defining the pop transition for a scene. */
    object PopTransitionKey :
        NavMetadataKey<AnimatedContentTransitionScope<Scene<*>>.() -> ContentTransform>

    /** Metadata key defining the predictive-pop transition for a scene. */
    object PredictivePopTransitionKey :
        NavMetadataKey<
            AnimatedContentTransitionScope<Scene<*>>.(@NavigationEvent.SwipeEdge Int) -> ContentTransform?
            >

    /**
     * Metadata key defining a manually controlled predictive-pop transform for
     * a scene. Takes precedence over [PredictivePopTransitionKey].
     */
    object PredictivePopTransformKey :
        NavMetadataKey<
            AnimatedContentTransitionScope<Scene<*>>.(backEvent: () -> NavigationEvent) -> MutableContentTransform?
            >

    /** Builds metadata overriding the forward transition for a scene. */
    fun transitionSpec(
        transitionSpec: AnimatedContentTransitionScope<Scene<*>>.() -> ContentTransform?,
    ): Map<String, Any> = mapOf(TransitionKey.toString() to transitionSpec)

    /** Builds metadata overriding the pop transition for a scene. */
    fun popTransitionSpec(
        popTransitionSpec: AnimatedContentTransitionScope<Scene<*>>.() -> ContentTransform?,
    ): Map<String, Any> = mapOf(PopTransitionKey.toString() to popTransitionSpec)

    /** Builds metadata overriding the predictive-pop transition for a scene. */
    fun predictivePopTransitionSpec(
        predictivePopTransitionSpec:
            AnimatedContentTransitionScope<Scene<*>>.(@NavigationEvent.SwipeEdge Int) -> ContentTransform?,
    ): Map<String, Any> = mapOf(PredictivePopTransitionKey.toString() to predictivePopTransitionSpec)

    /** Builds metadata providing a manually controlled predictive-pop transform. */
    fun predictivePopTransformSpec(
        predictivePopTransformSpec:
            AnimatedContentTransitionScope<Scene<*>>.(backEvent: () -> NavigationEvent) -> MutableContentTransform?,
    ): Map<String, Any> = mapOf(PredictivePopTransformKey.toString() to predictivePopTransformSpec)
}

private const val DEFAULT_TRANSITION_DURATION_MILLISECOND = 700

private fun <T : Any> immediateTransitionSpec():
    AnimatedContentTransitionScope<Scene<T>>.() -> ContentTransform = {
    fadeIn(tween(0)) togetherWith fadeOut(tween(0))
}

private fun <T : Any> immediatePopTransitionSpec():
    AnimatedContentTransitionScope<Scene<T>>.() -> ContentTransform = {
    fadeIn(tween(0)) togetherWith fadeOut(tween(0))
}

private val DefaultSinglePaneSceneStrategy: SceneStrategy<Any> = SinglePaneSceneStrategy()

@Suppress("UNCHECKED_CAST")
private fun <T : Any> defaultSceneStrategies(): List<SceneStrategy<T>> =
    listOf(DefaultSinglePaneSceneStrategy as SceneStrategy<T>)

/** Default transition spec for forward navigation. */
fun <T : Any> defaultTransitionSpec():
    AnimatedContentTransitionScope<Scene<T>>.() -> ContentTransform = {
    fadeIn(tween(DEFAULT_TRANSITION_DURATION_MILLISECOND)) togetherWith
        fadeOut(tween(DEFAULT_TRANSITION_DURATION_MILLISECOND))
}

/** Default transition spec for pop navigation. */
fun <T : Any> defaultPopTransitionSpec():
    AnimatedContentTransitionScope<Scene<T>>.() -> ContentTransform = {
    fadeIn(tween(DEFAULT_TRANSITION_DURATION_MILLISECOND)) togetherWith
        fadeOut(tween(DEFAULT_TRANSITION_DURATION_MILLISECOND))
}

/** Default transition spec for predictive back. */
fun <T : Any> defaultPredictivePopTransitionSpec():
    AnimatedContentTransitionScope<Scene<T>>.(@NavigationEvent.SwipeEdge Int) -> ContentTransform =
    {
        fadeIn(spring(dampingRatio = 1.0f, stiffness = 1600.0f)) togetherWith
            scaleOut(targetScale = 0.7f)
    }

@Composable
private fun <T : Any> defaultDecorators(): List<NavEntryDecorator<T>> = listOf(
    rememberSaveableStateHolderNavEntryDecorator(),
    rememberViewModelStoreNavEntryDecorator(),
)

/**
 * Renders [backStack] with a scene strategy list, transitions, and optional
 * shared-element support.
 */
@Composable
fun <T : Any> NavDisplay(
    backStack: List<T>,
    modifier: Modifier = Modifier,
    contentAlignment: Alignment = Alignment.TopStart,
    onBack: () -> Unit = {
        if (backStack is MutableList<T>) backStack.removeLastOrNull()
    },
    entryDecorators: List<NavEntryDecorator<T>> = defaultDecorators(),
    sceneStrategies: List<SceneStrategy<T>> = defaultSceneStrategies(),
    sceneDecoratorStrategies: List<SceneDecoratorStrategy<T>> = emptyList(),
    sharedTransitionScope: SharedTransitionScope? = null,
    sizeTransform: SizeTransform? = null,
    transitionSpec: AnimatedContentTransitionScope<Scene<T>>.() -> ContentTransform =
        immediateTransitionSpec(),
    popTransitionSpec: AnimatedContentTransitionScope<Scene<T>>.() -> ContentTransform =
        immediatePopTransitionSpec(),
    predictivePopTransitionSpec:
        AnimatedContentTransitionScope<Scene<T>>.(@NavigationEvent.SwipeEdge Int) -> ContentTransform =
        defaultPredictivePopTransitionSpec(),
    predictivePopTransformSpec:
        (AnimatedContentTransitionScope<Scene<T>>.(backEvent: () -> NavigationEvent) -> MutableContentTransform?)? = null,
    entryProvider: (key: T) -> NavEntry<T>,
) {
    require(backStack.isNotEmpty()) { "NavDisplay backstack cannot be empty" }
    val entries = rememberDecoratedNavEntries(
        backStack = backStack,
        entryDecorators = entryDecorators,
        entryProvider = entryProvider,
    )
    NavDisplay(
        entries = entries,
        modifier = modifier,
        contentAlignment = contentAlignment,
        sceneStrategies = sceneStrategies,
        sceneDecoratorStrategies = sceneDecoratorStrategies,
        sharedTransitionScope = sharedTransitionScope,
        sizeTransform = sizeTransform,
        transitionSpec = transitionSpec,
        popTransitionSpec = popTransitionSpec,
        predictivePopTransitionSpec = predictivePopTransitionSpec,
        predictivePopTransformSpec = predictivePopTransformSpec,
        onBack = onBack,
    )
}

/** Renders already-resolved [entries] with strategies, decorators, and transitions. */
@Composable
fun <T : Any> NavDisplay(
    entries: List<NavEntry<T>>,
    modifier: Modifier = Modifier,
    contentAlignment: Alignment = Alignment.TopStart,
    sceneStrategies: List<SceneStrategy<T>> = defaultSceneStrategies(),
    sceneDecoratorStrategies: List<SceneDecoratorStrategy<T>> = emptyList(),
    sharedTransitionScope: SharedTransitionScope? = null,
    sizeTransform: SizeTransform? = null,
    transitionSpec: AnimatedContentTransitionScope<Scene<T>>.() -> ContentTransform =
        immediateTransitionSpec(),
    popTransitionSpec: AnimatedContentTransitionScope<Scene<T>>.() -> ContentTransform =
        immediatePopTransitionSpec(),
    predictivePopTransitionSpec:
        AnimatedContentTransitionScope<Scene<T>>.(@NavigationEvent.SwipeEdge Int) -> ContentTransform =
        defaultPredictivePopTransitionSpec(),
    predictivePopTransformSpec:
        (AnimatedContentTransitionScope<Scene<T>>.(backEvent: () -> NavigationEvent) -> MutableContentTransform?)? = null,
    onBack: () -> Unit,
) {
    require(entries.isNotEmpty()) { "NavDisplay entries cannot be empty" }
    val lifecycleHost = remember { NavEntryLifecycleHost() }
    lifecycleHost.updateActive(entries.map { it.contentKey })
    DisposableEffect(lifecycleHost) {
        onDispose { lifecycleHost.clear() }
    }
    val lifecycleEntries = withEntryLifecycle(entries, lifecycleHost)
    val sceneState = rememberSceneState(
        entries = lifecycleEntries,
        sceneStrategies = sceneStrategies,
        sceneDecoratorStrategies = sceneDecoratorStrategies,
        sharedTransitionScope = sharedTransitionScope,
        onBack = onBack,
    )
    val navigationEventState = rememberNavigationEventState(sceneState)
    NavigationBackHandler(
        sceneState = sceneState,
        state = navigationEventState,
        onBackCompleted = onBack,
    )
    NavDisplay(
        sceneState = sceneState,
        navigationEventState = navigationEventState,
        modifier = modifier,
        contentAlignment = contentAlignment,
        sizeTransform = sizeTransform,
        transitionSpec = transitionSpec,
        popTransitionSpec = popTransitionSpec,
        predictivePopTransitionSpec = predictivePopTransitionSpec,
        predictivePopTransformSpec = predictivePopTransformSpec,
    )
}

/** Compatibility overload rendering one scene strategy and composable transition customization. */
@Composable
fun <T : Any> NavDisplay(
    backStack: List<T>,
    modifier: Modifier = Modifier,
    contentAlignment: Alignment = Alignment.TopStart,
    onBack: () -> Unit = {
        if (backStack is MutableList<T>) backStack.removeLastOrNull()
    },
    entryDecorators: List<NavEntryDecorator<T>> = defaultDecorators(),
    sceneStrategy: SceneStrategy<T>,
    sizeTransform: SizeTransform? = null,
    transitionSpec: AnimatedContentTransitionScope<Scene<T>>.() -> ContentTransform =
        immediateTransitionSpec(),
    popTransitionSpec: AnimatedContentTransitionScope<Scene<T>>.() -> ContentTransform =
        immediatePopTransitionSpec(),
    predictivePopTransitionSpec:
        AnimatedContentTransitionScope<Scene<T>>.(@NavigationEvent.SwipeEdge Int) -> ContentTransform =
        defaultPredictivePopTransitionSpec(),
    predictivePopTransformSpec:
        (AnimatedContentTransitionScope<Scene<T>>.(backEvent: () -> NavigationEvent) -> MutableContentTransform?)? = null,
    entryProvider: (key: T) -> NavEntry<T>,
) {
    NavDisplay(
        backStack = backStack,
        modifier = modifier,
        contentAlignment = contentAlignment,
        onBack = onBack,
        entryDecorators = entryDecorators,
        sceneStrategies = listOf(sceneStrategy),
        sizeTransform = sizeTransform,
        transitionSpec = transitionSpec,
        popTransitionSpec = popTransitionSpec,
        predictivePopTransitionSpec = predictivePopTransitionSpec,
        predictivePopTransformSpec = predictivePopTransformSpec,
        entryProvider = entryProvider,
    )
}

/** Compatibility overload rendering already-resolved entries with one scene strategy. */
@Composable
fun <T : Any> NavDisplay(
    entries: List<NavEntry<T>>,
    modifier: Modifier = Modifier,
    contentAlignment: Alignment = Alignment.TopStart,
    sceneStrategy: SceneStrategy<T>,
    sizeTransform: SizeTransform? = null,
    transitionSpec: AnimatedContentTransitionScope<Scene<T>>.() -> ContentTransform =
        immediateTransitionSpec(),
    popTransitionSpec: AnimatedContentTransitionScope<Scene<T>>.() -> ContentTransform =
        immediatePopTransitionSpec(),
    predictivePopTransitionSpec:
        AnimatedContentTransitionScope<Scene<T>>.(@NavigationEvent.SwipeEdge Int) -> ContentTransform =
        defaultPredictivePopTransitionSpec(),
    predictivePopTransformSpec:
        (AnimatedContentTransitionScope<Scene<T>>.(backEvent: () -> NavigationEvent) -> MutableContentTransform?)? = null,
    onBack: () -> Unit,
) {
    NavDisplay(
        entries = entries,
        modifier = modifier,
        contentAlignment = contentAlignment,
        sceneStrategies = listOf(sceneStrategy),
        sizeTransform = sizeTransform,
        transitionSpec = transitionSpec,
        popTransitionSpec = popTransitionSpec,
        predictivePopTransitionSpec = predictivePopTransitionSpec,
        predictivePopTransformSpec = predictivePopTransformSpec,
        onBack = onBack,
    )
}

/** Renders a hoisted [sceneState] with transitions and predictive-back support. */
@Composable
fun <T : Any> NavDisplay(
    sceneState: SceneState<T>,
    navigationEventState: NavigationEventState<SceneInfo<T>>,
    modifier: Modifier = Modifier,
    contentAlignment: Alignment = Alignment.TopStart,
    sizeTransform: SizeTransform? = null,
    transitionSpec: AnimatedContentTransitionScope<Scene<T>>.() -> ContentTransform =
        immediateTransitionSpec(),
    popTransitionSpec: AnimatedContentTransitionScope<Scene<T>>.() -> ContentTransform =
        immediatePopTransitionSpec(),
    predictivePopTransitionSpec:
        AnimatedContentTransitionScope<Scene<T>>.(@NavigationEvent.SwipeEdge Int) -> ContentTransform =
        defaultPredictivePopTransitionSpec(),
    predictivePopTransformSpec:
        (AnimatedContentTransitionScope<Scene<T>>.(backEvent: () -> NavigationEvent) -> MutableContentTransform?)? = null,
) {
    RenderNavDisplay(
        sceneState = sceneState,
        navigationEventState = navigationEventState,
        modifier = modifier,
        contentAlignment = contentAlignment,
        sizeTransform = sizeTransform,
        transitionSpec = transitionSpec,
        popTransitionSpec = popTransitionSpec,
        predictivePopTransitionSpec = predictivePopTransitionSpec,
        predictivePopTransformSpec = predictivePopTransformSpec,
    )
}

private val LocalNavEntryLifecycleCap = compositionLocalOf { LifecycleState.RESUMED }

private class NavEntryLifecycleOwner : LifecycleOwner {
    private val registry = LifecycleRegistry(this)
    override val lifecycle: Lifecycle get() = registry
    var active = false
    var composed = 0

    fun target(state: LifecycleState) {
        if (registry.currentState != LifecycleState.DESTROYED) {
            registry.currentState = state
        }
    }

    fun destroy() {
        if (registry.currentState != LifecycleState.DESTROYED) {
            registry.currentState = LifecycleState.DESTROYED
        }
    }
}

private class NavEntryLifecycleHost {
    private val owners = LinkedHashMap<Any, NavEntryLifecycleOwner>()
    private val caps = LinkedHashMap<Any, LinkedHashMap<Any, LifecycleState>>()
    private var activeKeys: Set<Any> = emptySet()

    fun updateActive(keys: List<Any>) {
        activeKeys = keys.toSet()
        for ((key, owner) in owners) {
            owner.active = key in activeKeys
            refresh(key, owner)
        }
        val iterator = owners.entries.iterator()
        while (iterator.hasNext()) {
            val (key, owner) = iterator.next()
            if (!owner.active && owner.composed == 0) {
                caps.remove(key)
                owner.target(LifecycleState.CREATED)
                owner.destroy()
                iterator.remove()
            }
        }
    }

    fun getOrCreate(key: Any): NavEntryLifecycleOwner =
        owners.getOrPut(key) {
            NavEntryLifecycleOwner().also { it.active = key in activeKeys }
        }

    fun composed(owner: NavEntryLifecycleOwner) {
        owner.composed++
    }

    fun setCap(key: Any, owner: NavEntryLifecycleOwner, token: Any, state: LifecycleState) {
        if (owners[key] !== owner) return
        val entries = caps.getOrPut(key) { LinkedHashMap() }
        if (entries[token] == state) return
        entries[token] = state
        refresh(key, owner)
    }

    fun removeCap(key: Any, owner: NavEntryLifecycleOwner, token: Any) {
        if (owners[key] !== owner) return
        val entries = caps[key] ?: return
        entries.remove(token)
        if (entries.isEmpty()) caps.remove(key)
        refresh(key, owner)
    }

    fun disposed(key: Any, owner: NavEntryLifecycleOwner) {
        owner.composed = (owner.composed - 1).coerceAtLeast(0)
        if (owner.composed != 0) return
        caps.remove(key)
        if (owner.active) {
            owner.target(LifecycleState.CREATED)
        } else {
            owner.target(LifecycleState.CREATED)
            owner.destroy()
            if (owners[key] === owner) owners.remove(key)
        }
    }

    private fun refresh(key: Any, owner: NavEntryLifecycleOwner) {
        if (!owner.active) {
            owner.target(LifecycleState.CREATED)
            return
        }
        val best = caps[key]?.values?.maxByOrNull { it.ordinal }
        owner.target(best ?: LifecycleState.CREATED)
    }

    fun clear() {
        for (owner in owners.values) owner.destroy()
        owners.clear()
        caps.clear()
    }
}

@Composable
private fun <T : Any> NavEntryLifecycleScope(
    entry: NavEntry<T>,
    host: NavEntryLifecycleHost,
) {
    val contentKey = entry.contentKey
    val owner = remember(contentKey, host) { host.getOrCreate(contentKey) }
    val token = remember(contentKey, host) { Any() }
    DisposableEffect(contentKey, host, token) {
        host.composed(owner)
        onDispose { host.disposed(contentKey, owner) }
    }
    val latestCap = rememberUpdatedState(LocalNavEntryLifecycleCap.current)
    val parentLifecycle = LocalLifecycleOwner.current.lifecycle
    val applyCap: () -> Unit = remember(contentKey, host, owner, token, parentLifecycle) {
        {
            val parentState = parentLifecycle.currentState
            if (parentState != LifecycleState.DESTROYED) {
                val cap = latestCap.value
                val effective = if (parentState.isAtLeast(cap)) cap else parentState
                host.setCap(contentKey, owner, token, effective)
            }
        }
    }
    DisposableEffect(applyCap) {
        val observer = LifecycleEventObserver { _, _ -> applyCap() }
        parentLifecycle.addObserver(observer)
        applyCap()
        onDispose {
            parentLifecycle.removeObserver(observer)
            host.removeCap(contentKey, owner, token)
        }
    }
    SideEffect { applyCap() }
    CompositionLocalProvider(LocalLifecycleOwner provides owner) {
        entry.Content()
    }
}

@Composable
private fun <T : Any> withEntryLifecycle(
    entries: List<NavEntry<T>>,
    host: NavEntryLifecycleHost,
): List<NavEntry<T>> {
    val latestEntries = rememberUpdatedState(entries)
    val signatures = entries.map { it.contentKey to it.metadata }
    return remember(signatures, host) {
        entries.map { entry ->
            val contentKey = entry.contentKey
            NavEntry(navEntry = entry) { _ ->
                val latest = latestEntries.value.firstOrNull {
                    it.contentKey == contentKey
                } ?: entry
                NavEntryLifecycleScope(latest, host)
            }
        }
    }
}

private data class AnimatedSceneKey(val clazz: KClass<*>, val key: Any) {
    constructor(scene: Scene<*>) : this(scene::class, scene.key)
}

private fun calculateIsPop(
    oldBackStack: List<Any>,
    newBackStack: List<Any>,
): Boolean {
    if (oldBackStack.isEmpty() || newBackStack.isEmpty()) return false
    if (oldBackStack.first() != newBackStack.first()) return false
    if (newBackStack.size > oldBackStack.size) return false
    val divergingIndex = newBackStack.indices.firstOrNull { newBackStack[it] != oldBackStack[it] }
    return divergingIndex == null && newBackStack.size != oldBackStack.size
}

@Suppress("UNCHECKED_CAST")
private fun <T : Any> Scene<T>.contentTransform(
    key: NavMetadataKey<AnimatedContentTransitionScope<Scene<*>>.() -> ContentTransform>,
): (AnimatedContentTransitionScope<Scene<T>>.() -> ContentTransform?)? =
    metadata[key.toString()] as? AnimatedContentTransitionScope<Scene<T>>.() -> ContentTransform?

@Suppress("UNCHECKED_CAST")
private fun <T : Any> Scene<T>.predictivePopSpec():
    (AnimatedContentTransitionScope<Scene<T>>.(@NavigationEvent.SwipeEdge Int) -> ContentTransform?)? =
    metadata[NavDisplay.PredictivePopTransitionKey] as?
        AnimatedContentTransitionScope<Scene<T>>.(@NavigationEvent.SwipeEdge Int) -> ContentTransform?

@Suppress("UNCHECKED_CAST")
private fun <T : Any> Scene<T>.predictivePopTransformSpec():
    (AnimatedContentTransitionScope<Scene<T>>.(backEvent: () -> NavigationEvent) -> MutableContentTransform?)? =
    metadata[NavDisplay.PredictivePopTransformKey] as?
        AnimatedContentTransitionScope<Scene<T>>.(backEvent: () -> NavigationEvent) -> MutableContentTransform?

private fun GraphicsLayerScope.applyPredictiveTransform(values: TransformValues?) {
    if (values == null) return
    alpha = values.alpha
    scaleX = values.scale
    scaleY = values.scale
    translationX = values.offset.x.toFloat()
    translationY = values.offset.y.toFloat()
    transformOrigin = values.transformOrigin
}

@Composable
private fun <T : Any> RenderNavDisplay(
    sceneState: SceneState<T>,
    navigationEventState: NavigationEventState<SceneInfo<T>>,
    modifier: Modifier,
    contentAlignment: Alignment,
    sizeTransform: SizeTransform?,
    transitionSpec: AnimatedContentTransitionScope<Scene<T>>.() -> ContentTransform,
    popTransitionSpec: AnimatedContentTransitionScope<Scene<T>>.() -> ContentTransform,
    predictivePopTransitionSpec:
        AnimatedContentTransitionScope<Scene<T>>.(@NavigationEvent.SwipeEdge Int) -> ContentTransform,
    predictivePopTransformSpec:
        (AnimatedContentTransitionScope<Scene<T>>.(backEvent: () -> NavigationEvent) -> MutableContentTransform?)? = null,
) {
    val lifecycleEntries = sceneState.entries

    val previousKeys = remember { mutableStateOf(lifecycleEntries.map { it.contentKey }) }
    val isPop = remember { mutableStateOf(false) }
    val currentKeys = lifecycleEntries.map { it.contentKey }
    if (currentKeys != previousKeys.value) {
        isPop.value = calculateIsPop(previousKeys.value, currentKeys)
        previousKeys.value = currentKeys
    }

    val scope = rememberCoroutineScope()
    val overlays = remember { mutableStateOf(sceneState.overlayScenes) }
    val removing = remember { mutableStateOf(emptySet<Any>()) }

    SideEffect {
        val current = sceneState.overlayScenes
        val currentKeys = current.mapTo(HashSet(current.size)) { it.key }
        val removed = overlays.value.filter { it.key !in currentKeys && it.key !in removing.value }
        val next = ArrayList<OverlayScene<T>>(current.size + removed.size)
        next.addAll(current)
        next.addAll(removed)
        if (next != overlays.value) overlays.value = next
        for (overlay in removed) {
            removing.value = removing.value + overlay.key
            scope.launch(start = CoroutineStart.UNDISPATCHED) {
                try {
                    overlay.onRemove()
                } finally {
                    overlays.value = overlays.value.filterNot { it.key == overlay.key }
                    removing.value = removing.value - overlay.key
                }
            }
        }
    }

    val currentOverlayKeys = sceneState.overlayScenes.map { it.key }.toSet()
    val topOverlayKey = sceneState.overlayScenes.firstOrNull()?.key
    val renderedOverlays = overlays.value
    val overlayExclusions = buildMap<Any, Set<Any>> {
        val claimed = HashSet<Any>()
        for (overlay in sceneState.overlayScenes) {
            put(overlay.key, claimed.toSet())
            overlay.entries.forEach { claimed.add(it.contentKey) }
        }
        put(OVERLAY_BASE_KEY, claimed.toSet())
    }
    val baseOverlayExclusions = overlayExclusions[OVERLAY_BASE_KEY].orEmpty()
    val baseCap = if (
        sceneState.overlayScenes.isNotEmpty() || renderedOverlays.isNotEmpty()
    ) {
        LifecycleState.STARTED
    } else {
        LifecycleState.RESUMED
    }

    val gesture = navigationEventState.transitionState
    val gestureEvent = (gesture as? NavigationEventTransitionState.InProgress)?.latestEvent
    val previousScene = sceneState.previousScenes.lastOrNull()
    val inPredictiveBack = gestureEvent != null && previousScene != null
    val gestureProgress = gestureEvent?.progress?.coerceIn(0f, 1f) ?: 0f
    val previewSize = remember { mutableStateOf(IntSize.Zero) }
    val targetSize = remember { mutableStateOf(IntSize.Zero) }
    var predictiveTransform: MutableContentTransform? = null
    var predictiveInitial: TransformValues? = null
    var predictiveTarget: TransformValues? = null
    if (gestureEvent != null && previousScene != null) {
        // Evaluate the predictive spec so metadata overrides are honored while the
        // gesture preview is displayed.
        val swipeEdge = gestureEvent.swipeEdge
        val specScope = AnimatedContentTransitionScope(
            initialState = sceneState.currentScene,
            targetState = previousScene,
            contentAlignment = contentAlignment,
        )
        predictiveTransform = sceneState.currentScene.predictivePopTransformSpec()
            ?.invoke(specScope) { gestureEvent }
            ?: predictivePopTransformSpec?.invoke(specScope) { gestureEvent }
        if (predictiveTransform == null) {
            val predictiveSpec = sceneState.currentScene.predictivePopSpec()
                ?.invoke(specScope, swipeEdge)
                ?: predictivePopTransitionSpec(specScope, swipeEdge)
            @Suppress("UNUSED_VARIABLE")
            val evaluated = predictiveSpec
        } else {
            predictiveInitial = predictiveTransform?.initialValues(previewSize.value)
            predictiveTarget = predictiveTransform?.targetValues(targetSize.value)
        }
    }

    var animatedContentScope: AnimatedContentScope? = null
    CompositionLocalProvider(LocalInlineLayoutContent provides false) {
        Box(modifier = modifier, contentAlignment = contentAlignment) {
            if (gestureEvent != null && previousScene != null) {
                key(AnimatedSceneKey(previousScene), "predictive-preview") {
                    val previewLifecycle = rememberLifecycleOwner(
                        maxLifecycle = Lifecycle.State.STARTED,
                    )
                    CompositionLocalProvider(
                        LocalLifecycleOwner provides previewLifecycle,
                        LocalNavEntryLifecycleCap provides LifecycleState.STARTED,
                        LocalCurrentScene provides previousScene,
                        LocalEntriesToExcludeFromCurrentScene provides sceneState.currentScene.entries
                            .mapTo(HashSet()) { it.contentKey },
                    ) {
                        Box(
                            Modifier.onSizeChanged { previewSize.value = it }.graphicsLayer {
                                applyPredictiveTransform(predictiveInitial)
                            },
                        ) {
                            previousScene.content()
                        }
                    }
                }
            }
            val animatedModifier = if (inPredictiveBack && predictiveTransform == null) {
                Modifier.graphicsLayer {
                    val scale = 1f - 0.3f * gestureProgress
                    scaleX = scale
                    scaleY = scale
                    alpha = 1f - 0.3f * gestureProgress
                }
            } else {
                Modifier
            }
            AnimatedContent(
                targetState = sceneState.currentScene,
                modifier = animatedModifier,
                transitionSpec = {
                    val pop = isPop.value
                    val sceneForSpec = if (pop) initialState else targetState
                    val explicit = if (pop) {
                        sceneForSpec.contentTransform(NavDisplay.PopTransitionKey)?.invoke(this)
                    } else {
                        sceneForSpec.contentTransform(NavDisplay.TransitionKey)?.invoke(this)
                    }
                    val resolved = explicit ?: if (pop) {
                        popTransitionSpec(this)
                    } else {
                        transitionSpec(this)
                    }
                    val sized = if (sizeTransform != null) {
                        resolved.copy(sizeTransform = sizeTransform)
                    } else {
                        resolved
                    }
                    sized.copy(targetContentZIndex = if (pop) -1f else 1f)
                },
                contentAlignment = contentAlignment,
                label = "NavDisplay",
                contentKey = { AnimatedSceneKey(it) },
            ) { targetScene ->
                animatedContentScope = this
                val isCurrent = targetScene == sceneState.currentScene
                val cap = when {
                    !isCurrent -> LifecycleState.CREATED
                    inPredictiveBack -> LifecycleState.STARTED
                    baseCap == LifecycleState.STARTED -> LifecycleState.STARTED
                    else -> LifecycleState.RESUMED
                }
                val excluded = buildSet {
                    addAll(baseOverlayExclusions)
                    if (!isCurrent) {
                        sceneState.currentScene.entries.forEach { add(it.contentKey) }
                    }
                }
                val sceneLifecycle = rememberLifecycleOwner(
                    maxLifecycle = if (cap == LifecycleState.RESUMED) {
                        Lifecycle.State.RESUMED
                    } else {
                        Lifecycle.State.STARTED
                    },
                )
                CompositionLocalProvider(
                    LocalLifecycleOwner provides sceneLifecycle,
                    LocalNavEntryLifecycleCap provides cap,
                    LocalCurrentScene provides targetScene,
                    LocalEntriesToExcludeFromCurrentScene provides excluded,
                    LocalNavAnimatedContentScope provides this,
                ) {
                    if (predictiveTransform != null) {
                        Box(
                            Modifier.onSizeChanged { targetSize.value = it }.graphicsLayer {
                                applyPredictiveTransform(predictiveTarget)
                            },
                        ) {
                            targetScene.content()
                        }
                    } else {
                        targetScene.content()
                    }
                }
            }
            for (index in renderedOverlays.indices.reversed()) {
                val overlay = renderedOverlays[index]
                val cap = when {
                    overlay.key !in currentOverlayKeys -> LifecycleState.CREATED
                    overlay.key == topOverlayKey -> LifecycleState.RESUMED
                    else -> LifecycleState.STARTED
                }
                val excluded = buildSet {
                    addAll(overlayExclusions[overlay.key].orEmpty())
                    if (overlay.key !in currentOverlayKeys) {
                        sceneState.currentScene.entries.forEach { add(it.contentKey) }
                        sceneState.overlayScenes.forEach { current ->
                            current.entries.forEach { add(it.contentKey) }
                        }
                    }
                }
                key(overlay.key, overlay::class) {
                    val overlayLifecycle = rememberLifecycleOwner(
                        maxLifecycle = when (cap) {
                            LifecycleState.RESUMED -> Lifecycle.State.RESUMED
                            LifecycleState.CREATED -> Lifecycle.State.CREATED
                            else -> Lifecycle.State.STARTED
                        },
                    )
                    val scopeLocal = animatedContentScope
                    if (scopeLocal != null) {
                        CompositionLocalProvider(
                            LocalLifecycleOwner provides overlayLifecycle,
                            LocalNavEntryLifecycleCap provides cap,
                            LocalCurrentScene provides overlay,
                            LocalEntriesToExcludeFromCurrentScene provides excluded,
                            LocalNavAnimatedContentScope provides scopeLocal,
                        ) {
                            overlay.content()
                        }
                    } else {
                        CompositionLocalProvider(
                            LocalLifecycleOwner provides overlayLifecycle,
                            LocalNavEntryLifecycleCap provides cap,
                            LocalCurrentScene provides overlay,
                            LocalEntriesToExcludeFromCurrentScene provides excluded,
                        ) {
                            overlay.content()
                        }
                    }
                }
            }
        }
    }
}

private val OVERLAY_BASE_KEY = Any()
