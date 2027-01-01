/*
 * Copyright © 2025 The Android Open Source Project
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

package cn.enaium.compencil.navigation.scene

import cn.enaium.compencil.navigation.event.NavigationEventInfo
import cn.enaium.compencil.navigation.runtime.NavMetadataKey
import cn.enaium.compencil.navigation.runtime.get
import cn.enaium.compencil.runtime.Immutable

/** Metadata key for the destination title exposed through [SceneInfo.title]. */
object TitleMetadataKey : NavMetadataKey<String>

/** Metadata key for the destination URL or path exposed through [SceneInfo.url]. */
object UrlMetadataKey : NavMetadataKey<String>

/** Navigation event info snapshot for a visible scene. */
@Immutable
class SceneInfo<T : Any>(
    val scene: Scene<T>,
    override val title: String? = null,
    override val url: String? = null,
) : NavigationEventInfo() {

    /** Binary-compatible constructor for callers compiled without title/url overloads. */
    constructor(scene: Scene<T>) : this(scene, title = null, url = null)

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is SceneInfo<*>) return false
        return scene == other.scene && title == other.title && url == other.url
    }

    override fun hashCode(): Int {
        var result = scene.hashCode()
        result = 31 * result + title.hashCode()
        result = 31 * result + url.hashCode()
        return result
    }

    override fun toString(): String = "SceneInfo(scene=$scene, title=$title, url=$url)"
}

/** Resolves title and URL metadata from a scene's last entry metadata. */
internal fun <T : Any> Scene<T>.toSceneInfo(): SceneInfo<T> = SceneInfo(
    scene = this,
    title = metadata[TitleMetadataKey],
    url = metadata[UrlMetadataKey],
)
