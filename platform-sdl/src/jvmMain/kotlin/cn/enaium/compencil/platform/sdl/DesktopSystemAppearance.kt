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

package cn.enaium.compencil.platform.sdl

import cn.enaium.compencil.theme.SystemAppearance
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

internal actual fun platformSystemAppearance(): SystemAppearance = DesktopSystemAppearance.current()

/**
 * Polls the desktop settings in the background and exposes the last snapshot
 * to the SDL loop. Native commands are never run on the UI thread.
 */
private object DesktopSystemAppearance {

    private val latest = AtomicReference(SystemAppearance.Light)

    init {
        latest.set(detect())
        Thread({
            while (true) {
                latest.set(detect())
                try {
                    Thread.sleep(2_000)
                } catch (_: InterruptedException) {
                    return@Thread
                }
            }
        }, "compencil-system-appearance").apply {
            isDaemon = true
            start()
        }
    }

    fun current(): SystemAppearance = latest.get()

    private fun detect(): SystemAppearance {
        val override = System.getenv("COMPENCIL_DARK")
        if (override != null) {
            return SystemAppearance(override == "1" || override.equals("true", true) || override.equals("dark", true))
        }
        val os = System.getProperty("os.name").lowercase()
        return when {
            os.contains("mac") || os.contains("darwin") ->
                SystemAppearance(command("defaults", "read", "-g", "AppleInterfaceStyle").contains("dark", true))

            os.contains("win") ->
                SystemAppearance(
                    command(
                        "reg", "query",
                        "HKCU\\Software\\Microsoft\\Windows\\CurrentVersion\\Themes\\Personalize",
                        "/v", "AppsUseLightTheme",
                    ).contains("0x0"),
                )

            else -> {
                val colorScheme = command("gsettings", "get", "org.gnome.desktop.interface", "color-scheme")
                val gtkTheme = System.getenv("GTK_THEME").orEmpty()
                SystemAppearance(
                    colorScheme.contains("dark", true) || gtkTheme.contains("dark", true),
                )
            }
        }
    }

    private fun command(vararg args: String): String = runCatching {
        val process = ProcessBuilder(*args).redirectErrorStream(true).start()
        if (!process.waitFor(1_500, TimeUnit.MILLISECONDS)) {
            process.destroyForcibly()
            ""
        } else {
            process.inputStream.bufferedReader().use { it.readText() }
        }
    }.getOrDefault("")
}
