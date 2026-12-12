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

package cn.enaium.compencil.fluent2

/** Default Fluent 2 tokens consumed by application-level theme roots. */
object FluentThemeDefaults {

    fun lightColors(): FluentColorScheme = lightFluentColorScheme()

    fun darkColors(): FluentColorScheme = darkFluentColorScheme()

    fun colors(darkTheme: Boolean): FluentColorScheme =
        if (darkTheme) darkColors() else lightColors()

    fun typography(): FluentTypography = FluentTypography()

    fun spacing(): FluentSpacing = FluentSpacing()

    fun radii(): FluentRadii = FluentRadii()

    fun density(): FluentDensity = FluentDensity.Comfortable
}
