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

import android.annotation.TargetApi
import android.content.res.Configuration
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.view.WindowInsets as AndroidWindowInsets
import android.view.WindowManager
import android.window.BackEvent as AndroidBackEvent
import android.window.OnBackAnimationCallback
import android.window.OnBackInvokedDispatcher
import cn.enaium.compencil.geometry.InsetsPx
import cn.enaium.compencil.graphics.text.BitmapTextEngine
import cn.enaium.compencil.graphics.text.TextEngine
import cn.enaium.compencil.lifecycle.LifecycleEvent
import cn.enaium.compencil.lifecycle.LifecycleOwner
import cn.enaium.compencil.lifecycle.LifecycleRegistry
import cn.enaium.compencil.lifecycle.viewmodel.APPLICATION_KEY
import cn.enaium.compencil.lifecycle.viewmodel.CreationExtras
import cn.enaium.compencil.lifecycle.viewmodel.HasDefaultViewModelProviderFactory
import cn.enaium.compencil.lifecycle.viewmodel.MutableCreationExtras
import cn.enaium.compencil.lifecycle.viewmodel.SAVED_STATE_REGISTRY_OWNER_KEY
import cn.enaium.compencil.lifecycle.viewmodel.SavedState
import cn.enaium.compencil.lifecycle.viewmodel.SavedStateRegistry
import cn.enaium.compencil.lifecycle.viewmodel.SavedStateRegistryOwner
import cn.enaium.compencil.lifecycle.viewmodel.SavedStateViewModelFactory
import cn.enaium.compencil.lifecycle.viewmodel.VIEW_MODEL_STORE_OWNER_KEY
import cn.enaium.compencil.lifecycle.viewmodel.ViewModelProvider
import cn.enaium.compencil.lifecycle.viewmodel.ViewModelStore
import cn.enaium.compencil.lifecycle.viewmodel.ViewModelStoreOwner
import cn.enaium.compencil.platform.WindowConfig
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.ui.BackEdge
import cn.enaium.compencil.ui.BackEvent
import cn.enaium.compencil.ui.LocalAndroidViewHost
import cn.enaium.compencil.ui.LocalTextEngine
import cn.enaium.compencil.ui.WindowInsets
import org.libsdl.app.SDLActivity

/** Android entry point for a Compencil window. Declare the concrete activity in the app manifest. */
abstract class SdlApplicationActivity :
    SDLActivity(),
    LifecycleOwner,
    ViewModelStoreOwner,
    SavedStateRegistryOwner,
    HasDefaultViewModelProviderFactory {

    override val lifecycle = LifecycleRegistry(this)

    override val savedStateRegistry = SavedStateRegistry()

    override val defaultViewModelProviderFactory: ViewModelProvider.Factory =
        SavedStateViewModelFactory()

    override val defaultViewModelCreationExtras: CreationExtras
        get() = MutableCreationExtras().apply {
            this[APPLICATION_KEY] = getApplication()
            this[SAVED_STATE_REGISTRY_OWNER_KEY] = this@SdlApplicationActivity
            this[VIEW_MODEL_STORE_OWNER_KEY] = this@SdlApplicationActivity
        }

    private var retainedViewModelStore = ViewModelStore()

    override val viewModelStore: ViewModelStore
        get() = retainedViewModelStore

    private var initialSavedState: SavedState? = null

    protected abstract val windowConfig: WindowConfig
    protected open val rendererPreference: SdlRendererPreference = SdlRendererPreference.Auto

    @Composable
    protected abstract fun Content()

    /** Called on the SDL thread when the concrete GPU or software backend is ready. */
    protected open fun onRendererReady(name: String) {}

    /** Called on the SDL thread before the application loop starts. */
    protected open fun onApplicationCreated(application: SdlApplication) {}

    /** Return false to use the bitmap fallback for font diagnostics. */
    protected open fun useSystemTextEngine(): Boolean = true

    /**
     * Creates the host text engine. HarfBuzz reads Android's system font
     * layout (including `/system/etc/fonts.xml`, CJK and script fallbacks) and
     * is the default; [AndroidTextEngine] remains the fallback when HarfBuzz
     * cannot load or an application overrides this method.
     */
    protected open fun createSystemTextEngine(): TextEngine =
        cn.enaium.compencil.thorvg.loadAndroidHarfBuzzTextEngine() ?: AndroidTextEngine()

    @Volatile
    private var application: SdlApplication? = null
    @Volatile
    private var latestWindowInsets = WindowInsets()

    private var accessibilityOverlay: AndroidAccessibilityOverlay? = null

    @Volatile
    private var androidViewOverlay: AndroidViewOverlay? = null

    final override fun getLibraries(): Array<String> = arrayOf("sdl_jni")

    final override fun main() {
        val metrics = resources.displayMetrics
        val app = SdlApplication(
            rendererPreference,
            contentDensity = metrics.density,
            contentFontScale = resources.configuration.fontScale,
            externalLifecycleOwner = this,
            externalViewModelStoreOwner = this,
            externalSavedStateRegistryOwner = this,
            initialSavedState = initialSavedState,
        )
        application = app
        app.onRendererReady = ::onRendererReady
        app.updateWindowInsets(latestWindowInsets)
        val textEngine: TextEngine? = if (useSystemTextEngine()) createSystemTextEngine() else null
        val androidViewHost = androidViewOverlay
        try {
            onApplicationCreated(app)
            app.run(windowConfig) {
                CompositionLocalProvider(
                    LocalTextEngine provides (textEngine ?: BitmapTextEngine),
                    LocalAndroidViewHost provides androidViewHost,
                ) {
                    Content()
                }
            }
        } finally {
            (textEngine as? AutoCloseable)?.close()
        }
    }

    override fun onStart() {
        super.onStart()
        lifecycle.handleLifecycleEvent(LifecycleEvent.ON_START)
    }

    override fun onResume() {
        super.onResume()
        lifecycle.handleLifecycleEvent(LifecycleEvent.ON_RESUME)
    }

    override fun onPause() {
        application?.requestSaveSavedState()
        lifecycle.handleLifecycleEvent(LifecycleEvent.ON_PAUSE)
        super.onPause()
    }

    override fun onStop() {
        lifecycle.handleLifecycleEvent(LifecycleEvent.ON_STOP)
        super.onStop()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        runCatching {
            application?.updateContentDensity(resources.displayMetrics.density, newConfig.fontScale)
        }.onFailure { error ->
            android.util.Log.e("SdlApplicationActivity", "updateContentDensity failed", error)
        }
    }

    override fun onDestroy() {
        val androidViewParent = mLayout
        val androidViewHost = androidViewOverlay
        accessibilityOverlay?.let { AndroidAccessibilityHost.uninstall(mLayout, it) }
        accessibilityOverlay = null
        lifecycle.handleLifecycleEvent(LifecycleEvent.ON_DESTROY)
        if (!isChangingConfigurations) viewModelStore.clear()
        try {
            super.onDestroy()
        } finally {
            androidViewOverlay = null
            if (androidViewHost != null) {
                AndroidViewHostInstaller.uninstall(androidViewParent, androidViewHost)
            }
        }
    }

    /** Keeps ViewModels and saved state alive across configuration changes. */
    override fun onRetainNonConfigurationInstance(): Any? =
        RetainedState(viewModelStore, application?.saveSavedStateBlocking())

    override fun onSaveInstanceState(outState: Bundle) {
        val app = application
        val state = app?.latestSavedState()
            ?: app?.saveSavedStateBlocking()
            ?: savedStateRegistry.performSave()
        runCatching { AndroidSavedStateBundle.encode(state) }
            .getOrNull()
            ?.let { outState.putBundle(SAVED_STATE_KEY, it) }
        super.onSaveInstanceState(outState)
    }

    private data class RetainedState(
        val store: ViewModelStore,
        val savedState: SavedState?,
    )

    /**
     * Routes the system back gesture/key through Compencil before the platform
     * activity default. The IME keeps priority while it is visible.
     */
    @Deprecated("Android still dispatches activity back through this callback")
    override fun onBackPressed() {
        onPlatformBack()
    }

    private fun onPlatformBack() {
        if (latestWindowInsets.ime.bottom > 0f) {
            superOnBackPressed()
            return
        }
        val app = application
        if (app == null) {
            superOnBackPressed()
            return
        }
        val enqueued = app.dispatchBack(BackEvent()) { consumed ->
            if (!consumed) fallbackFromBack()
        }
        if (!enqueued) superOnBackPressed()
    }

    private fun fallbackFromBack() {
        runOnUiThread {
            if (!isFinishing && !isDestroyed) superOnBackPressed()
        }
    }

    private fun AndroidBackEvent.toCompencilBackEvent(): BackEvent = BackEvent(
        progress = progress.coerceIn(0f, 1f),
        edge = when (swipeEdge) {
            AndroidBackEvent.EDGE_LEFT -> BackEdge.Left
            AndroidBackEvent.EDGE_RIGHT -> BackEdge.Right
            else -> BackEdge.Unknown
        },
        touchX = touchX,
        touchY = touchY,
    )

    @TargetApi(34)
    private fun registerPredictiveBack() {
        onBackInvokedDispatcher.registerOnBackInvokedCallback(
            OnBackInvokedDispatcher.PRIORITY_DEFAULT,
            object : OnBackAnimationCallback {
                override fun onBackStarted(backEvent: AndroidBackEvent) {
                    if (latestWindowInsets.ime.bottom > 0f) return
                    application?.dispatchBackStarted(backEvent.toCompencilBackEvent())
                }

                override fun onBackProgressed(backEvent: AndroidBackEvent) {
                    if (latestWindowInsets.ime.bottom > 0f) return
                    application?.dispatchBackProgressed(backEvent.toCompencilBackEvent())
                }

                override fun onBackCancelled() {
                    application?.dispatchBackCancelled()
                }

                override fun onBackInvoked() {
                    if (latestWindowInsets.ime.bottom > 0f) {
                        superOnBackPressed()
                        return
                    }
                    val app = application
                    if (app == null) {
                        superOnBackPressed()
                        return
                    }
                    val enqueued = app.dispatchBackCommitted { consumed ->
                        if (!consumed) fallbackFromBack()
                    }
                    if (!enqueued) superOnBackPressed()
                }
            },
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val retained = lastNonConfigurationInstance as? RetainedState
        if (retained != null) retainedViewModelStore = retained.store
        val restored = retained?.savedState
            ?: savedInstanceState?.getBundle(SAVED_STATE_KEY)
                ?.let(AndroidSavedStateBundle::decode)
            ?: savedInstanceState?.getByteArray(SAVED_STATE_KEY)
                ?.let(SavedStateCodec::decode)
        initialSavedState = restored
        lifecycle.handleLifecycleEvent(LifecycleEvent.ON_CREATE)
        if (Build.VERSION.SDK_INT >= 34) {
            registerPredictiveBack()
        } else if (Build.VERSION.SDK_INT >= 33) {
            onBackInvokedDispatcher.registerOnBackInvokedCallback(
                OnBackInvokedDispatcher.PRIORITY_DEFAULT,
            ) { onPlatformBack() }
        }
        if (mBrokenLibraries) return
        androidViewOverlay = AndroidViewHostInstaller.install(this, mLayout)
        accessibilityOverlay = AndroidAccessibilityHost.install(this, mLayout)
        val mode = window.attributes.softInputMode
        val adjust = if (Build.VERSION.SDK_INT >= 30) {
            WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING
        } else {
            WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        }
        window.setSoftInputMode((mode and WindowManager.LayoutParams.SOFT_INPUT_MASK_ADJUST.inv()) or adjust)
        val layout = mLayout
        if (Build.VERSION.SDK_INT >= 30) {
            window.setDecorFitsSystemWindows(false)
            // Keep the SDL surface at a fixed size while the IME animates. The composition receives
            // the insets and moves the composer; resizing the surface per animation frame makes the
            // native window and its swapchain oscillate.
            layout.setOnApplyWindowInsetsListener { _, insets ->
                val bars = insets.getInsets(
                    AndroidWindowInsets.Type.systemBars() or AndroidWindowInsets.Type.displayCutout(),
                )
                layout.setPadding(bars.left, bars.top, bars.right, bars.bottom)
                val ime = insets.getInsets(AndroidWindowInsets.Type.ime())
                // The SDL layout is already padded by system bars, so the composition receives
                // surface-local insets. In particular, do not subtract or add the IME again.
                val forwarded = WindowInsets(
                    ime = InsetsPx(
                        bottom = (ime.bottom - bars.bottom).coerceAtLeast(0).toFloat(),
                    ),
                )
                latestWindowInsets = forwarded
                application?.updateWindowInsets(forwarded)
                insets
            }
            layout.requestApplyInsets()
        } else {
            // Older windows may already resize the content. Only subtract overlap still inside the SDL layout.
            val visible = Rect()
            val origin = IntArray(2)
            layout.viewTreeObserver.addOnGlobalLayoutListener {
                layout.getWindowVisibleDisplayFrame(visible)
                layout.getLocationOnScreen(origin)
                layout.setPadding(
                    (visible.left - origin[0]).coerceIn(0, layout.width),
                    (visible.top - origin[1]).coerceIn(0, layout.height),
                    (origin[0] + layout.width - visible.right).coerceIn(0, layout.width),
                    (origin[1] + layout.height - visible.bottom).coerceIn(0, layout.height),
                )
            }
        }
    }

    private companion object {
        const val SAVED_STATE_KEY = "cn.enaium.compencil.platform.sdl.SAVED_STATE"
    }
}
