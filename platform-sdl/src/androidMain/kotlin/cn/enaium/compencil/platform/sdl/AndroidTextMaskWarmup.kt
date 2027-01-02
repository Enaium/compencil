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

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.os.Process
import android.text.StaticLayout
import android.text.TextPaint
import cn.enaium.compencil.graphics.text.TextLayout
import java.util.concurrent.ExecutionException
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.Future

private val textMaskThreads = Runtime.getRuntime().availableProcessors().coerceIn(2, 4)

private val textMaskPool: ExecutorService = Executors.newFixedThreadPool(textMaskThreads) { runnable ->
    Thread({
        try {
            Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND)
        } catch (_: Throwable) {
        }
        runnable.run()
    }, "compencil-text-mask").apply { isDaemon = true }
}

/**
 * Initializes the worker threads and their software text rasterization state
 * while the window starts, so the first page switch does not pay class loading
 * and Skia initialization on the render frame.
 */
internal actual fun prepareTextMaskWarmup() {
    val tasks = ArrayList<Future<*>>(textMaskThreads)
    repeat(textMaskThreads) {
        tasks.add(textMaskPool.submit(Runnable {
            try {
                val bitmap = Bitmap.createBitmap(8, 8, Bitmap.Config.ALPHA_8)
                try {
                    val canvas = Canvas(bitmap)
                    val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                        textSize = 12f
                        color = android.graphics.Color.WHITE
                    }
                    StaticLayout.Builder.obtain("A", 0, 1, paint, 8)
                        .setBreakStrategy(android.text.Layout.BREAK_STRATEGY_SIMPLE)
                        .build()
                        .draw(canvas)
                } finally {
                    bitmap.recycle()
                }
            } catch (_: Throwable) {
            }
        }))
    }
    for (task in tasks) {
        try {
            task.get()
        } catch (_: Throwable) {
        }
    }
}

/** Starts rasterizing a text mask while the UI continues layout/drawing. */
internal actual fun enqueueTextMaskWarmup(layouts: List<TextLayout>) {
    for (layout in layouts) {
        textMaskPool.execute(Runnable {
            try {
                layout.mask
            } catch (_: Throwable) {
            }
        })
    }
}

/** Starts rasterizing a text mask while the UI continues layout/drawing. */
internal fun enqueueTextMaskWarmup(layout: TextLayout) {
    textMaskPool.execute(Runnable {
        try {
            layout.mask
        } catch (_: Throwable) {
        }
    })
}

internal actual fun warmTextMasks(layouts: List<TextLayout>) {
    if (layouts.isEmpty()) return
    if (layouts.size == 1) {
        layouts[0].mask
        return
    }
    val futures = ArrayList<Future<*>>(layouts.size)
    for (layout in layouts) {
        futures.add(textMaskPool.submit(Runnable { layout.mask }))
    }
    var failure: Throwable? = null
    for (future in futures) {
        try {
            future.get()
        } catch (error: ExecutionException) {
            if (failure == null) failure = error.cause ?: error
        } catch (error: Throwable) {
            if (failure == null) failure = error
        }
    }
    failure?.let { throw it }
}
