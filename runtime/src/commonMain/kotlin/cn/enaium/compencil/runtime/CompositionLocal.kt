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


package cn.enaium.compencil.runtime

/**
 * An immutable map of composition locals visible in a [CompositionContext].
 *
 * A value is returned as a [ProvidedValue] so callers can inspect both the
 * local and the value supplied for it, matching Compose's runtime contract.
 */
class CompositionLocalMap internal constructor(
    internal val rawValues: Map<CompositionLocal<*>, Any?>,
) {

    val size: Int get() = rawValues.size

    fun isEmpty(): Boolean = rawValues.isEmpty()

    operator fun <T> get(local: CompositionLocal<T>): ProvidedValue<T>? {
        if (!rawValues.containsKey(local)) return null
        @Suppress("UNCHECKED_CAST")
        return ProvidedValue(local, rawValues[local] as T)
    }

    fun contains(local: CompositionLocal<*>): Boolean = rawValues.containsKey(local)

    /** A detached snapshot of the raw local values. */
    fun asMap(): Map<CompositionLocal<*>, Any?> = rawValues.toMap()

    companion object {
        val Empty: CompositionLocalMap = CompositionLocalMap(emptyMap())
    }
}

/**
 * An immutable set of values provided to a subtree.
 */
internal object Absent

class CompositionLocalContext private constructor(
    @PublishedApi internal val baseValues: Map<CompositionLocal<*>, Any?>?,
    @PublishedApi internal val parent: CompositionLocalContext?,
    @PublishedApi internal val overrideLocal: CompositionLocal<*>?,
    @PublishedApi internal val overrideValue: Any?,
) {

    internal constructor(values: Map<CompositionLocal<*>, Any?>) :
        this(values, null, null, null)

    private var effectiveValues: Map<CompositionLocal<*>, Any?>? = baseValues

    private var cachedLocal: CompositionLocal<*>? = null
    private var cachedProvidedValue: Any? = null
    private var cachedCanOverride: Boolean = false
    private var cachedChild: CompositionLocalContext? = null

    internal val values: Map<CompositionLocal<*>, Any?>
        get() = effective()

    private fun effective(): Map<CompositionLocal<*>, Any?> {
        effectiveValues?.let { return it }
        val next = LinkedHashMap<CompositionLocal<*>, Any?>(parent!!.effective())
        next[overrideLocal!!] = overrideValue
        effectiveValues = next
        return next
    }

    internal inline fun lookup(local: CompositionLocal<*>): Any? {
        var context: CompositionLocalContext = this
        while (true) {
            val key = context.overrideLocal
            if (key != null) {
                if (key === local) return context.overrideValue
            } else {
                val base = context.baseValues
                if (base != null) {
                    val value = base[local]
                    if (value != null || base.containsKey(local)) return value
                }
            }
            context = context.parent ?: return Absent
        }
    }

    /** The locals represented as a map suitable for a [CompositionContext]. */
    val compositionLocals: CompositionLocalMap get() = CompositionLocalMap(effective())

    internal fun toLocalMap(): CompositionLocalMap = CompositionLocalMap(effective())

    internal fun <T> read(local: CompositionLocal<T>): T? {
        val value = lookup(local)
        if (value !== Absent) {
            @Suppress("UNCHECKED_CAST")
            return value as T
        }
        return null
    }

    internal fun contains(local: CompositionLocal<*>): Boolean = lookup(local) !== Absent

    internal fun readRaw(local: CompositionLocal<*>): Any? {
        val value = lookup(local)
        return if (value === Absent) null else value
    }

    internal inline fun <T> readOrDefault(local: CompositionLocal<T>, defaultFactory: () -> T): T {
        val value = lookup(local)
        if (value !== Absent) {
            @Suppress("UNCHECKED_CAST")
            return value as T
        }
        return defaultFactory()
    }

    internal fun withProvided(value: ProvidedValue<*>): CompositionLocalContext {
        val existing = lookup(value.local)
        val contained = existing !== Absent
        if (!value.canOverride && contained) return this
        if (contained && existing == value.value) return this
        val cached = cachedChild
        if (cached != null && cachedLocal === value.local &&
            cachedProvidedValue == value.value && cachedCanOverride == value.canOverride
        ) return cached
        val child = CompositionLocalContext(null, this, value.local, value.value)
        cachedLocal = value.local
        cachedProvidedValue = value.value
        cachedCanOverride = value.canOverride
        cachedChild = child
        return child
    }

    internal fun withProvided(
        first: ProvidedValue<*>,
        second: ProvidedValue<*>,
    ): CompositionLocalContext {
        var next = withProvided(first)
        next = next.withProvided(second)
        return next
    }

    internal fun withProvided(vararg provided: ProvidedValue<*>): CompositionLocalContext {
        var changed = false
        for (i in provided.indices) {
            val value = provided[i]
            val existing = lookup(value.local)
            val contained = existing !== Absent
            if (!value.canOverride && contained) continue
            if (!contained || existing != value.value) {
                changed = true
                break
            }
        }
        if (!changed) return this
        val next = LinkedHashMap<CompositionLocal<*>, Any?>(effective())
        for (i in provided.indices) {
            val value = provided[i]
            val existing = lookup(value.local)
            if (!value.canOverride && existing !== Absent) continue
            next[value.local] = value.value
        }
        return CompositionLocalContext(next)
    }

    /**
     * Compares only dynamic bindings. Static locals do not invalidate skipped
     * child groups and are picked up the next time the child composes.
     */
    internal inline fun sameDynamicBindings(other: CompositionLocalContext): Boolean {
        if (this === other) return true
        val parent = parent
        val key = overrideLocal
        if (parent != null && parent === other.parent && key != null && key === other.overrideLocal) {
            return key.isStatic || overrideValue == other.overrideValue
        }
        val values = effective()
        val otherValues = other.effective()
        for ((entryKey, value) in values) {
            if (entryKey.isStatic) continue
            if (!otherValues.containsKey(entryKey) || otherValues[entryKey] != value) return false
        }
        for ((entryKey, value) in otherValues) {
            if (entryKey.isStatic) continue
            if (!values.containsKey(entryKey) || values[entryKey] != value) return false
        }
        return true
    }

    companion object {
        val Empty = CompositionLocalContext(emptyMap())

        internal fun fromMap(values: Map<CompositionLocal<*>, Any?>): CompositionLocalContext =
            CompositionLocalContext(values)
    }
}

/**
 * A value that is implicitly passed down the UI tree.
 *
 * Reading [current] outside a provider returns the default value.
 */
abstract class CompositionLocal<T> internal constructor(
    @PublishedApi internal val defaultFactory: () -> T,
    internal val isStatic: Boolean = false,
) {
    @PublishedApi internal var readHook: (() -> Unit)? = null

    val defaultValue: T get() = defaultFactory()

    val current: T
        inline get() {
            readHook?.invoke()
            var context: CompositionLocalContext? = runtimeCompositionLocals()
            while (context != null) {
                val key = context.overrideLocal
                if (key != null) {
                    if (key === this) {
                        @Suppress("UNCHECKED_CAST")
                        return context.overrideValue as T
                    }
                } else {
                    val base = context.baseValues
                    if (base != null) {
                        val value = base[this]
                        if (value != null || base.containsKey(this)) {
                            @Suppress("UNCHECKED_CAST")
                            return value as T
                        }
                    }
                }
                context = context.parent
            }
            return defaultFactory()
        }

    /** Reads this local from an already-resolved composition local context. */
    inline fun read(context: CompositionLocalContext): T {
        readHook?.invoke()
        var cursor: CompositionLocalContext? = context
        while (cursor != null) {
            val key = cursor.overrideLocal
            if (key != null) {
                if (key === this) {
                    @Suppress("UNCHECKED_CAST")
                    return cursor.overrideValue as T
                }
            } else {
                val base = cursor.baseValues
                if (base != null) {
                    val value = base[this]
                    if (value != null || base.containsKey(this)) {
                        @Suppress("UNCHECKED_CAST")
                        return value as T
                    }
                }
            }
            cursor = cursor.parent
        }
        return defaultFactory()
    }
}

@PublishedApi
internal inline fun runtimeCompositionLocals(): CompositionLocalContext =
    runtimeThreadContext().locals

/** A [CompositionLocal] whose value can be provided with [provides]. */
class ProvidableCompositionLocal<T> internal constructor(
    defaultFactory: () -> T,
    isStatic: Boolean = false,
) : CompositionLocal<T>(defaultFactory, isStatic) {

    infix fun provides(value: T): ProvidedValue<T> = ProvidedValue(this, value)

    /** Provides [value] only when no ancestor has provided this local. */
    infix fun providesDefault(value: T): ProvidedValue<T> = ProvidedValue(this, value, canOverride = false)
}

/** A value passed to [CompositionLocalProvider]. */
class ProvidedValue<T> internal constructor(
    val local: CompositionLocal<T>,
    val value: T,
    val canOverride: Boolean = true,
)

/** Creates a dynamic local whose reads invalidate the observing composition scope. */
fun <T> compositionLocalOf(defaultFactory: () -> T): ProvidableCompositionLocal<T> =
    ProvidableCompositionLocal(defaultFactory, isStatic = false)

/**
 * Creates a dynamic local that additionally invokes [onRead] whenever its value
 * is read during composition. Primitive providers can use this to detect content
 * that still requires composition-time color updates.
 */
fun <T> compositionLocalOf(defaultFactory: () -> T, onRead: () -> Unit): ProvidableCompositionLocal<T> =
    ProvidableCompositionLocal(defaultFactory, isStatic = false).also { it.readHook = onRead }

/**
 * Creates a static local. Changing a static local does not invalidate child
 * restart groups; the new value is observed when the child composes again.
 */
fun <T> staticCompositionLocalOf(defaultFactory: () -> T): ProvidableCompositionLocal<T> =
    ProvidableCompositionLocal(defaultFactory, isStatic = true)

/** The locals visible to the composition currently executing. */
val currentCompositionLocalContext: CompositionLocalContext
    inline get() = runtimeCompositionLocals()

private class CompositionLocalProviderCache {
    private var base: CompositionLocalContext? = null
    private var locals: Array<CompositionLocal<*>?>? = null
    private var values: Array<Any?>? = null
    private var context: CompositionLocalContext = CompositionLocalContext.Empty

    fun resolve(base: CompositionLocalContext, provided: Array<out ProvidedValue<*>>): CompositionLocalContext {
        val cachedLocals = locals
        val cachedValues = values
        var same = this.base === base && cachedLocals != null && cachedValues != null &&
            cachedLocals.size == provided.size
        if (same) {
            for (index in provided.indices) {
                val next = provided[index]
                if (cachedLocals!![index] !== next.local || cachedValues!![index] != next.value) {
                    same = false
                    break
                }
            }
        }
        if (same) return context
        val nextContext = base.withProvided(*provided)
        this.base = base
        val nextLocals = arrayOfNulls<CompositionLocal<*>>(provided.size)
        val nextValues = arrayOfNulls<Any?>(provided.size)
        for (index in provided.indices) {
            val next = provided[index]
            nextLocals[index] = next.local
            nextValues[index] = next.value
        }
        locals = nextLocals
        values = nextValues
        context = nextContext
        return nextContext
    }
}



/**
 * Provides values to [content] and everything composed inside it.
 */
@NonRestartableComposable
@Composable
fun CompositionLocalProvider(
    value: ProvidedValue<*>,
    content: @Composable () -> Unit,
) {
    val threadContext = runtimeThreadContext()
    val previous = threadContext.locals
    threadContext.locals = previous.withProvided(value)
    try {
        content()
    } finally {
        threadContext.locals = previous
    }
}

@NonRestartableComposable
@Composable
fun CompositionLocalProvider(
    first: ProvidedValue<*>,
    second: ProvidedValue<*>,
    content: @Composable () -> Unit,
) {
    val threadContext = runtimeThreadContext()
    val previous = threadContext.locals
    threadContext.locals = previous.withProvided(first, second)
    try {
        content()
    } finally {
        threadContext.locals = previous
    }
}

@NonRestartableComposable
@Composable
fun CompositionLocalProvider(
    vararg values: ProvidedValue<*>,
    content: @Composable () -> Unit,
) {
    val threadContext = runtimeThreadContext()
    val previous = threadContext.locals
    val cache = remember { CompositionLocalProviderCache() }
    threadContext.locals = cache.resolve(previous, values)
    try {
        content()
    } finally {
        threadContext.locals = previous
    }
}

/**
 * Provides an already captured local context to [content].
 *
 * Retained overlay layers use this to restore the locals visible at the call
 * site of a popup.
 */
@NonRestartableComposable
@Composable
fun CompositionLocalProvider(
    context: CompositionLocalContext,
    content: @Composable () -> Unit,
) {
    val threadContext = runtimeThreadContext()
    val previous = threadContext.locals
    threadContext.locals = context
    try {
        content()
    } finally {
        threadContext.locals = previous
    }
}

/**
 * A type-safe key used to resolve a default value from the hosting environment.
 */
interface HostDefaultKey<T>

/** Supplies host-dependent defaults to composition locals. */
interface HostDefaultProvider {
    fun <T> getHostDefault(key: HostDefaultKey<T>): T?
}

/** The host-default provider visible to the composition. */
val LocalHostDefaultProvider: ProvidableCompositionLocal<HostDefaultProvider?> =
    staticCompositionLocalOf { null }

/**
 * Provides a host-resolved default local. This overload accepts a nullable
 * value while keeping the same provider semantics as Compose.
 */
fun <T> ProvidableCompositionLocal<T>.provides(value: T, canOverride: Boolean): ProvidedValue<T> =
    ProvidedValue(this, value, canOverride)

/** Creates a composition local whose default is resolved by the host. */
fun <T> compositionLocalWithHostDefaultOf(
    key: HostDefaultKey<T>,
): ProvidableCompositionLocal<T?> = staticCompositionLocalOf {
    LocalHostDefaultProvider.current?.getHostDefault(key)
}
