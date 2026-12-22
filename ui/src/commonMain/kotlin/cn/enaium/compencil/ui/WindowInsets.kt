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

package cn.enaium.compencil.ui

import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.InsetsPx
import cn.enaium.compencil.geometry.IntSize
import cn.enaium.compencil.geometry.LayoutDirection
import cn.enaium.compencil.geometry.roundToIntCompat
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.compositionLocalOf
import cn.enaium.compencil.runtime.staticCompositionLocalOf

/** A category of window inset that can be selected or excluded. */
enum class WindowInsetsType {
    SystemBars,
    StatusBars,
    NavigationBars,
    CaptionBar,
    Ime,
    DisplayCutout,
    SafeDrawing,
    SafeGestures,
    SafeContent,
}

/** A set of sides for [WindowInsets.only]. */
class WindowInsetsSides private constructor(internal val mask: Int) {

    operator fun plus(other: WindowInsetsSides): WindowInsetsSides = WindowInsetsSides(mask or other.mask)

    companion object {
        val Start: WindowInsetsSides = WindowInsetsSides(1)
        val Top: WindowInsetsSides = WindowInsetsSides(2)
        val End: WindowInsetsSides = WindowInsetsSides(4)
        val Bottom: WindowInsetsSides = WindowInsetsSides(8)
        val Horizontal: WindowInsetsSides = Start + End
        val Vertical: WindowInsetsSides = Top + Bottom
        val All: WindowInsetsSides = Horizontal + Vertical
    }
}

/**
 * Platform window insets in surface-local physical pixels.
 *
 * The host keeps the surface at its full size and publishes these values to the
 * composition. System-bar padding consumed by the host is already excluded.
 * UI code can therefore move a keyboard-aware composer without resizing the
 * native window or recreating its swapchain.
 *
 * Companion values such as [WindowInsets.ime] and [WindowInsets.safeDrawing]
 * are type descriptors resolved against [LocalWindowInsets] by the padding
 * modifiers; a directly constructed instance carries concrete inset values.
 */
data class WindowInsets(
    val systemBars: InsetsPx = InsetsPx.Zero,
    val ime: InsetsPx = InsetsPx.Zero,
    val displayCutout: InsetsPx = InsetsPx.Zero,
    val statusBars: InsetsPx = InsetsPx.Zero,
    val navigationBars: InsetsPx = InsetsPx.Zero,
    val captionBar: InsetsPx = InsetsPx.Zero,
) {

    internal var kind: WindowInsetsType? = null
        private set

    /** The drawing area after status bars, navigation bars, notches and the IME. */
    fun safeDrawing(): InsetsPx = maxOf(
        maxOf(maxOf(this.systemBars, this.statusBars), maxOf(this.navigationBars, this.captionBar)),
        maxOf(this.ime, this.displayCutout),
    )

    /** The gesture-safe area, excluding the software keyboard. */
    fun safeGestures(): InsetsPx = maxOf(
        maxOf(maxOf(this.systemBars, this.statusBars), maxOf(this.navigationBars, this.captionBar)),
        this.displayCutout,
    )

    /** The content-safe area, which avoids both system gestures and the IME. */
    fun safeContent(): InsetsPx = maxOf(safeDrawing(), safeGestures())

    /** The combined concrete insets represented by this value. */
    fun asInsetsPx(): InsetsPx = maxOf(safeDrawing(), this.captionBar)

    fun getLeft(
        @Suppress("UNUSED_PARAMETER") density: Density = Density.Default,
        @Suppress("UNUSED_PARAMETER") layoutDirection: LayoutDirection = LayoutDirection.Ltr,
    ): Int = asInsetsPx().left.roundToIntCompat()

    fun getTop(
        @Suppress("UNUSED_PARAMETER") density: Density = Density.Default,
        @Suppress("UNUSED_PARAMETER") layoutDirection: LayoutDirection = LayoutDirection.Ltr,
    ): Int = asInsetsPx().top.roundToIntCompat()

    fun getRight(
        @Suppress("UNUSED_PARAMETER") density: Density = Density.Default,
        @Suppress("UNUSED_PARAMETER") layoutDirection: LayoutDirection = LayoutDirection.Ltr,
    ): Int = asInsetsPx().right.roundToIntCompat()

    fun getBottom(
        @Suppress("UNUSED_PARAMETER") density: Density = Density.Default,
        @Suppress("UNUSED_PARAMETER") layoutDirection: LayoutDirection = LayoutDirection.Ltr,
    ): Int = asInsetsPx().bottom.roundToIntCompat()

    val left: Int get() = getLeft()
    val top: Int get() = getTop()
    val right: Int get() = getRight()
    val bottom: Int get() = getBottom()

    /** Per-side maximum of this and [other]. */
    fun union(other: WindowInsets): WindowInsets = WindowInsets(
        systemBars = maxOf(this.systemBars, other.systemBars),
        ime = maxOf(this.ime, other.ime),
        displayCutout = maxOf(this.displayCutout, other.displayCutout),
        statusBars = maxOf(this.statusBars, other.statusBars),
        navigationBars = maxOf(this.navigationBars, other.navigationBars),
        captionBar = maxOf(this.captionBar, other.captionBar),
    )

    /** Alias for [union]. */
    fun max(other: WindowInsets): WindowInsets = union(other)

    /** Per-side sum of this and [other]. */
    fun add(other: WindowInsets): WindowInsets = WindowInsets(
        systemBars = add(this.systemBars, other.systemBars),
        ime = add(this.ime, other.ime),
        displayCutout = add(this.displayCutout, other.displayCutout),
        statusBars = add(this.statusBars, other.statusBars),
        navigationBars = add(this.navigationBars, other.navigationBars),
        captionBar = add(this.captionBar, other.captionBar),
    )

    /** Keeps only the category selected by [type]. */
    fun only(type: WindowInsetsType): WindowInsets = when (type) {
        WindowInsetsType.SystemBars -> WindowInsets(systemBars = this.systemBars)
        WindowInsetsType.StatusBars -> WindowInsets(statusBars = this.statusBars)
        WindowInsetsType.NavigationBars -> WindowInsets(navigationBars = this.navigationBars)
        WindowInsetsType.CaptionBar -> WindowInsets(captionBar = this.captionBar)
        WindowInsetsType.Ime -> WindowInsets(ime = this.ime)
        WindowInsetsType.DisplayCutout -> WindowInsets(displayCutout = this.displayCutout)
        WindowInsetsType.SafeDrawing -> WindowInsets(systemBars = safeDrawing())
        WindowInsetsType.SafeGestures -> WindowInsets(systemBars = safeGestures())
        WindowInsetsType.SafeContent -> WindowInsets(systemBars = safeContent())
    }

    /** Removes the category selected by [type]. */
    fun exclude(type: WindowInsetsType): WindowInsets = when (type) {
        WindowInsetsType.SystemBars -> copy(systemBars = InsetsPx.Zero)
        WindowInsetsType.StatusBars -> copy(statusBars = InsetsPx.Zero)
        WindowInsetsType.NavigationBars -> copy(navigationBars = InsetsPx.Zero)
        WindowInsetsType.CaptionBar -> copy(captionBar = InsetsPx.Zero)
        WindowInsetsType.Ime -> copy(ime = InsetsPx.Zero)
        WindowInsetsType.DisplayCutout -> copy(displayCutout = InsetsPx.Zero)
        WindowInsetsType.SafeDrawing -> copy(
            systemBars = InsetsPx.Zero,
            statusBars = InsetsPx.Zero,
            navigationBars = InsetsPx.Zero,
            captionBar = InsetsPx.Zero,
            ime = InsetsPx.Zero,
            displayCutout = InsetsPx.Zero,
        )
        WindowInsetsType.SafeGestures -> copy(
            systemBars = InsetsPx.Zero,
            statusBars = InsetsPx.Zero,
            navigationBars = InsetsPx.Zero,
            captionBar = InsetsPx.Zero,
            displayCutout = InsetsPx.Zero,
        )
        WindowInsetsType.SafeContent -> WindowInsets()
    }

    /** Keeps only the sides selected by [sides]. */
    fun only(sides: WindowInsetsSides): WindowInsets {
        val aggregate = asInsetsPx()
        val mask = sides.mask
        val result = InsetsPx(
            left = if ((mask and 1) != 0) aggregate.left else 0f,
            top = if ((mask and 2) != 0) aggregate.top else 0f,
            right = if ((mask and 4) != 0) aggregate.right else 0f,
            bottom = if ((mask and 8) != 0) aggregate.bottom else 0f,
        )
        return WindowInsets(systemBars = result)
    }

    /** Subtracts [other] per side from this value. */
    fun exclude(other: WindowInsets): WindowInsets {
        val base = asInsetsPx()
        val remove = other.asInsetsPx()
        return WindowInsets(
            systemBars = InsetsPx(
                left = (base.left - remove.left).coerceAtLeast(0f),
                top = (base.top - remove.top).coerceAtLeast(0f),
                right = (base.right - remove.right).coerceAtLeast(0f),
                bottom = (base.bottom - remove.bottom).coerceAtLeast(0f),
            ),
        )
    }

    internal fun resolve(platform: WindowInsets): InsetsPx = when (kind) {
        null -> asInsetsPx()
        WindowInsetsType.SystemBars -> maxOf(
            maxOf(platform.systemBars, platform.statusBars),
            maxOf(platform.navigationBars, platform.captionBar),
        )
        WindowInsetsType.StatusBars -> platform.statusBars
        WindowInsetsType.NavigationBars -> platform.navigationBars
        WindowInsetsType.CaptionBar -> platform.captionBar
        WindowInsetsType.Ime -> platform.ime
        WindowInsetsType.DisplayCutout -> platform.displayCutout
        WindowInsetsType.SafeDrawing -> platform.safeDrawing()
        WindowInsetsType.SafeGestures -> platform.safeGestures()
        WindowInsetsType.SafeContent -> platform.safeContent()
    }

    companion object {
        /** No insets. */
        val None: WindowInsets = WindowInsets()

        /** An alias for [None]. */
        val Zero: WindowInsets get() = None

        private fun descriptor(type: WindowInsetsType): WindowInsets =
            WindowInsets().also { it.kind = type }

        internal fun of(type: WindowInsetsType): WindowInsets = descriptor(type)

        val systemBars: WindowInsets get() = descriptor(WindowInsetsType.SystemBars)
        val statusBars: WindowInsets get() = descriptor(WindowInsetsType.StatusBars)
        val navigationBars: WindowInsets get() = descriptor(WindowInsetsType.NavigationBars)
        val captionBar: WindowInsets get() = descriptor(WindowInsetsType.CaptionBar)
        val ime: WindowInsets get() = descriptor(WindowInsetsType.Ime)
        val displayCutout: WindowInsets get() = descriptor(WindowInsetsType.DisplayCutout)
        val safeDrawing: WindowInsets get() = descriptor(WindowInsetsType.SafeDrawing)
        val safeGestures: WindowInsets get() = descriptor(WindowInsetsType.SafeGestures)
        val safeContent: WindowInsets get() = descriptor(WindowInsetsType.SafeContent)
    }
}

private fun maxOf(a: InsetsPx, b: InsetsPx): InsetsPx = InsetsPx(
    maxOf(a.left, b.left),
    maxOf(a.top, b.top),
    maxOf(a.right, b.right),
    maxOf(a.bottom, b.bottom),
)

private fun add(a: InsetsPx, b: InsetsPx): InsetsPx = InsetsPx(
    a.left + b.left,
    a.top + b.top,
    a.right + b.right,
    a.bottom + b.bottom,
)

private fun subtract(a: InsetsPx, b: InsetsPx): InsetsPx = InsetsPx(
    (a.left - b.left).coerceAtLeast(0f),
    (a.top - b.top).coerceAtLeast(0f),
    (a.right - b.right).coerceAtLeast(0f),
    (a.bottom - b.bottom).coerceAtLeast(0f),
)

/** The window insets most recently published by the platform host. */
val LocalWindowInsets = staticCompositionLocalOf { WindowInsets() }

/** The current surface size in physical pixels, updated before each recomposition. */
val LocalWindowSize = staticCompositionLocalOf { IntSize.Zero }

/** Focus and visibility information about the host window. */
data class WindowInfo(
    val isWindowFocused: Boolean = true,
    val containerSize: IntSize = IntSize.Zero,
    val isImeVisible: Boolean = false,
)

/** The current host window information. */
val LocalWindowInfo = compositionLocalOf { WindowInfo() }

private object WindowInsetsConsumption {

    var current: InsetsPx = InsetsPx.Zero

    fun <T> withConsumed(insets: InsetsPx, block: () -> T): T {
        val previous = current
        current = maxOf(previous, insets)
        return try {
            block()
        } finally {
            current = previous
        }
    }
}

private fun consumedAdjusted(insets: InsetsPx): InsetsPx = subtract(insets, WindowInsetsConsumption.current)

/** Adds padding for resolved window insets and consumes them for descendants. */
internal data class WindowInsetsPaddingElement(
    private val insets: InsetsPx,
) : LayoutModifier {

    private fun horizontalPadding(): Int {
        val applied = consumedAdjusted(insets)
        return applied.left.roundToIntCompat() + applied.right.roundToIntCompat()
    }

    private fun verticalPadding(): Int {
        val applied = consumedAdjusted(insets)
        return applied.top.roundToIntCompat() + applied.bottom.roundToIntCompat()
    }

    private fun innerHeight(height: Int): Int =
        if (height == Constraints.Infinity) height else (height - verticalPadding()).coerceAtLeast(0)

    private fun innerWidth(width: Int): Int =
        if (width == Constraints.Infinity) width else (width - horizontalPadding()).coerceAtLeast(0)

    override fun measure(scope: MeasureScope, measurable: Measurable, constraints: Constraints): MeasureResult {
        val applied = consumedAdjusted(insets)
        val left = applied.left.roundToIntCompat()
        val top = applied.top.roundToIntCompat()
        val right = applied.right.roundToIntCompat()
        val bottom = applied.bottom.roundToIntCompat()
        val innerConstraints = constraints.shrink(left + right, top + bottom)
        return WindowInsetsConsumption.withConsumed(insets) {
            val placeable = measurable.measure(innerConstraints)
            val width = (placeable.width + left + right).coerceIn(constraints.minWidth, constraints.maxWidth)
            val height = (placeable.height + top + bottom).coerceIn(constraints.minHeight, constraints.maxHeight)
            scope.layout(width, height) { originX, originY ->
                placeable.place(originX + left, originY + top)
            }
        }
    }

    override fun minIntrinsicWidth(scope: MeasureScope, measurable: Measurable, height: Int): Int =
        measurable.minIntrinsicWidth(innerHeight(height)) + horizontalPadding()

    override fun maxIntrinsicWidth(scope: MeasureScope, measurable: Measurable, height: Int): Int =
        measurable.maxIntrinsicWidth(innerHeight(height)) + horizontalPadding()

    override fun minIntrinsicHeight(scope: MeasureScope, measurable: Measurable, width: Int): Int =
        measurable.minIntrinsicHeight(innerWidth(width)) + verticalPadding()

    override fun maxIntrinsicHeight(scope: MeasureScope, measurable: Measurable, width: Int): Int =
        measurable.maxIntrinsicHeight(innerWidth(width)) + verticalPadding()
}

/** Marks insets as consumed without adding padding. */
internal data class ConsumeWindowInsetsElement(
    private val insets: InsetsPx,
) : LayoutModifier {

    override fun measure(scope: MeasureScope, measurable: Measurable, constraints: Constraints): MeasureResult =
        WindowInsetsConsumption.withConsumed(insets) {
            val placeable = measurable.measure(constraints)
            scope.layout(placeable.width, placeable.height, placeable::place)
        }
}

@Composable
private fun resolvedWindowInsets(insets: WindowInsets): InsetsPx =
    insets.resolve(LocalWindowInsets.current)

/** Adds padding for the given window [insets], resolving descriptors against [LocalWindowInsets]. */
@Composable
fun Modifier.windowInsetsPadding(insets: WindowInsets): Modifier {
    val resolved = resolvedWindowInsets(insets)
    if (resolved == InsetsPx.Zero) return this
    return then(WindowInsetsPaddingElement(resolved))
}

/** Adds padding for the software keyboard. */
@Composable
fun Modifier.imePadding(): Modifier = windowInsetsPadding(WindowInsets.ime)

/** Adds padding for system bars. */
@Composable
fun Modifier.systemBarsPadding(): Modifier = windowInsetsPadding(WindowInsets.systemBars)

/** Adds padding for status bars. */
@Composable
fun Modifier.statusBarsPadding(): Modifier = windowInsetsPadding(WindowInsets.statusBars)

/** Adds padding for navigation bars. */
@Composable
fun Modifier.navigationBarsPadding(): Modifier = windowInsetsPadding(WindowInsets.navigationBars)

/** Adds padding for the caption bar. */
@Composable
fun Modifier.captionBarPadding(): Modifier = windowInsetsPadding(WindowInsets.captionBar)

/** Adds padding for the display cutout. */
@Composable
fun Modifier.displayCutoutPadding(): Modifier = windowInsetsPadding(WindowInsets.displayCutout)

/** Adds padding for the drawing-safe area. */
@Composable
fun Modifier.safeDrawingPadding(): Modifier = windowInsetsPadding(WindowInsets.safeDrawing)

/** Adds padding for the gesture-safe area. */
@Composable
fun Modifier.safeGesturesPadding(): Modifier = windowInsetsPadding(WindowInsets.safeGestures)

/** Adds padding for the content-safe area. */
@Composable
fun Modifier.safeContentPadding(): Modifier = windowInsetsPadding(WindowInsets.safeContent)

/** Consumes [insets] so nested padding modifiers do not apply them again. */
@Composable
fun Modifier.consumeWindowInsets(insets: WindowInsets): Modifier {
    val resolved = resolvedWindowInsets(insets)
    if (resolved == InsetsPx.Zero) return this
    return then(ConsumeWindowInsetsElement(resolved))
}

/** Applies padding for the union of the current window insets and [insets]. */
@Composable
fun Modifier.union(insets: WindowInsets): Modifier {
    val platform = LocalWindowInsets.current
    val combined = maxOf(platform.asInsetsPx(), resolvedWindowInsets(insets))
    if (combined == InsetsPx.Zero) return this
    return then(WindowInsetsPaddingElement(combined))
}

/** Applies padding for only the selected current window inset [type]. */
@Composable
fun Modifier.only(type: WindowInsetsType): Modifier =
    windowInsetsPadding(WindowInsets.of(type))

/** Applies padding for the current window insets with [insets] removed. */
@Composable
fun Modifier.exclude(insets: WindowInsets): Modifier {
    val platform = LocalWindowInsets.current
    val remaining = subtract(platform.asInsetsPx(), resolvedWindowInsets(insets))
    if (remaining == InsetsPx.Zero) return this
    return then(WindowInsetsPaddingElement(remaining))
}

/**
 * Moves a bottom-anchored component just above the software keyboard.
 *
 * This is a local composer policy; it never changes the root constraints or
 * translates the whole screen. Screens with a bottom navigation bar should
 * hide that bar while the IME is visible (the keyboard covers it anyway) and
 * apply this modifier to the composer only.
 */
@Composable
fun Modifier.imeAnchored(): Modifier {
    val bottom = LocalWindowInsets.current.ime.bottom
    if (bottom <= 0f) return this
    val density = LocalDensity.current
    return offset(y = with(density) { (-bottom).toDp() })
}
