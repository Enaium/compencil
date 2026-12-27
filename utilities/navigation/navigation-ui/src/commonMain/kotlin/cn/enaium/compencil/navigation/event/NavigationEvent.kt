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

package cn.enaium.compencil.navigation.event

import cn.enaium.compencil.runtime.Immutable
import kotlin.jvm.JvmOverloads

/** A platform navigation event such as a predictive back gesture or a back press. */
@Immutable
class NavigationEvent @JvmOverloads constructor(
    @SwipeEdge val swipeEdge: Int = EDGE_NONE,
    val progress: Float = 0.0F,
    val touchX: Float = 0.0F,
    val touchY: Float = 0.0F,
    val frameTimeMillis: Long = 0,
) {

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is NavigationEvent) return false
        return touchX == other.touchX &&
            touchY == other.touchY &&
            progress == other.progress &&
            swipeEdge == other.swipeEdge &&
            frameTimeMillis == other.frameTimeMillis
    }

    override fun hashCode(): Int {
        var result = touchX.hashCode()
        result = 31 * result + touchY.hashCode()
        result = 31 * result + progress.hashCode()
        result = 31 * result + swipeEdge.hashCode()
        result = 31 * result + frameTimeMillis.hashCode()
        return result
    }

    override fun toString(): String =
        "NavigationEvent(touchX=$touchX, touchY=$touchY, progress=$progress, " +
            "swipeEdge=$swipeEdge, frameTimeMillis=$frameTimeMillis)"

    /** Annotation for [swipeEdge] values. */
    @Retention(AnnotationRetention.SOURCE)
    @Target(
        AnnotationTarget.CLASS,
        AnnotationTarget.PROPERTY,
        AnnotationTarget.FIELD,
        AnnotationTarget.LOCAL_VARIABLE,
        AnnotationTarget.VALUE_PARAMETER,
        AnnotationTarget.CONSTRUCTOR,
        AnnotationTarget.FUNCTION,
        AnnotationTarget.PROPERTY_GETTER,
        AnnotationTarget.PROPERTY_SETTER,
        AnnotationTarget.TYPE,
    )
    annotation class SwipeEdge

    companion object {
        const val EDGE_LEFT: Int = 0
        const val EDGE_RIGHT: Int = 1
        const val EDGE_NONE: Int = 2
    }
}
