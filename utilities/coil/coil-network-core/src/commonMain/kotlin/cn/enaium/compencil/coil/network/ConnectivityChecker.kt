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

package cn.enaium.compencil.coil.network

import cn.enaium.compencil.coil.PlatformContext
import kotlin.jvm.JvmField

/** Determines whether the device can access the internet. */
fun interface ConnectivityChecker {

    fun isOnline(): Boolean

    companion object {
        /** A checker that always reports online. */
        @JvmField
        val ONLINE: ConnectivityChecker = ConnectivityChecker { true }
    }
}

/** Create the platform connectivity checker. The Compencil port defaults to online. */
fun ConnectivityChecker(context: PlatformContext): ConnectivityChecker = ConnectivityChecker.ONLINE
