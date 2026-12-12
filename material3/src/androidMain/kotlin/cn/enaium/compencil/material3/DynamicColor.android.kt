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

import android.content.res.Resources
import android.os.Build
import cn.enaium.compencil.geometry.Color

/**
 * Reads the framework tonal palette introduced with Material You. The palette
 * is overlaid by the wallpaper theme, so its accent roles are already derived
 * from the user's system colors.
 */
internal actual fun platformDynamicColorScheme(dark: Boolean): ColorScheme? {
    if (Build.VERSION.SDK_INT < 31) return null
    val resources = Resources.getSystem()
    fun systemColor(id: Int): Color = Color.fromArgb(resources.getColor(id, null))

    return if (dark) {
        val base = darkColorScheme()
        val primary = systemColor(android.R.color.system_accent1_200)
        base.copy(
            primary = primary,
            onPrimary = systemColor(android.R.color.system_accent1_900),
            primaryContainer = systemColor(android.R.color.system_accent1_300),
            onPrimaryContainer = systemColor(android.R.color.system_accent1_1000),
            inversePrimary = systemColor(android.R.color.system_accent1_500),
            secondary = systemColor(android.R.color.system_accent2_200),
            onSecondary = systemColor(android.R.color.system_accent2_900),
            secondaryContainer = systemColor(android.R.color.system_accent2_300),
            onSecondaryContainer = systemColor(android.R.color.system_accent2_1000),
            tertiary = systemColor(android.R.color.system_accent3_200),
            onTertiary = systemColor(android.R.color.system_accent3_900),
            tertiaryContainer = systemColor(android.R.color.system_accent3_300),
            onTertiaryContainer = systemColor(android.R.color.system_accent3_1000),
            surfaceTint = primary,
        )
    } else {
        val base = lightColorScheme()
        val primary = systemColor(android.R.color.system_accent1_500)
        base.copy(
            primary = primary,
            onPrimary = Color.White,
            primaryContainer = systemColor(android.R.color.system_accent1_100),
            onPrimaryContainer = systemColor(android.R.color.system_accent1_900),
            inversePrimary = systemColor(android.R.color.system_accent1_200),
            secondary = systemColor(android.R.color.system_accent2_500),
            onSecondary = Color.White,
            secondaryContainer = systemColor(android.R.color.system_accent2_100),
            onSecondaryContainer = systemColor(android.R.color.system_accent2_900),
            tertiary = systemColor(android.R.color.system_accent3_500),
            onTertiary = Color.White,
            tertiaryContainer = systemColor(android.R.color.system_accent3_100),
            onTertiaryContainer = systemColor(android.R.color.system_accent3_900),
            surfaceTint = primary,
        )
    }
}
