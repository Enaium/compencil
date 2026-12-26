/*
 * Copyright 2020 The Android Open Source Project
 * Copyright 2026 Enaium
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

@file:OptIn(
    kotlinx.cinterop.ExperimentalForeignApi::class,
    kotlin.experimental.ExperimentalNativeApi::class,
)

package cn.enaium.compencil.paging.sample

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
    runPagingSample(
        androidContentDensity(),
        androidContentFontScale() ?: 1f,
        restoreAndroidSavedState(),
    )
    return 0
}
