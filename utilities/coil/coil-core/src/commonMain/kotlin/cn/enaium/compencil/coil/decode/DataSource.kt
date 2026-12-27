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

package cn.enaium.compencil.coil.decode

/** Where an image was loaded from. */
enum class DataSource {
    /** The request was served directly from the memory cache. */
    MEMORY_CACHE,

    /** The request was served from an in-memory data source. */
    MEMORY,

    /** The request was served from a disk-based data source. */
    DISK,

    /** The request was served from a network-based data source. */
    NETWORK,
}
