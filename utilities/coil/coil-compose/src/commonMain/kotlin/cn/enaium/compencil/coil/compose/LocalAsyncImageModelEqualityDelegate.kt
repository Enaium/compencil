/*
 * Copyright © 2026 Coil Contributors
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

package cn.enaium.compencil.coil.compose

import kotlin.jvm.JvmField

import cn.enaium.compencil.coil.request.ImageRequest
import cn.enaium.compencil.runtime.staticCompositionLocalOf

/** Composition-local delegate used to compare image models. */
val LocalAsyncImageModelEqualityDelegate = staticCompositionLocalOf {
    AsyncImageModelEqualityDelegate.Default
}

/** Determines equality between two image models. */
interface AsyncImageModelEqualityDelegate {
    fun equals(self: Any?, other: Any?): Boolean

    fun hashCode(self: Any?): Int

    companion object {
        @JvmField
        val Default: AsyncImageModelEqualityDelegate = object : AsyncImageModelEqualityDelegate {
            override fun equals(self: Any?, other: Any?): Boolean {
                if (self === other) return true
                if (self !is ImageRequest || other !is ImageRequest) return self == other
                return self.context == other.context &&
                    self.data == other.data &&
                    self.memoryCacheKey == other.memoryCacheKey &&
                    self.memoryCacheKeyExtras == other.memoryCacheKeyExtras &&
                    self.diskCacheKey == other.diskCacheKey &&
                    self.sizeResolver == other.sizeResolver &&
                    self.scale == other.scale &&
                    self.precision == other.precision
            }

            override fun hashCode(self: Any?): Int {
                if (self !is ImageRequest) return self.hashCode()
                var result = self.context.hashCode()
                result = 31 * result + self.data.hashCode()
                result = 31 * result + (self.memoryCacheKey?.hashCode() ?: 0)
                result = 31 * result + self.memoryCacheKeyExtras.hashCode()
                result = 31 * result + (self.diskCacheKey?.hashCode() ?: 0)
                result = 31 * result + self.sizeResolver.hashCode()
                result = 31 * result + self.scale.hashCode()
                result = 31 * result + self.precision.hashCode()
                return result
            }

            override fun toString(): String = "AsyncImageModelEqualityDelegate.Default"
        }

        @JvmField
        val AllProperties: AsyncImageModelEqualityDelegate =
            object : AsyncImageModelEqualityDelegate {
                override fun equals(self: Any?, other: Any?): Boolean = self == other

                override fun hashCode(self: Any?): Int = self.hashCode()

                override fun toString(): String = "AsyncImageModelEqualityDelegate.AllProperties"
            }
    }
}
