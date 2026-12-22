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

import cn.enaium.compencil.graphics.text.AnnotatedString

/** A text field value pairing text with selection and optional IME composition range. */
data class TextFieldValue(
    val text: String = "",
    val selection: TextRange = TextRange(text.length),
    val composition: TextRange? = null,
) {
    init {
        require(selection.start in 0..text.length && selection.end in 0..text.length) {
            "Selection $selection is outside text of length ${text.length}"
        }
        composition?.let {
            require(it.start in 0..text.length && it.end in 0..text.length) {
                "Composition $it is outside text of length ${text.length}"
            }
        }
    }

    constructor(
        text: AnnotatedString,
        selection: TextRange = TextRange(text.length),
        composition: TextRange? = null,
    ) : this(text.text, selection, composition)

    /** An [AnnotatedString] view of this value's text. */
    val annotatedString: AnnotatedString get() = AnnotatedString(text)

    /** An [AnnotatedString] view of this value's text. */
    fun asAnnotatedString(): AnnotatedString = AnnotatedString(text)
}

/** Maps offsets between original and visually transformed text. */
interface OffsetMapping {

    /** Maps an original-text offset to the transformed text. */
    fun originalToTransformed(offset: Int): Int

    /** Maps a transformed-text offset back to the original text. */
    fun transformedToOriginal(offset: Int): Int

    companion object {
        /** An identity mapping. */
        val Identity: OffsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int = offset
            override fun transformedToOriginal(offset: Int): Int = offset
        }
    }
}

/** The result of applying a [VisualTransformation]: transformed text and its offset mapping. */
data class TransformedText(
    val text: AnnotatedString,
    val offsetMapping: OffsetMapping,
)

/** Transforms the text shown in a text field without changing the stored value. */
fun interface VisualTransformation {

    fun filter(text: AnnotatedString): TransformedText

    companion object {
        /** A transformation that leaves the text unchanged. */
        val None: VisualTransformation = VisualTransformation { text ->
            TransformedText(text, OffsetMapping.Identity)
        }
    }
}

/** Replaces every code point with [mask] while preserving source offsets. */
class PasswordVisualTransformation(
    val mask: Char = '\u2022',
) : VisualTransformation {

    override fun filter(text: AnnotatedString): TransformedText {
        val source = text.text
        val starts = ArrayList<Int>(source.length + 1)
        var index = 0
        while (index < source.length) {
            starts.add(index)
            index = source.nextBoundary(index)
        }
        starts.add(source.length)
        val transformed = AnnotatedString(mask.toString().repeat(starts.size - 1))
        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                val clamped = offset.coerceIn(0, source.length)
                var result = 0
                while (result + 1 < starts.size && starts[result + 1] <= clamped) result++
                return result
            }

            override fun transformedToOriginal(offset: Int): Int =
                starts[offset.coerceIn(0, starts.lastIndex)]
        }
        return TransformedText(transformed, mapping)
    }
}

/** Keyboard type hint forwarded to platform ime implementations. */
enum class KeyboardType {
    Text,
    Ascii,
    Number,
    Phone,
    Uri,
    Email,
    Password,
    NumberPassword,
    Decimal,
}

/** Capitalization hint forwarded to platform ime implementations. */
enum class KeyboardCapitalization {
    None,
    Characters,
    Words,
    Sentences,
}

/** Callbacks for ime actions such as Done, Go, Search and Send. */
class KeyboardActions(
    val onDone: (() -> Unit)? = null,
    val onGo: (() -> Unit)? = null,
    val onNext: (() -> Unit)? = null,
    val onPrevious: (() -> Unit)? = null,
    val onSearch: (() -> Unit)? = null,
    val onSend: (() -> Unit)? = null,
) {
    companion object {
        /** No-op keyboard actions. */
        val Default: KeyboardActions = KeyboardActions()
    }
}

internal fun mapDisplayEditToOriginal(
    original: String,
    oldDisplay: String,
    proposedDisplay: String,
    mapping: OffsetMapping,
): String {
    if (oldDisplay == proposedDisplay) return original
    var prefix = 0
    val common = minOf(oldDisplay.length, proposedDisplay.length)
    while (prefix < common && oldDisplay[prefix] == proposedDisplay[prefix]) prefix++
    var suffix = 0
    while (suffix < common - prefix &&
        oldDisplay[oldDisplay.length - 1 - suffix] == proposedDisplay[proposedDisplay.length - 1 - suffix]
    ) suffix++
    val oldEnd = oldDisplay.length - suffix
    val newEnd = proposedDisplay.length - suffix
    val inserted = proposedDisplay.substring(prefix, newEnd)
    val rawStart = mapping.transformedToOriginal(prefix).coerceIn(0, original.length)
    val rawEnd = mapping.transformedToOriginal(oldEnd).coerceIn(rawStart, original.length)
    return original.replaceRange(rawStart, rawEnd, inserted)
}

internal fun KeyboardActions.forAction(action: ImeAction): (() -> Unit)? = when (action) {
    ImeAction.Go -> onGo
    ImeAction.Search -> onSearch
    ImeAction.Send -> onSend
    ImeAction.Done -> onDone
    ImeAction.Next -> onNext
    ImeAction.Previous -> onPrevious
    ImeAction.Default, ImeAction.None -> null
}
