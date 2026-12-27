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

import kotlin.jvm.JvmField

/**
 * A platform context used by image loaders.
 *
 * Compencil hosts are intentionally lightweight: the port does not require an
 * Android `Context` or a Skiko `Screen`. Applications can subclass this type
 * to attach host-specific services.
 */
open class PlatformContext {
    companion object {
        /** The shared no-op context for platforms without a host context. */
        @JvmField
        val INSTANCE: PlatformContext = PlatformContext()
    }
}
