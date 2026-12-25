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
import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.text.TextLayoutResult
import cn.enaium.compencil.graphics.text.TextStyle
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.Saver
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.runtime.rememberSaveable

/** A mutable text buffer used by [InputTransformation] and [OutputTransformation]. */
class TextFieldBuffer internal constructor(
    text: String,
    selection: TextRange,
    originalText: String = text,
    initialMapping: IntArray? = null,
) {
    private var value = text
    private val original = originalText
    private val originalMapping = initialMapping ?: IntArray(text.length + 1) { it }
    private var mapping = originalMapping.copyOf()
    var selection: TextRange = selection.inText(text)

    val length: Int get() = value.length

    fun asCharSequence(): CharSequence = value

    fun originalValue(): CharSequence = original

    fun insert(index: Int, text: String) {
        replace(index, 0, text)
    }

    fun append(text: String) = insert(value.length, text)

    fun delete(start: Int, end: Int) {
        replace(start, end - start, "")
    }

    fun replace(start: Int, length: Int, replacement: String) {
        val from = start.coerceIn(0, value.length)
        val to = (from + length).coerceIn(from, value.length)
        val newValue = value.replaceRange(from, to, replacement)
        val oldMapping = mapping
        val rawFrom = oldMapping[from]
        val newMapping = IntArray(newValue.length + 1)
        for (i in 0..from) newMapping[i] = oldMapping[i]
        for (i in 0..replacement.length) newMapping[from + i] = rawFrom
        var oldIndex = to
        var newIndex = from + replacement.length
        while (oldIndex <= value.length) {
            newMapping[newIndex++] = oldMapping[oldIndex++]
        }
        value = newValue
        mapping = newMapping
        selection = TextRange((from + replacement.length).coerceIn(0, value.length))
    }

    fun replaceAll(replacement: String) {
        value = replacement
        mapping = IntArray(replacement.length + 1) { it }
        selection = TextRange(replacement.length)
    }

    fun revertAllChanges() {
        value = original
        mapping = originalMapping.copyOf()
        selection = TextRange(original.length)
    }

    fun placeCursorAtEnd() {
        selection = TextRange(value.length)
    }

    fun placeCursorAfterCharAt(index: Int) {
        selection = TextRange((index + 1).coerceIn(0, value.length))
    }

    fun selectAll() {
        selection = TextRange(0, value.length)
    }

    internal fun commitText(): String = value

    internal fun rawBoundary(displayOffset: Int): Int =
        mapping[displayOffset.coerceIn(0, mapping.lastIndex)]

    /**
     * Maps a raw-text offset to the first display offset that refers to it.
     * The output mapping is monotonic, so the first matching boundary is the
     * caret position before any synthetic formatting characters appended at
     * the same raw offset.
     */
    internal fun displayBoundary(rawOffset: Int): Int {
        val target = rawOffset.coerceAtLeast(0)
        val index = mapping.indexOfFirst { it >= target }
        return if (index < 0) mapping.lastIndex else index
    }

    internal fun displayToRawMapping(): IntArray = mapping.copyOf()
}

/** Transformation applied to user input before it reaches a [TextFieldState]. */
fun interface InputTransformation {
    fun TextFieldBuffer.transformInput()

    companion object : InputTransformation {
        override fun TextFieldBuffer.transformInput() = Unit
    }
}

fun InputTransformation.then(next: InputTransformation): InputTransformation = InputTransformation {
    val buffer: TextFieldBuffer = this
    with(this@then) { buffer.transformInput() }
    with(next) { buffer.transformInput() }
}

fun InputTransformation.maxLengthTrim(maxLength: Int): InputTransformation {
    require(maxLength >= 0)
    return InputTransformation { if (length > maxLength) delete(maxLength, length) }
}

fun InputTransformation.maxLengthReject(maxLength: Int): InputTransformation {
    require(maxLength >= 0)
    return InputTransformation {
        if (length > maxLength) revertAllChanges()
    }
}

fun InputTransformation.byValue(transformation: (current: CharSequence, proposed: CharSequence) -> CharSequence): InputTransformation =
    InputTransformation {
        val current = originalValue()
        val proposed = asCharSequence()
        val result = transformation(current, proposed).toString()
        replaceAll(result)
    }

fun InputTransformation.allCaps(): InputTransformation = byValue { _, proposed -> proposed.toString().uppercase() }

/** Transformation applied to the text after it leaves [TextFieldState]. */
fun interface OutputTransformation {
    fun TextFieldBuffer.transformOutput()
}

/** Describes whether a text field is single-line or constrained multi-line. */
sealed class TextFieldLineLimits {
    data object SingleLine : TextFieldLineLimits()
    data class MultiLine(val minHeight: Dp = 0.dp, val maxHeight: Dp = Dp(Float.POSITIVE_INFINITY)) : TextFieldLineLimits()
}

val TextFieldLineLimits.isSingleLine: Boolean get() = this is TextFieldLineLimits.SingleLine

/** Handles an IME action without exposing platform keyboard internals. */
fun interface KeyboardActionHandler {
    fun onKeyboardAction()
}

data class KeyboardOptions(
    val imeAction: ImeAction = ImeAction.Default,
    val keyboardType: KeyboardType = KeyboardType.Text,
    val autoCorrect: Boolean = true,
    val capitalization: KeyboardCapitalization = KeyboardCapitalization.None,
    val autoCorrectEnabled: Boolean? = null,
)

enum class ImeAction { Default, None, Go, Search, Send, Done, Next, Previous }

/** Undo and redo history for a [TextFieldState]. */
class UndoState internal constructor(private val state: TextFieldState) {
    private val undo = ArrayList<Pair<String, TextRange>>()
    private val redo = ArrayList<Pair<String, TextRange>>()

    val canUndo: Boolean get() = undo.isNotEmpty()
    val canRedo: Boolean get() = redo.isNotEmpty()

    internal fun record(text: String, selection: TextRange) {
        undo.add(text to selection)
        redo.clear()
    }

    fun undo() {
        if (undo.isEmpty()) return
        val current = state.text to state.selection
        val (text, selection) = undo.removeAt(undo.lastIndex)
        redo.add(current)
        state.restore(text, selection)
    }

    fun redo() {
        if (redo.isEmpty()) return
        val current = state.text to state.selection
        val (text, selection) = redo.removeAt(redo.lastIndex)
        undo.add(current)
        state.restore(text, selection)
    }
}

/** State-based text field model introduced by the Compose 1.13 text API. */
class TextFieldState(
    initialText: String = "",
    initialSelection: TextRange = TextRange(initialText.length),
    private val onTextChanged: ((CharSequence) -> Unit)? = null,
) {
    var text by mutableStateOf(initialText)
        private set

    var selection by mutableStateOf(initialSelection.inText(initialText))
        private set

    var composition by mutableStateOf<TextRange?>(null)
        private set

    internal fun updateComposition(range: TextRange?) {
        composition = range
    }

    val undoState: UndoState = UndoState(this)

    fun edit(block: TextFieldBuffer.() -> Unit) {
        val buffer = TextFieldBuffer(text, selection)
        block(buffer)
        commit(buffer)
    }

    private fun commit(buffer: TextFieldBuffer) {
        val next = buffer.commitText()
        val nextSelection = buffer.selection.inText(next)
        if (next != text) {
            undoState.record(text, selection)
            text = next
            onTextChanged?.invoke(next)
        }
        selection = nextSelection
    }

    internal fun restore(text: String, selection: TextRange) {
        this.text = text
        this.selection = selection.inText(text)
        onTextChanged?.invoke(text)
    }

    fun setTextAndPlaceCursorAtEnd(text: String) {
        edit { replace(0, length, text); placeCursorAtEnd() }
    }

    fun setTextAndSelectAll(text: String) {
        edit { replace(0, length, text); selectAll() }
    }

    fun clearText() = edit { delete(0, length); placeCursorAtEnd() }

    fun toTextFieldBuffer(): TextFieldBuffer = TextFieldBuffer(text, selection)

    override fun toString(): String = "TextFieldState(text=$text, selection=$selection)"

    companion object {
        val Saver: Saver<TextFieldState, Any> = Saver(
            save = { listOf(it.text, it.selection.start, it.selection.end) },
            restore = { saved ->
                val values = saved as List<*>
                TextFieldState(
                    values[0] as String,
                    TextRange((values[1] as Number).toInt(), (values[2] as Number).toInt()),
                )
            },
        )

        fun Saver(onTextChanged: (CharSequence) -> Unit): Saver<TextFieldState, Any> = Saver(
            save = { listOf(it.text, it.selection.start, it.selection.end) },
            restore = { saved ->
                val values = saved as List<*>
                TextFieldState(
                    values[0] as String,
                    TextRange((values[1] as Number).toInt(), (values[2] as Number).toInt()),
                    onTextChanged,
                )
            },
        )
    }
}

@Composable
fun rememberTextFieldState(
    initialText: String = "",
    initialSelection: TextRange = TextRange(initialText.length),
): TextFieldState = rememberSaveable(saver = TextFieldState.Saver) {
    TextFieldState(initialText, initialSelection)
}

/**
 * State-based BasicTextField overload. The existing text node supplies layout,
 * IME composition and selection; the state is the source of truth for commits.
 */
@Composable
fun BasicTextField(
    state: TextFieldState,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    textStyle: TextStyle = LocalTextStyle.current,
    lineLimits: TextFieldLineLimits = TextFieldLineLimits.SingleLine,
    inputTransformation: InputTransformation? = null,
    outputTransformation: OutputTransformation? = null,
    interactionSource: MutableInteractionSource? = null,
    cursorColor: Color? = null,
    textColor: Color? = null,
    placeholder: String? = null,
    keyboardActionHandler: KeyboardActionHandler? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions(),
    readOnly: Boolean = false,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    onTextLayout: ((TextLayoutResult) -> Unit)? = null,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    decorationBox: @Composable (innerTextField: @Composable () -> Unit) -> Unit = { it() },
) {
    if (outputTransformation == null && keyboardActionHandler == null) {
        val limits = lineLimits
        SyncedStateTextField(
            state = state,
            modifier = when (limits) {
                is TextFieldLineLimits.MultiLine -> modifier.heightIn(limits.minHeight, limits.maxHeight)
                TextFieldLineLimits.SingleLine -> modifier
            },
            enabled = enabled,
            textStyle = textStyle,
            singleLine = limits.isSingleLine,
            inputTransformation = inputTransformation,
            interactionSource = interactionSource,
            cursorColor = cursorColor,
            textColor = textColor,
            placeholder = placeholder,
            readOnly = readOnly,
            visualTransformation = visualTransformation,
            onTextLayout = onTextLayout,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            decorationBox = decorationBox,
        )
        return
    }
    val outputBuffer = if (outputTransformation == null) null else {
        val buffer = TextFieldBuffer(state.text, state.selection)
        with(outputTransformation) { buffer.transformOutput() }
        buffer
    }
    val suppressedText = remember { mutableStateOf<String?>(null) }
    val suppressedSelection = remember { mutableStateOf<TextRange?>(null) }
    val suppressSelection =
        suppressedText.value == state.text && suppressedSelection.value == state.selection
    val displaySelection = when {
        suppressSelection -> null
        outputBuffer == null -> state.selection
        else -> TextRange(
            outputBuffer.displayBoundary(state.selection.start),
            outputBuffer.displayBoundary(state.selection.end),
        )
    }
    val displayText = outputBuffer?.asCharSequence()?.toString() ?: state.text
    BasicTextField(
        value = displayText,
        onValueChange = { proposed ->
            val rawProposed: String
            val rawCaret: Int
            if (outputBuffer == null) {
                rawProposed = proposed
                val span = editSpan(state.text, proposed)
                rawCaret = span.start + span.insertedLength
            } else {
                val mapping = outputBuffer.displayToRawMapping()
                val old = displayText
                var prefix = 0
                val common = minOf(old.length, proposed.length)
                while (prefix < common && old[prefix] == proposed[prefix]) prefix++
                var suffix = 0
                while (suffix < common - prefix && old[old.length - 1 - suffix] == proposed[proposed.length - 1 - suffix]) suffix++
                val oldEnd = old.length - suffix
                val newEnd = proposed.length - suffix
                val inserted = proposed.substring(prefix, newEnd)
                val rawStart = outputBuffer.rawBoundary(prefix)
                val rawEnd = outputBuffer.rawBoundary(oldEnd)
                rawProposed = state.text.replaceRange(rawStart.coerceIn(0, state.text.length), rawEnd.coerceIn(0, state.text.length), inserted)
                rawCaret = rawStart + inserted.length
            }
            val buffer = TextFieldBuffer(rawProposed, TextRange(rawCaret), state.text)
            if (inputTransformation != null) with(inputTransformation) { buffer.transformInput() }
            state.edit {
                replace(0, length, buffer.asCharSequence().toString())
                selection = TextRange(
                    buffer.selection.start.coerceIn(0, length),
                    buffer.selection.end.coerceIn(0, length),
                )
            }
            suppressedText.value = state.text
            suppressedSelection.value = state.selection
        },
        modifier = when (val limits = lineLimits) {
            is TextFieldLineLimits.MultiLine -> modifier.heightIn(limits.minHeight, limits.maxHeight)
            TextFieldLineLimits.SingleLine -> modifier
        },
        enabled = enabled,
        textStyle = textStyle,
        singleLine = lineLimits.isSingleLine,
        interactionSource = interactionSource,
        cursorColor = cursorColor,
        textColor = textColor,
        placeholder = placeholder,
        selection = displaySelection,
        keyboardActionHandler = keyboardActionHandler?.let { handler -> { handler.onKeyboardAction() } },
        readOnly = readOnly,
        visualTransformation = visualTransformation,
        onTextLayout = onTextLayout,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        decorationBox = decorationBox,
    )
}


@Composable
private fun SyncedStateTextField(
    state: TextFieldState,
    modifier: Modifier,
    enabled: Boolean,
    textStyle: TextStyle,
    singleLine: Boolean,
    inputTransformation: InputTransformation?,
    interactionSource: MutableInteractionSource?,
    cursorColor: Color?,
    textColor: Color?,
    placeholder: String?,
    readOnly: Boolean,
    visualTransformation: VisualTransformation,
    onTextLayout: ((TextLayoutResult) -> Unit)?,
    keyboardOptions: KeyboardOptions,
    keyboardActions: KeyboardActions,
    decorationBox: @Composable (innerTextField: @Composable () -> Unit) -> Unit,
) {
    val text = state.text
    val value = TextFieldValue(
        text = text,
        selection = TextRange(
            state.selection.start.coerceIn(0, text.length),
            state.selection.end.coerceIn(0, text.length),
        ),
        composition = state.composition?.let { range ->
            TextRange(
                range.start.coerceIn(0, text.length),
                range.end.coerceIn(0, text.length),
            )
        },
    )
    BasicTextField(
        value = value,
        onValueChange = { updated ->
            val nextText = updated.text
            val nextSelection = TextRange(
                updated.selection.start.coerceIn(0, nextText.length),
                updated.selection.end.coerceIn(0, nextText.length),
            )
            val nextComposition = updated.composition?.let { range ->
                TextRange(
                    range.start.coerceIn(0, nextText.length),
                    range.end.coerceIn(0, nextText.length),
                )
            }
            if (nextText != state.text) {
                val buffer = TextFieldBuffer(nextText, nextSelection, state.text)
                if (inputTransformation != null) with(inputTransformation) { buffer.transformInput() }
                state.edit {
                    replace(0, length, buffer.asCharSequence().toString())
                    selection = TextRange(
                        buffer.selection.start.coerceIn(0, length),
                        buffer.selection.end.coerceIn(0, length),
                    )
                }
                val length = state.text.length
                state.updateComposition(
                    nextComposition?.let { range ->
                        TextRange(range.start.coerceIn(0, length), range.end.coerceIn(0, length))
                    },
                )
            } else {
                if (nextSelection != state.selection) {
                    state.edit { selection = nextSelection }
                }
                state.updateComposition(nextComposition)
            }
        },
        modifier = modifier,
        enabled = enabled,
        textStyle = textStyle,
        singleLine = singleLine,
        interactionSource = interactionSource,
        cursorColor = cursorColor,
        textColor = textColor,
        placeholder = placeholder,
        readOnly = readOnly,
        visualTransformation = visualTransformation,
        onTextLayout = onTextLayout,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        minLines = 1,
        maxLines = if (singleLine) 1 else Int.MAX_VALUE,
        decorationBox = decorationBox,
    )
}

private data class EditSpan(val start: Int, val insertedLength: Int)

private fun editSpan(old: String, new: String): EditSpan {
    var prefix = 0
    val common = minOf(old.length, new.length)
    while (prefix < common && old[prefix] == new[prefix]) prefix++
    var suffix = 0
    while (suffix < common - prefix && old[old.length - 1 - suffix] == new[new.length - 1 - suffix]) suffix++
    return EditSpan(prefix, new.length - prefix - suffix)
}
