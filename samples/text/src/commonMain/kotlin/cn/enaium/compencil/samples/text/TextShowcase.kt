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

package cn.enaium.compencil.samples.text

import cn.enaium.compencil.foundation.rememberScrollState
import cn.enaium.compencil.foundation.verticalScroll
import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.LayoutDirection
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.RectangleShape
import cn.enaium.compencil.graphics.RoundedCornerShape
import cn.enaium.compencil.graphics.text.Font
import cn.enaium.compencil.graphics.text.FontFamily
import cn.enaium.compencil.graphics.text.FontStyle
import cn.enaium.compencil.graphics.text.FontWeight
import cn.enaium.compencil.graphics.text.TextAlign
import cn.enaium.compencil.graphics.text.TextDecoration
import cn.enaium.compencil.graphics.text.TextOverflow
import cn.enaium.compencil.graphics.text.TextStyle
import cn.enaium.compencil.graphics.text.sp
import cn.enaium.compencil.material3.MaterialTheme
import cn.enaium.compencil.material3.Surface
import cn.enaium.compencil.material3.Switch
import cn.enaium.compencil.material3.darkColorScheme
import cn.enaium.compencil.material3.lightColorScheme
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.ui.BorderStroke
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Column
import cn.enaium.compencil.ui.HorizontalArrangement
import cn.enaium.compencil.ui.LocalDensity
import cn.enaium.compencil.ui.LocalLayoutDirection
import cn.enaium.compencil.ui.LocalWindowInsets
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.Row
import cn.enaium.compencil.ui.Spacer
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.VerticalArrangement
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.fillMaxSize
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.height
import cn.enaium.compencil.ui.padding
import cn.enaium.compencil.ui.size
import cn.enaium.compencil.ui.weight
import cn.enaium.compencil.ui.width

const val TextShowcaseTitle = "Compencil · Text Showcase"

@Composable
fun TextShowcaseApp(
    initialDark: Boolean = false,
    fontWarnings: List<String> = emptyList(),
) {
    val dark = remember { mutableStateOf(initialDark) }
    MaterialTheme(colorScheme = if (dark.value) darkColorScheme() else lightColorScheme()) {
        val scheme = MaterialTheme.colorScheme
        val density = LocalDensity.current
        val insets = LocalWindowInsets.current
        val safe = Modifier.padding(
            start = with(density) { maxOf(insets.systemBars.left, insets.displayCutout.left).toDp() },
            top = with(density) { maxOf(insets.systemBars.top, insets.displayCutout.top).toDp() },
            end = with(density) { maxOf(insets.systemBars.right, insets.displayCutout.right).toDp() },
            bottom = with(density) { maxOf(insets.systemBars.bottom, insets.displayCutout.bottom).toDp() },
        )
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = RectangleShape,
            color = scheme.background,
        ) {
            Column(Modifier.fillMaxSize().then(safe)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 20.dp),
                    verticalArrangement = VerticalArrangement.spacedBy(16.dp),
                ) {
                    ShowcaseHeader(dark.value) { dark.value = it }
                    if (fontWarnings.isNotEmpty()) {
                        FontDiagnosticsCard(fontWarnings)
                    }
                    ScriptShowcase()
                    FontFamilyShowcase()
                    SizeShowcase()
                    WeightShowcase()
                    StyleShowcase()
                    ColorShowcase()
                    AlignmentShowcase()
                    MaterialTypeScaleShowcase()
                }
            }
        }
    }
}

@Composable
private fun ShowcaseHeader(dark: Boolean, onDarkChange: (Boolean) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = VerticalArrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Center,
            horizontalArrangement = HorizontalArrangement.SpaceBetween,
        ) {
            Text(
                text = "COMPENCIL",
                style = MaterialTheme.typography.labelLarge,
                color = scheme.primary,
                modifier = Modifier.weight(1f),
            )
            Row(verticalAlignment = Alignment.Center) {
                Text(
                    text = if (dark) "Dark" else "Light",
                    style = MaterialTheme.typography.labelLarge,
                    color = scheme.onSurfaceVariant,
                )
                Spacer(Modifier.width(8.dp))
                Switch(checked = dark, onCheckedChange = onDarkChange)
            }
        }
        Text(
            text = "Typography",
            style = MaterialTheme.typography.displaySmall,
            color = scheme.onBackground,
        )
        Text(
            text = "A text rendering showcase with sizes, weights, colors, decorations, alignment, wrapping, and scripts.",
            style = MaterialTheme.typography.bodyLarge,
            color = scheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ShowcaseCard(title: String, description: String, content: @Composable () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = scheme.surfaceContainerLow,
        border = BorderStroke(1.dp, scheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            horizontalAlignment = Alignment.TopStart,
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge, color = scheme.onSurface)
            Spacer(Modifier.height(4.dp))
            Text(description, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
            Spacer(Modifier.height(14.dp))
            content()
        }
    }
}

@Composable
private fun SizeShowcase() {
    val scheme = MaterialTheme.colorScheme
    val sizes = listOf(8, 10, 12, 14, 16, 20, 24, 32, 40, 56)
    ShowcaseCard("Sizes", "Font sizes from 8sp microcopy to 56sp display text.") {
        Column(Modifier.fillMaxWidth(), verticalArrangement = VerticalArrangement.spacedBy(6.dp)) {
            for (size in sizes) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Center) {
                    Text(
                        text = "${size}sp",
                        modifier = Modifier.width(46.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "The quick brown fox jumps over the lazy dog",
                        modifier = Modifier.weight(1f),
                        color = scheme.onSurface,
                        style = TextStyle(fontSize = size.sp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun WeightShowcase() {
    val scheme = MaterialTheme.colorScheme
    val weights = listOf(
        "Thin" to FontWeight.Thin,
        "Extra light" to FontWeight.ExtraLight,
        "Light" to FontWeight.Light,
        "Normal" to FontWeight.Normal,
        "Medium" to FontWeight.Medium,
        "Semi bold" to FontWeight.SemiBold,
        "Bold" to FontWeight.Bold,
        "Extra bold" to FontWeight.ExtraBold,
        "Black" to FontWeight.Black,
    )
    ShowcaseCard("Weights", "FontWeight values from 100 to 900.") {
        Column(Modifier.fillMaxWidth(), verticalArrangement = VerticalArrangement.spacedBy(6.dp)) {
            for ((name, weight) in weights) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Center) {
                    Text(
                        text = "$name · ${weight.value}",
                        modifier = Modifier.width(126.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.onSurfaceVariant,
                    )
                    Text(
                        text = "Typography 123",
                        modifier = Modifier.weight(1f),
                        color = scheme.onSurface,
                        style = TextStyle(fontSize = 20.sp, fontWeight = weight),
                    )
                }
            }
        }
    }
}

@Composable
private fun StyleShowcase() {
    val scheme = MaterialTheme.colorScheme
    ShowcaseCard("Styles & spacing", "Italic, decorations, letter spacing, and custom line height.") {
        Column(Modifier.fillMaxWidth(), verticalArrangement = VerticalArrangement.spacedBy(10.dp)) {
            StyleRow(
                "Italic",
                "Slanted typography",
                TextStyle(fontSize = 20.sp, fontStyle = FontStyle.Italic),
            )
            StyleRow(
                "Underline",
                "Underlined link",
                TextStyle(fontSize = 20.sp, decoration = TextDecoration.Underline),
            )
            StyleRow(
                "Line through",
                "Previous price 24",
                TextStyle(fontSize = 20.sp, decoration = TextDecoration.LineThrough),
            )
            StyleRow(
                "Tracking 3sp",
                "LETTER SPACING",
                TextStyle(fontSize = 18.sp, letterSpacing = 3.sp),
            )
            StyleRow(
                "Tracking -0.5sp",
                "Tighter tracking",
                TextStyle(fontSize = 18.sp, letterSpacing = (-0.5f).sp),
            )
            Text("Line height 24sp", style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
            Text(
                "A comfortable line height improves readability for multi-line paragraphs, especially at smaller sizes.",
                color = scheme.onSurface,
                style = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
            )
            Text("Line height 17sp", style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
            Text(
                "A compact line height packs lines closer together for dense labels and metadata.",
                color = scheme.onSurface,
                style = TextStyle(fontSize = 16.sp, lineHeight = 17.sp),
            )
        }
    }
}

@Composable
private fun StyleRow(label: String, text: String, style: TextStyle) {
    val scheme = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Center) {
        Text(
            text = label,
            modifier = Modifier.width(126.dp),
            style = MaterialTheme.typography.labelMedium,
            color = scheme.onSurfaceVariant,
        )
        Text(text = text, modifier = Modifier.weight(1f), style = style, color = scheme.onSurface)
    }
}

@Composable
private fun ColorShowcase() {
    val scheme = MaterialTheme.colorScheme
    val success = if (scheme.isLight) Color.parse("#1F8A4C") else Color.parse("#4ADE80")
    val info = if (scheme.isLight) Color.parse("#2563EB") else Color.parse("#60A5FA")
    val warning = if (scheme.isLight) Color.parse("#B45309") else Color.parse("#FBBF24")
    val violet = if (scheme.isLight) Color.parse("#7C3AED") else Color.parse("#A78BFA")
    val palette = listOf(
        "Primary" to scheme.primary,
        "Secondary" to scheme.secondary,
        "Tertiary" to scheme.tertiary,
        "Error" to scheme.error,
        "On surface" to scheme.onSurface,
        "Muted" to scheme.onSurfaceVariant,
        "Success" to success,
        "Info" to info,
        "Warning" to warning,
        "Violet" to violet,
    )
    ShowcaseCard("Colors", "Explicit text colors and alpha transparency.") {
        Column(Modifier.fillMaxWidth(), verticalArrangement = VerticalArrangement.spacedBy(8.dp)) {
            for ((name, color) in palette) {
                ColorRow(name, color)
            }
            ColorRow("Primary 80%", scheme.primary.withAlpha(0.8f))
            ColorRow("On surface 60%", scheme.onSurface.withAlpha(0.6f))
        }
    }
}

@Composable
private fun ColorRow(name: String, color: Color) {
    val scheme = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Center) {
        Box(Modifier.size(14.dp).background(color, RoundedCornerShape(4.dp))) {}
        Spacer(Modifier.width(10.dp))
        Text(
            text = "$name · ${color.hex()}",
            modifier = Modifier.width(132.dp),
            style = MaterialTheme.typography.labelMedium,
            color = scheme.onSurfaceVariant,
        )
        Text(
            text = "Sample text",
            modifier = Modifier.weight(1f),
            style = TextStyle(fontSize = 18.sp),
            color = color,
        )
    }
}

private fun Color.hex(): String =
    "#" + (toArgb() and 0xFFFFFF).toString(16).uppercase().padStart(6, '0')

@Composable
private fun AlignmentShowcase() {
    val scheme = MaterialTheme.colorScheme
    ShowcaseCard("Alignment & wrapping", "TextAlign, maxLines, and TextOverflow.Ellipsis.") {
        Column(Modifier.fillMaxWidth(), verticalArrangement = VerticalArrangement.spacedBy(8.dp)) {
            val alignments = listOf(
                "Start" to TextAlign.Start,
                "Center" to TextAlign.Center,
                "End" to TextAlign.End,
            )
            for ((label, align) in alignments) {
                Text(label, style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                Text(
                    text = "Aligned text spans the available width",
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(scheme.surfaceContainerHighest, RoundedCornerShape(6.dp))
                        .padding(8.dp),
                    color = scheme.onSurface,
                    style = TextStyle(fontSize = 15.sp, textAlign = align),
                )
            }
            Spacer(Modifier.height(2.dp))
            Text("Max lines = 2 · Ellipsis", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
            Text(
                text = "Compencil lays out wrapped paragraphs across multiple lines. When a maximum line count is set, " +
                    "overflowing content is clipped or replaced with an ellipsis at the end of the final visible line. " +
                    "This paragraph is intentionally long enough to wrap several times in a narrow window.",
                modifier = Modifier.fillMaxWidth(),
                color = scheme.onSurface,
                style = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun FontDiagnosticsCard(warnings: List<String>) {
    val scheme = MaterialTheme.colorScheme
    ShowcaseCard(
        "System font fallback",
        "Missing system fonts or fallback notes reported by the desktop text engine.",
    ) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = VerticalArrangement.spacedBy(6.dp)) {
            for (warning in warnings) {
                Text(
                    "• $warning",
                    color = scheme.error,
                    style = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
                )
            }
        }
    }
}

@Composable
private fun FontFamilyShowcase() {
    val scheme = MaterialTheme.colorScheme
    ShowcaseCard(
        "Font families",
        "Default, SansSerif, Serif, Monospace, Cursive, custom faces, and packaged resources.",
    ) {
        val customFamily = remember { FontFamily.Custom(listOf(Font("sample-custom"))) }
        val resourceFamily = remember {
            FontFamily.Custom(listOf(Font.resource("fonts/SampleCustom.ttf")))
        }
        Column(Modifier.fillMaxWidth(), verticalArrangement = VerticalArrangement.spacedBy(8.dp)) {
            val families = listOf(
                "Default" to FontFamily.Default,
                "SansSerif" to FontFamily.SansSerif,
                "Serif" to FontFamily.Serif,
                "Monospace" to FontFamily.Monospace,
                "Cursive" to FontFamily.Cursive,
            )
            for ((label, family) in families) {
                Text(
                    "$label · Typography 123 · 中文 123",
                    color = scheme.onSurface,
                    style = TextStyle(fontSize = 18.sp, fontFamily = family),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                "Custom family · explicit face binding (fallback-safe)",
                color = scheme.onSurface,
                style = TextStyle(
                    fontSize = 18.sp,
                    fontFamily = customFamily,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                "Font.resource · host-packaged face (fallback-safe)",
                color = scheme.onSurface,
                style = TextStyle(
                    fontSize = 18.sp,
                    fontFamily = resourceFamily,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ScriptShowcase() {
    val scheme = MaterialTheme.colorScheme
    ShowcaseCard(
        "Scripts & emoji",
        "Latin, CJK, Cyrillic, Arabic, real font styles, bidi, and complex emoji fallback.",
    ) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = VerticalArrangement.spacedBy(7.dp)) {
            Text("Latin · The quick brown fox jumps over the lazy dog", color = scheme.onSurface)
            Text("中文 · 文字渲染示例：各种字号与颜色", color = scheme.onSurface)
            Text("日本語 · 文字レンダリングのサンプル", color = scheme.onSurface)
            Text("한국어 · 텍스트 렌더링 예제", color = scheme.onSurface)
            Text("Русский · Пример отображения текста", color = scheme.onSurface)
            Text("العربية · مرحباً بالعالم", color = scheme.onSurface)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = HorizontalArrangement.spacedBy(16.dp),
            ) {
                for ((label, weight) in listOf(
                    "Thin" to FontWeight.Thin,
                    "Normal" to FontWeight.Normal,
                    "Bold" to FontWeight.Bold,
                    "Black" to FontWeight.Black,
                )) {
                    Text(
                        "$label 中文",
                        color = scheme.onSurface,
                        style = TextStyle(fontSize = 18.sp, fontWeight = weight),
                    )
                }
            }
            Text(
                "CJK italic · 中文斜体示例",
                color = scheme.onSurface,
                style = TextStyle(fontSize = 18.sp, fontStyle = FontStyle.Italic),
            )
            Text(
                "CJK monospace · 中文等宽 12345",
                color = scheme.onSurface,
                style = TextStyle(fontSize = 18.sp, fontFamily = FontFamily.Monospace),
            )
            Text(
                "Mixed baseline · Latin 中文 123 Åé",
                color = scheme.onSurface,
                style = TextStyle(fontSize = 18.sp, letterSpacing = 0.5.sp, lineHeight = 24.sp),
            )
            Text("Emoji ZWJ · 👨‍👩‍👧‍👦 👩‍💻 🏳️‍🌈", color = scheme.onSurface, style = TextStyle(fontSize = 20.sp))
            Text("Flags & tones · 🇨🇳 🇺🇸 🇯🇵 👍🏽 👋🏻", color = scheme.onSurface, style = TextStyle(fontSize = 20.sp))
            Text("Keycaps & VS16 · 1️⃣ 2️⃣ ❤️ ✨", color = scheme.onSurface, style = TextStyle(fontSize = 20.sp))
            Text("Emoji baseline · Latin 中文 😀 🚀", color = scheme.onSurface, style = TextStyle(fontSize = 20.sp))
            Text("Bidi · العربية (123) English مرحبا 456", color = scheme.onSurface)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text("RTL · العربية 123 (English) مرحبا", color = scheme.onSurface)
            }
        }
    }
}

@Composable
private fun MaterialTypeScaleShowcase() {
    val scheme = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val roles = listOf(
        "Display large" to typography.displayLarge,
        "Display medium" to typography.displayMedium,
        "Display small" to typography.displaySmall,
        "Headline large" to typography.headlineLarge,
        "Headline medium" to typography.headlineMedium,
        "Headline small" to typography.headlineSmall,
        "Title large" to typography.titleLarge,
        "Title medium" to typography.titleMedium,
        "Title small" to typography.titleSmall,
        "Body large" to typography.bodyLarge,
        "Body medium" to typography.bodyMedium,
        "Body small" to typography.bodySmall,
        "Label large" to typography.labelLarge,
        "Label medium" to typography.labelMedium,
        "Label small" to typography.labelSmall,
    )
    ShowcaseCard("Material 3 type scale", "Every Material typography role with its size, line height, and weight.") {
        Column(Modifier.fillMaxWidth(), verticalArrangement = VerticalArrangement.spacedBy(12.dp)) {
            for ((name, style) in roles) {
                Column {
                    Text(
                        text = "$name · ${style.fontSize.value.toInt()}sp / ${style.lineHeight.value.toInt()}sp / ${style.fontWeight.value}",
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                    )
                    Text(text = "Typography", style = style, color = scheme.onSurface)
                }
            }
        }
    }
}
