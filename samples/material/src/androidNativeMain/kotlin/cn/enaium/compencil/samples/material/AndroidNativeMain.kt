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

@file:OptIn(
    kotlinx.cinterop.ExperimentalForeignApi::class,
    kotlin.experimental.ExperimentalNativeApi::class,
)

package cn.enaium.compencil.samples.material

import cn.enaium.compencil.platform.sdl.androidContentDensity
import cn.enaium.compencil.platform.sdl.androidContentFontScale
import cn.enaium.compencil.platform.sdl.dispatchActiveSdlBackBlocking
import cn.enaium.compencil.platform.sdl.dispatchAndroidNativeAccessibilityAction
import cn.enaium.compencil.platform.sdl.publishAndroidWindowInsets
import cn.enaium.compencil.platform.sdl.restoreAndroidSavedState
import cn.enaium.compencil.platform.sdl.saveActiveSdlStateToAndroidFile
import cn.enaium.compencil.platform.sdl.setAndroidNativeAccessibilityEnabled
import cn.enaium.compencil.platform.sdl.updateActiveSdlDensity
import kotlin.native.CName
import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.CPointer
import kotlinx.cinterop.CPointerVar
import kotlinx.cinterop.COpaquePointer

@CName("Java_cn_enaium_compencil_platform_sdl_CompencilNativeActivity_nativeBack")
fun nativeBack(env: COpaquePointer?, thiz: COpaquePointer?): Byte =
    if (dispatchActiveSdlBackBlocking()) 1 else 0

@CName("Java_cn_enaium_compencil_platform_sdl_CompencilNativeActivity_nativeBackPhase")
fun nativeBackPhase(
    env: COpaquePointer?,
    thiz: COpaquePointer?,
    phase: Int,
    progress: Float,
    edge: Int,
    touchX: Float,
    touchY: Float,
): Byte = if (cn.enaium.compencil.platform.sdl.dispatchAndroidNativeBackPhase(
    phase, progress, edge, touchX, touchY,
)) 1 else 0

@CName("Java_cn_enaium_compencil_platform_sdl_CompencilNativeActivity_nativeAccessibilityEnabled")
fun nativeAccessibilityEnabled(
    env: COpaquePointer?,
    thiz: COpaquePointer?,
    enabled: Int,
) = setAndroidNativeAccessibilityEnabled(enabled != 0)

@CName("Java_cn_enaium_compencil_platform_sdl_CompencilNativeActivity_nativeAccessibilityAction")
fun nativeAccessibilityAction(
    env: COpaquePointer?,
    thiz: COpaquePointer?,
    action: Int,
    nodeId: Long,
): Byte = if (dispatchAndroidNativeAccessibilityAction(action, nodeId)) 1 else 0

@CName("Java_cn_enaium_compencil_platform_sdl_CompencilNativeActivity_nativeSaveState")
fun nativeSaveState(env: COpaquePointer?, thiz: COpaquePointer?) {
    saveActiveSdlStateToAndroidFile()
}

@CName("Java_cn_enaium_compencil_platform_sdl_CompencilNativeActivity_nativeDensity")
fun nativeDensity(
    env: COpaquePointer?,
    thiz: COpaquePointer?,
    density: Float,
    fontScale: Float,
) = updateActiveSdlDensity(density, fontScale)

@CName("Java_cn_enaium_compencil_platform_sdl_CompencilNativeActivity_nativeInsets")
fun nativeInsets(
    env: COpaquePointer?,
    thiz: COpaquePointer?,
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
) = publishAndroidWindowInsets(
    systemLeft, systemTop, systemRight, systemBottom,
    imeLeft, imeTop, imeRight, imeBottom,
    cutoutLeft, cutoutTop, cutoutRight, cutoutBottom,
)

/** SDLActivity loads libmain.so and calls this exported entry point. */
@CName("SDL_main")
fun sdlMain(argc: Int, argv: CPointer<CPointerVar<ByteVar>>?): Int {
    runMaterialGallery(androidContentDensity(), androidContentFontScale() ?: 1f, restoreAndroidSavedState())
    return 0
}
