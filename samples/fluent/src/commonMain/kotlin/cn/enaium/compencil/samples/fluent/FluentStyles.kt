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

package cn.enaium.compencil.samples.fluent

import cn.enaium.compencil.fluent2.Divider
import cn.enaium.compencil.fluent2.FluentTheme
import cn.enaium.compencil.foundation.rememberScrollState
import cn.enaium.compencil.foundation.verticalScroll
import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.RoundedCornerShape
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.ui.*

private enum class StyleSection { Color, Typography, Spacing }

@Composable
internal fun FluentStyles(width: CatalogWidth) {
    val selection = remember { mutableStateOf(StyleSection.Color) }
    val colors = FluentTheme.colors
    Column(Modifier.fillMaxSize().padding(horizontal = width.inset, vertical = 20.dp), horizontalAlignment = Alignment.TopStart) {
        Text("Styles", style = if (width == CatalogWidth.Phone) FluentTheme.typography.title1 else FluentTheme.typography.largeTitle)
        Spacer(Modifier.height(6.dp))
        Text("Inspect the design tokens used by the live examples.", color = colors.neutralForeground2)
        Spacer(Modifier.height(14.dp))
        Row {
            for (section in StyleSection.entries) SectionTab(section.name, selection.value == section) { selection.value = section }
        }
        Divider()
        key(selection.value) {
            Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 14.dp),
                horizontalAlignment = Alignment.TopStart) {
                when (selection.value) {
                    StyleSection.Color -> ColorTokens()
                    StyleSection.Typography -> TypeTokens()
                    StyleSection.Spacing -> SpacingTokens()
                }
            }
        }
    }
}

@Composable
private fun ColorTokens() {
    val c = FluentTheme.colors
    val groups = remember(c) {
        listOf(
            "Brand" to listOf("brandBackground" to c.brandBackground, "brandBackgroundHover" to c.brandBackgroundHover,
                "brandBackgroundPressed" to c.brandBackgroundPressed, "brandForeground" to c.brandForeground, "onBrand" to c.onBrand),
            "Neutral" to listOf("neutralBackground1" to c.neutralBackground1, "neutralBackground2" to c.neutralBackground2,
                "neutralBackground3" to c.neutralBackground3, "neutralBackgroundHover" to c.neutralBackgroundHover,
                "neutralBackgroundPressed" to c.neutralBackgroundPressed, "neutralBackgroundDisabled" to c.neutralBackgroundDisabled,
                "neutralForeground1" to c.neutralForeground1, "neutralForeground2" to c.neutralForeground2,
                "neutralForeground3" to c.neutralForeground3, "neutralForegroundDisabled" to c.neutralForegroundDisabled,
                "neutralStroke1" to c.neutralStroke1, "neutralStroke2" to c.neutralStroke2,
                "subtleBackgroundHover" to c.subtleBackgroundHover, "subtleBackgroundPressed" to c.subtleBackgroundPressed,
                "strokeFocus" to c.strokeFocus, "shadow" to c.shadow),
            "Status" to listOf("statusSuccessBackground" to c.statusSuccessBackground, "statusSuccessForeground" to c.statusSuccessForeground,
                "statusWarningBackground" to c.statusWarningBackground, "statusWarningForeground" to c.statusWarningForeground,
                "statusDangerBackground" to c.statusDangerBackground, "statusDangerForeground" to c.statusDangerForeground),
        )
    }
    val shape = RoundedCornerShape(4.dp)
    for ((name, roles) in groups) {
        Text(name, style = FluentTheme.typography.subtitle1)
        Spacer(Modifier.height(8.dp))
        for ((role, color) in roles) {
            Row(Modifier.fillMaxWidth().height(41.dp), verticalAlignment = Alignment.Center) {
                Spacer(Modifier.size(28.dp).background(color, shape).border(1.dp, c.neutralStroke2, shape))
                Spacer(Modifier.width(11.dp))
                Text(role, Modifier.weight(1f), style = FluentTheme.typography.body1)
                Text(color.hex(), color = c.neutralForeground2, style = FluentTheme.typography.caption1)
            }
            Divider()
        }
        Spacer(Modifier.height(18.dp))
    }
}

private fun Color.hex(): String {
    val digits = (toArgb() and 0xffffff).toString(16).padStart(6, '0')
    val alphaHex = if (isOpaque) "" else alpha.toString(16).padStart(2, '0')
    return "#" + (digits + alphaHex).uppercase()
}

@Composable
private fun TypeTokens() {
    val t = FluentTheme.typography
    val entries = remember(t) { listOf("Display" to t.display, "Large title" to t.largeTitle, "Title 1" to t.title1,
        "Title 2" to t.title2, "Title 3" to t.title3, "Subtitle 1" to t.subtitle1, "Subtitle 2" to t.subtitle2,
        "Body 1 strong" to t.body1Strong, "Body 1" to t.body1, "Caption 1" to t.caption1) }
    for ((name, style) in entries) {
        Text(name, style = style)
        Text("${style.fontSize.value.toInt()} sp · ${style.lineHeight.value.toInt()} sp line height · ${style.fontWeight.value} weight",
            color = FluentTheme.colors.neutralForeground3, style = t.caption1)
        Spacer(Modifier.height(12.dp)); Divider(); Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun SpacingTokens() {
    val s = FluentTheme.spacing
    val c = FluentTheme.colors
    val entries = remember(s) { listOf("xxs" to s.xxs, "xs" to s.xs, "s" to s.s, "m" to s.m, "l" to s.l,
        "xl" to s.xl, "xxl" to s.xxl, "xxxl" to s.xxxl) }
    Text("Spacing scale", style = FluentTheme.typography.subtitle1)
    Spacer(Modifier.height(8.dp))
    for ((name, value) in entries) {
        Row(Modifier.fillMaxWidth().height(43.dp), verticalAlignment = Alignment.Center) {
            Text(name, Modifier.width(54.dp), style = FluentTheme.typography.body1Strong)
            Spacer(Modifier.width(value).height(16.dp).background(c.brandBackground, RoundedCornerShape(2.dp)))
            Spacer(Modifier.weight(1f))
            Text("${value.value.toInt()} dp", color = c.neutralForeground2)
        }
        Divider()
    }
}
