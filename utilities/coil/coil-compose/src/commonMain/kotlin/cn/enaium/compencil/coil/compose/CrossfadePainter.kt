/*
 * Copyright © 2026 Coil Contributors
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

package cn.enaium.compencil.coil.compose

import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.Size
import cn.enaium.compencil.graphics.ColorFilter
import cn.enaium.compencil.graphics.FilterQuality
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.ui.ContentScale
import cn.enaium.compencil.ui.DrawScope
import cn.enaium.compencil.ui.Painter
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/** A [Painter] that crossfades from [start] to [end]. */
class CrossfadePainter(
    start: Painter?,
    val end: Painter?,
    val contentScale: ContentScale = ContentScale.Fit,
    val duration: Duration = 200.milliseconds,
    val timeSource: TimeSource = TimeSource.Monotonic,
    val fadeStart: Boolean = true,
    val preferExactIntrinsicSize: Boolean = false,
    val preferEndFirstIntrinsicSize: Boolean = false,
    val maxSize: Size = Size(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
) : Painter() {

    private val initialStart: Painter? = start
    var start: Painter? = start
        private set

    private var startTime: TimeMark? = null
    private var isDone = false
    private var maxAlpha: Float = 1f
    private var colorFilter: ColorFilter? = null
    private var cachedIntrinsicSize: Size? = null
    private val invalidationTick = mutableStateOf(0)

    override fun intrinsicSize(density: Density): Size {
        cachedIntrinsicSize?.let { return it }
        val startSize = (start ?: initialStart)?.intrinsicSize(density) ?: Size.Zero
        val endSize = end?.intrinsicSize(density) ?: Size.Zero
        val startSpecified = startSize.width > 0f && startSize.height > 0f
        val endSpecified = endSize.width > 0f && endSize.height > 0f
        val computed = when {
            preferEndFirstIntrinsicSize && endSpecified -> endSize
            preferEndFirstIntrinsicSize && startSpecified -> startSize
            startSpecified && endSpecified -> Size(
                maxOf(startSize.width, endSize.width),
                maxOf(startSize.height, endSize.height),
            )
            preferExactIntrinsicSize && startSpecified -> startSize
            preferExactIntrinsicSize && endSpecified -> endSize
            else -> Size.Zero
        }
        cachedIntrinsicSize = computed
        return computed
    }

    override fun draw(
        scope: DrawScope,
        bounds: Rect,
        alpha: Float,
        colorFilter: ColorFilter?,
        filterQuality: FilterQuality,
    ) {
        @Suppress("UNUSED_VARIABLE")
        val tick = invalidationTick.value
        val effectiveColorFilter = colorFilter ?: this.colorFilter
        if (isDone) {
            end?.draw(scope, bounds, maxAlpha * alpha, effectiveColorFilter, filterQuality)
            return
        }
        val now = startTime ?: timeSource.markNow().also { startTime = it }
        val durationMillis = duration.inWholeMilliseconds.toFloat()
        val percent = if (durationMillis <= 0f) {
            1f
        } else {
            now.elapsedNow().inWholeMilliseconds / durationMillis
        }
        val endAlpha = percent.coerceIn(0f, 1f) * maxAlpha * alpha
        val startAlpha = if (fadeStart) maxAlpha * alpha - endAlpha else maxAlpha * alpha
        isDone = percent >= 1f
        start?.draw(scope, bounds, startAlpha, effectiveColorFilter, filterQuality)
        end?.draw(scope, bounds, endAlpha, effectiveColorFilter, filterQuality)
        if (isDone) {
            start = null
        } else {
            invalidationTick.value++
        }
    }

    override fun applyAlpha(alpha: Float): Boolean {
        maxAlpha = alpha
        return true
    }

    override fun applyColorFilter(colorFilter: ColorFilter?): Boolean {
        this.colorFilter = colorFilter
        return true
    }
}
