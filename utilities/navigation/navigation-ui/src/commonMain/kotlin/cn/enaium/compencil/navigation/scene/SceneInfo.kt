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
import cn.enaium.compencil.runtime.Immutable

/** Navigation event info snapshot for a visible scene. */
@Immutable
class SceneInfo<T : Any>(val scene: Scene<T>) : NavigationEventInfo() {

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is SceneInfo<*>) return false
        return scene == other.scene
    }

    override fun hashCode(): Int = scene.hashCode()

    override fun toString(): String = "SceneInfo(scene=$scene)"
}
