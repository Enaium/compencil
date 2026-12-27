/*
 * Copyright © 2026 The Android Open Source Project
 * Copyright © 2026 Enaium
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

package cn.enaium.compencil.navigation.runtime.deeplink

import android.content.Intent
import cn.enaium.compencil.runtime.SavedState

/** Creates a [DeepLinkRequest] from an Android [Intent]. */
operator fun DeepLinkRequest.Companion.invoke(
    intent: Intent,
    extras: RequestExtras = emptyRequestExtras(),
): DeepLinkRequest {
    val uri = intent.data?.toString()?.let { DeepLinkUri(it) }
    var combinedExtras = emptyRequestExtras()
    intent.extras?.let { bundle ->
        val saved: SavedState = buildMap<Any, List<Any?>> {
            for (key in bundle.keySet()) {
                put(key, listOf(bundle.get(key)))
            }
        }
        combinedExtras += requestExtras { put(IntentExtrasKey, saved) }
    }
    intent.type?.let { combinedExtras += DeepLinkRequest.mimeTypeExtra(it) }
    intent.action?.let { combinedExtras += DeepLinkRequest.actionExtra(it) }
    combinedExtras += extras
    return DeepLinkRequest(uri, combinedExtras)
}

private object IntentExtrasKeyImpl : RequestExtrasKey<SavedState>

/** Key for the Android Intent extras stored as a portable [SavedState]. */
val DeepLinkRequest.Companion.IntentExtrasKey: RequestExtrasKey<SavedState>
    get() = IntentExtrasKeyImpl
