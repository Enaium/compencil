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
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

package cn.enaium.compencil.samples.webview

import android.webkit.WebView
import android.webkit.WebViewClient
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.RectangleShape
import cn.enaium.compencil.material3.Button
import cn.enaium.compencil.material3.MaterialTheme
import cn.enaium.compencil.material3.OutlinedTextField
import cn.enaium.compencil.material3.Surface
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.ui.AndroidView
import cn.enaium.compencil.ui.CenterVertically
import cn.enaium.compencil.ui.Column
import cn.enaium.compencil.ui.HorizontalArrangement
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.Row
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.VerticalArrangement
import cn.enaium.compencil.ui.fillMaxSize
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.padding

@Composable
fun WebViewExample() {
    val url = remember { mutableStateOf("https://example.com") }
    val requestedUrl = remember { mutableStateOf("https://example.com") }

    MaterialTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = RectangleShape,
            color = MaterialTheme.colorScheme.background,
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = VerticalArrangement.spacedBy(12.dp),
            ) {
                Text(
                    "AndroidView + WebView",
                    style = MaterialTheme.typography.titleLarge,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = HorizontalArrangement.spacedBy(8.dp),
                    verticalAlignment = CenterVertically,
                ) {
                    OutlinedTextField(
                        value = url.value,
                        onValueChange = { url.value = it },
                        modifier = Modifier.weight(1f),
                        label = "URL",
                        singleLine = true,
                    )
                    Button(onClick = {
                        requestedUrl.value = url.value.trim().ifEmpty { "about:blank" }
                    }) {
                        Text("Load")
                    }
                }
                EmbeddedWebView(
                    url = requestedUrl.value,
                    modifier = Modifier.fillMaxWidth().weight(1f),
                )
                Text(
                    "The native WebView is hosted above the Compencil surface and updated in place.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * Minimal [AndroidView] wrapper around a platform [WebView].
 *
 * The URL is only loaded when it changes, so recompositions that only touch
 * surrounding Compencil UI do not reload the page. [WebView.destroy] runs from
 * [AndroidView]'s release callback when the view leaves the composition or the
 * Activity is destroyed.
 */
@Composable
fun EmbeddedWebView(
    url: String,
    modifier: Modifier = Modifier,
) {
    AndroidView(
        factory = { context ->
            WebView(context).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                webViewClient = WebViewClient()
                tag = url
                loadUrl(url)
            }
        },
        modifier = modifier,
        update = { webView ->
            if (webView.tag != url) {
                webView.tag = url
                webView.loadUrl(url)
            }
        },
        onRelease = { webView ->
            webView.stopLoading()
            webView.webViewClient = WebViewClient()
            webView.destroy()
        },
    )
}
