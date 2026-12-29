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

import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.WindowInsets
import android.view.WindowInsetsController
import java.io.File
import java.util.concurrent.Executors
import org.libsdl.app.SDLActivity

private const val SAVED_STATE_KEY = "cn.enaium.compencil.saved_state"
private const val SAVED_STATE_FILE = "compencil-native-state.bin"

/**
 * Hosts a Compencil Android Native sample.
 *
 * The sample module builds `libmain.so` for each Android Native ABI and
 * exports `SDL_main`; this activity loads only that library.
 */
class CompencilNativeActivity : SDLActivity() {

    private external fun nativeBack(): Boolean

    private external fun nativeBackPhase(
        phase: Int,
        progress: Float,
        edge: Int,
        touchX: Float,
        touchY: Float,
    ): Boolean

    private external fun nativeSaveState()

    private external fun nativeAccessibilityEnabled(enabled: Int)

    private external fun nativeAccessibilityAction(action: Int, nodeId: Long): Boolean

    private external fun nativeDensity(density: Float, fontScale: Float)

    private external fun nativeInsets(
        systemLeft: Int,
        systemTop: Int,
        systemRight: Int,
        systemBottom: Int,
        imeLeft: Int,
        imeTop: Int,
        imeRight: Int,
        imeBottom: Int,
        cutoutLeft: Int,
        cutoutTop: Int,
        cutoutRight: Int,
        cutoutBottom: Int,
    )

    private val backExecutor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())
    private var pendingSavedStateBytes: ByteArray? = null
    private lateinit var savedStateFile: File
    private lateinit var accessibilitySnapshotFile: File
    private lateinit var accessibilityActionFile: File
    private var accessibilityController: AndroidNativeAccessibilityController? = null

    @Volatile
    private var backPending = false

    @Volatile
    private var predictiveProgress = 0f
    @Volatile
    private var predictiveEdge = 0
    @Volatile
    private var predictiveTouchX = 0f
    @Volatile
    private var predictiveTouchY = 0f

    override fun getLibraries(): Array<String> = arrayOf("main")

    override fun loadLibraries() {
        super.loadLibraries()
        savedStateFile = File(cacheDir, SAVED_STATE_FILE)
        runCatching { savedStateFile.delete() }
        pendingSavedStateBytes?.let { runCatching { savedStateFile.writeBytes(it) } }
        SDLActivity.nativeSetenv(
            "COMPENCIL_CONTENT_DENSITY",
            resources.displayMetrics.density.toString(),
        )
        SDLActivity.nativeSetenv(
            "COMPENCIL_CONTENT_FONT_SCALE",
            resources.configuration.fontScale.toString(),
        )
        SDLActivity.nativeSetenv(
            "COMPENCIL_SAVED_STATE_PATH",
            savedStateFile.absolutePath,
        )
        accessibilitySnapshotFile = File(cacheDir, ACCESSIBILITY_SNAPSHOT_FILE)
        accessibilityActionFile = File(cacheDir, ACCESSIBILITY_ACTION_FILE)
        runCatching { accessibilitySnapshotFile.delete() }
        runCatching { accessibilityActionFile.delete() }
        SDLActivity.nativeSetenv(
            "COMPENCIL_ACCESSIBILITY_PATH",
            accessibilitySnapshotFile.absolutePath,
        )
        SDLActivity.nativeSetenv(
            "COMPENCIL_ACCESSIBILITY_ACTION_PATH",
            accessibilityActionFile.absolutePath,
        )
    }

    override fun onBackPressed() {
        requestNativeBack { superOnBackPressed() }
    }

    override fun onPause() {
        runCatching { nativeSaveState() }
            .onFailure { error ->
                android.util.Log.e("CompencilNativeActivity", "nativeSaveState failed", error)
            }
        super.onPause()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        runCatching {
            nativeDensity(resources.displayMetrics.density, newConfig.fontScale)
        }.onFailure { error ->
            android.util.Log.e("CompencilNativeActivity", "nativeDensity failed", error)
        }
    }

    private fun requestNativeBack(fallback: () -> Unit) {
        if (backPending) return
        backPending = true
        backExecutor.execute {
            val consumed = runCatching { nativeBack() }.getOrDefault(false)
            mainHandler.post {
                backPending = false
                if (!consumed && !isFinishing && !isDestroyed) fallback()
            }
        }
    }

    private fun requestNativeBackPhase(
        phase: Int,
        progress: Float,
        edge: Int,
        touchX: Float,
        touchY: Float,
        fallback: (() -> Unit)? = null,
    ) {
        if (phase in 1..3) {
            runCatching { nativeBackPhase(phase, progress, edge, touchX, touchY) }
            return
        }
        if (backPending) return
        backPending = true
        backExecutor.execute {
            val consumed = runCatching {
                nativeBackPhase(phase, progress, edge, touchX, touchY)
            }.getOrDefault(false)
            mainHandler.post {
                backPending = false
                if (!consumed && fallback != null && !isFinishing && !isDestroyed) fallback()
            }
        }
    }

    @android.annotation.TargetApi(34)
    private fun registerPredictiveBack() {
        onBackInvokedDispatcher.registerOnBackInvokedCallback(
            android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,
            object : android.window.OnBackAnimationCallback {
                override fun onBackStarted(backEvent: android.window.BackEvent) {
                    predictiveProgress = backEvent.progress.coerceIn(0f, 1f)
                    predictiveEdge = backEvent.swipeEdge
                    predictiveTouchX = backEvent.touchX
                    predictiveTouchY = backEvent.touchY
                    requestNativeBackPhase(1, predictiveProgress, predictiveEdge, predictiveTouchX, predictiveTouchY)
                }

                override fun onBackProgressed(backEvent: android.window.BackEvent) {
                    predictiveProgress = backEvent.progress.coerceIn(0f, 1f)
                    predictiveEdge = backEvent.swipeEdge
                    predictiveTouchX = backEvent.touchX
                    predictiveTouchY = backEvent.touchY
                    requestNativeBackPhase(2, predictiveProgress, predictiveEdge, predictiveTouchX, predictiveTouchY)
                }

                override fun onBackCancelled() {
                    predictiveProgress = 0f
                    requestNativeBackPhase(3, 0f, 0, 0f, 0f)
                }

                override fun onBackInvoked() {
                    requestNativeBackPhase(
                        4,
                        1f,
                        predictiveEdge,
                        predictiveTouchX,
                        predictiveTouchY,
                        fallback = { superOnBackPressed() },
                    )
                }
            },
        )
    }

    private fun publishInsets(
        systemLeft: Int,
        systemTop: Int,
        systemRight: Int,
        systemBottom: Int,
        imeLeft: Int,
        imeTop: Int,
        imeRight: Int,
        imeBottom: Int,
        cutoutLeft: Int,
        cutoutTop: Int,
        cutoutRight: Int,
        cutoutBottom: Int,
    ) {
        runCatching {
            nativeInsets(
                systemLeft, systemTop, systemRight, systemBottom,
                imeLeft, imeTop, imeRight, imeBottom,
                cutoutLeft, cutoutTop, cutoutRight, cutoutBottom,
            )
        }.onFailure { error ->
            android.util.Log.e("CompencilNativeActivity", "nativeInsets failed", error)
        }
    }

    private fun installInsetsListener() {
        val layout = mLayout ?: window.decorView
        layout.setOnApplyWindowInsetsListener { _, insets ->
            if (Build.VERSION.SDK_INT >= 30) {
                val bars = insets.getInsets(WindowInsets.Type.systemBars())
                val ime = insets.getInsets(WindowInsets.Type.ime())
                val cutout = insets.getInsets(WindowInsets.Type.displayCutout())
                publishInsets(
                    bars.left, bars.top, bars.right, bars.bottom,
                    ime.left, ime.top, ime.right, (ime.bottom - bars.bottom).coerceAtLeast(0),
                    cutout.left, cutout.top, cutout.right, cutout.bottom,
                )
            } else {
                @Suppress("DEPRECATION")
                val barsLeft = insets.systemWindowInsetLeft
                @Suppress("DEPRECATION")
                val barsTop = insets.systemWindowInsetTop
                @Suppress("DEPRECATION")
                val barsRight = insets.systemWindowInsetRight
                @Suppress("DEPRECATION")
                val barsBottom = insets.systemWindowInsetBottom
                val cutoutLeft: Int
                val cutoutTop: Int
                val cutoutRight: Int
                val cutoutBottom: Int
                if (Build.VERSION.SDK_INT >= 28) {
                    val cutout = insets.displayCutout
                    cutoutLeft = cutout?.safeInsetLeft ?: 0
                    cutoutTop = cutout?.safeInsetTop ?: 0
                    cutoutRight = cutout?.safeInsetRight ?: 0
                    cutoutBottom = cutout?.safeInsetBottom ?: 0
                } else {
                    cutoutLeft = 0
                    cutoutTop = 0
                    cutoutRight = 0
                    cutoutBottom = 0
                }
                @Suppress("DEPRECATION")
                val imeBottom = (insets.systemWindowInsetBottom - barsBottom).coerceAtLeast(0)
                publishInsets(
                    barsLeft, barsTop, barsRight, barsBottom,
                    0, 0, 0, imeBottom,
                    cutoutLeft, cutoutTop, cutoutRight, cutoutBottom,
                )
            }
            insets
        }
        layout.requestApplyInsets()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        pendingSavedStateBytes = savedInstanceState?.getByteArray(SAVED_STATE_KEY)
        super.onCreate(savedInstanceState)
        // Native samples draw edge-to-edge without an Activity-side inset bridge.
        // Hide the system bars rather than placing content underneath them.
        if (Build.VERSION.SDK_INT >= 34) {
            registerPredictiveBack()
        } else if (Build.VERSION.SDK_INT >= 33) {
            onBackInvokedDispatcher.registerOnBackInvokedCallback(
                android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,
            ) {
                requestNativeBack { finish() }
            }
        }
        if (Build.VERSION.SDK_INT >= 30) {
            window.setSoftInputMode(
                (window.attributes.softInputMode and
                    android.view.WindowManager.LayoutParams.SOFT_INPUT_MASK_ADJUST.inv()) or
                    android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING,
            )
            window.setDecorFitsSystemWindows(false)
            window.decorView.post {
                runCatching {
                    window.insetsController?.apply {
                        hide(WindowInsets.Type.systemBars())
                        systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    }
                }
            }
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility =
                android.view.View.SYSTEM_UI_FLAG_FULLSCREEN or
                    android.view.View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                    android.view.View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
        }
        installInsetsListener()
        runCatching {
            accessibilityController = AndroidNativeAccessibilityController(
                activity = this,
                parent = mLayout,
                snapshotFile = accessibilitySnapshotFile,
                actionFile = accessibilityActionFile,
                enabledSink = { enabled ->
                    nativeAccessibilityEnabled(if (enabled) 1 else 0)
                    true
                },
                nativeAction = { action, nodeId ->
                    nativeAccessibilityAction(action, nodeId)
                },
            ).also { it.start() }
        }.onFailure { error ->
            android.util.Log.e("CompencilNativeActivity", "accessibility host failed", error)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        runCatching { savedStateFile.delete() }
        runCatching { nativeSaveState() }
            .onFailure { error ->
                android.util.Log.e("CompencilNativeActivity", "nativeSaveState failed", error)
            }
        runCatching { savedStateFile.takeIf { it.isFile }?.readBytes() }
            .getOrNull()
            ?.let { outState.putByteArray(SAVED_STATE_KEY, it) }
        super.onSaveInstanceState(outState)
    }

    override fun onDestroy() {
        accessibilityController?.stop()
        accessibilityController = null
        backExecutor.shutdownNow()
        super.onDestroy()
    }

    private companion object {
        const val ACCESSIBILITY_SNAPSHOT_FILE = "compencil-native-a11y.bin"
        const val ACCESSIBILITY_ACTION_FILE = "compencil-native-a11y-action.txt"
    }
}
