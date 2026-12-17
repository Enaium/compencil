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

package cn.enaium.compencil.material3

import cn.enaium.compencil.animation.AnimationSpec
import cn.enaium.compencil.animation.FastOutSlowInEasing
import cn.enaium.compencil.animation.tween
import cn.enaium.compencil.runtime.staticCompositionLocalOf

/**
 * The Material 3 Expressive motion token set.
 *
 * Every token is an [AnimationSpec] so components can pass the selected curve
 * directly to the animation helpers. The default values follow the three
 * Material motion groups: standard, emphasized and quick transitions.
 */
data class MotionScheme(
    val standard: AnimationSpec = tween(300, FastOutSlowInEasing),
    val standardAccelerate: AnimationSpec = tween(250, FastOutSlowInEasing),
    val standardDecelerate: AnimationSpec = tween(250, FastOutSlowInEasing),
    val fast: AnimationSpec = tween(150, FastOutSlowInEasing),
    val slow: AnimationSpec = tween(450, FastOutSlowInEasing),
    val emphasized: AnimationSpec = tween(500, FastOutSlowInEasing),
    val emphasizedAccelerate: AnimationSpec = tween(350, FastOutSlowInEasing),
    val emphasizedDecelerate: AnimationSpec = tween(400, FastOutSlowInEasing),
) {
    companion object {
        /** The default standard Material motion scheme. */
        val Standard: MotionScheme = MotionScheme()
    }
}

/** The motion tokens currently in scope. */
val LocalMotionScheme = staticCompositionLocalOf { MotionScheme() }
