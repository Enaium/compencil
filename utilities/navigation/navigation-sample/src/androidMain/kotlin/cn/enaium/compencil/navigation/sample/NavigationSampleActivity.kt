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

package cn.enaium.compencil.navigation.sample

import cn.enaium.compencil.platform.WindowConfig
import cn.enaium.compencil.platform.sdl.SdlApplicationActivity
import cn.enaium.compencil.runtime.Composable

/** Android launcher for the Navigation sample. */
class NavigationSampleActivity : SdlApplicationActivity() {
    override val windowConfig: WindowConfig
        get() = WindowConfig("Compencil Navigation", 720, 640)

    @Composable
    override fun Content() {
        NavigationSample()
    }
}
