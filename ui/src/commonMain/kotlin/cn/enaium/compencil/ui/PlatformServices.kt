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

import cn.enaium.compencil.runtime.staticCompositionLocalOf

/** Opens external URIs for link annotations and application actions. */
fun interface UriHandler {
    fun openUri(uri: String)
}

/** Default handler used on hosts that cannot open external URIs. */
object NoOpUriHandler : UriHandler {
    override fun openUri(uri: String) = Unit
}

/** The URI handler available to links and platform-aware components. */
val LocalUriHandler = staticCompositionLocalOf<UriHandler> { NoOpUriHandler }

/** Standard platform haptic feedback events. */
enum class HapticFeedbackType {
    LongPress,
    TextHandleMove,
    Confirm,
    Reject,
    GestureEnd,
    GestureThresholdActivate,
    SegmentTick,
    ToggleOn,
    ToggleOff,
    VirtualKey,
    ContextClick,
    KeyboardTap,
}

/** Performs platform haptic feedback for user interactions. */
interface HapticFeedback {
    fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType)
}

/** Default feedback implementation for hosts without haptics. */
object NoOpHapticFeedback : HapticFeedback {
    override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) = Unit
}

/** The haptic feedback service available to components. */
val LocalHapticFeedback = staticCompositionLocalOf<HapticFeedback> { NoOpHapticFeedback }

/** The platform gesture timing configuration visible to composition. */
val LocalViewConfiguration = staticCompositionLocalOf<ViewConfiguration> { ViewConfiguration.Default }
