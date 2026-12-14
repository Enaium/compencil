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

package cn.enaium.compencil.animation

import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.ui.Modifier

/** Receiver passed to the content of [AnimatedContent]. */
class AnimatedContentScope

/** Describes how outgoing and incoming content enter and exit an [AnimatedContent]. */
data class ContentTransform(
    val enter: EnterTransition,
    val exit: ExitTransition,
)

fun EnterTransition.togetherWith(exit: ExitTransition): ContentTransform = ContentTransform(this, exit)

/** Receiver used by [AnimatedContent]'s transition specification. */
class AnimatedContentTransitionScope<S>(
    val initialState: S,
    val targetState: S,
)

/** Cross-fades between content for successive target states. */
@Composable
fun <S> AnimatedContent(
    targetState: S,
    modifier: Modifier = Modifier,
    animationSpec: AnimationSpec = tween(300),
    transitionSpec: (AnimatedContentTransitionScope<S>.() -> ContentTransform)? = null,
    content: @Composable AnimatedContentScope.(S) -> Unit,
) {
    val scope = AnimatedContentScope()
    Crossfade(targetState, modifier, animationSpec) { state -> scope.content(state) }
}

/** Default transform used when an [AnimatedContent] caller requests one. */
object AnimatedContentDefaults {
    val ContentTransform: ContentTransform
        get() = ContentTransform(fadeIn(), fadeOut())
}
