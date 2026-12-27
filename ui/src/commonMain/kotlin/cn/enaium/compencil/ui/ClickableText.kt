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

import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.graphics.text.AnnotatedString
import cn.enaium.compencil.graphics.text.TextLayoutResult
import cn.enaium.compencil.graphics.text.TextOverflow
import cn.enaium.compencil.graphics.text.TextStyle
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.DisposableEffect
import cn.enaium.compencil.runtime.rememberUpdatedState

/**
 * Draws styled text and invokes [onClick] with the UTF-16 character offset
 * nearest to a tap position.
 */
@Composable
fun ClickableText(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    style: TextStyle = TextStyle(),
    softWrap: Boolean = true,
    overflow: TextOverflow = TextOverflow.Clip,
    maxLines: Int = Int.MAX_VALUE,
    onTextLayout: ((TextLayoutResult) -> Unit)? = null,
    onClick: (Int) -> Unit,
) {
    val engine = LocalTextEngine.current
    val resolvedColor = style.color ?: LocalContentColor.current
    val registrar = LocalSelectionRegistrar.current
    val resolvedStyle = style.copy(maxLines = maxLines, overflow = overflow)
    val node = currentUiScope.obtain("RichText") { RichTextNode(currentUiScope.composition) }
    node.update(
        text,
        resolvedStyle,
        resolvedColor,
        engine,
        softWrap = softWrap,
        minLines = 1,
        onTextLayout = onTextLayout,
        registrar = registrar,
    )
    node.selectionColor = LocalSelectionColors.current.backgroundColor
    val latestOnClick = rememberUpdatedState(onClick)
    node.modifier = modifier.pointerInput(node) {
        detectTapGestures { position ->
            node.textOffsetAt(position)?.let { latestOnClick.value(it) }
        }
    }
    DisposableEffect(node, registrar) {
        onDispose {
            if (node.selectionRegistrar === registrar) {
                (registrar as? SelectionRegistry)?.unregister(node)
            }
        }
    }
}
