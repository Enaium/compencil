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

package cn.enaium.compencil.platform.web

import cn.enaium.compencil.graphics.text.AnnotatedString
import cn.enaium.compencil.ui.ClipboardManager

/**
 * Browser clipboard bridge. Writes go to the system clipboard when the browser
 * clipboard API is available, with an `execCommand("copy")` fallback. The
 * synchronous read path mirrors the last value written in this page because
 * `navigator.clipboard.readText()` is asynchronous; native focused text areas
 * handle system paste directly.
 */
internal class WebClipboardManager : ClipboardManager {
    private var cached: AnnotatedString? = null

    override fun getText(): AnnotatedString? = cached

    override fun setText(annotatedString: AnnotatedString) {
        cached = annotatedString
        writeSystemClipboard(annotatedString.text)
    }
}
private fun writeSystemClipboard(text: String) {
    js(
        """(function () {
            try {
                if (navigator.clipboard && navigator.clipboard.writeText) {
                    navigator.clipboard.writeText(text).catch(function () {});
                    return;
                }
                var area = document.createElement('textarea');
                area.value = text;
                area.style.position = 'fixed';
                area.style.opacity = '0';
                document.body.appendChild(area);
                area.select();
                document.execCommand('copy');
                document.body.removeChild(area);
            } catch (ignored) {}
        })()""",
    )
}
