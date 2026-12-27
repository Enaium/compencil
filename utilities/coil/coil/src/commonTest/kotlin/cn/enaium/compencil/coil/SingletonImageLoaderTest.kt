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

package cn.enaium.compencil.coil

import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertSame

class SingletonImageLoaderTest {

    @AfterTest
    fun tearDown() {
        SingletonImageLoader.reset()
    }

    @Test
    fun setSafeDoesNotReplaceAnExistingLoader() {
        val context = PlatformContext()
        val first = ImageLoader(context)
        val second = ImageLoader(context)
        try {
            SingletonImageLoader.setUnsafe(first)
            assertSame(first, SingletonImageLoader.get(context))
            SingletonImageLoader.setSafe { second }
            assertSame(first, SingletonImageLoader.get(context))
        } finally {
            first.shutdown()
            second.shutdown()
        }
    }

    @Test
    fun setSafeThrowsAfterDefaultLoaderWasCreated() {
        val context = PlatformContext()
        val defaultLoader = SingletonImageLoader.get(context)
        try {
            assertFailsWith<IllegalStateException> {
                SingletonImageLoader.setSafe { ImageLoader(context) }
            }
            assertSame(defaultLoader, SingletonImageLoader.get(context))
        } finally {
            defaultLoader.shutdown()
        }
    }
}
