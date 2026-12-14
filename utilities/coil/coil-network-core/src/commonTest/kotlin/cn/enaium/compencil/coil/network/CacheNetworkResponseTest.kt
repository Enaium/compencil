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

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class CacheNetworkResponseTest {

    @Test
    fun roundTripsResponseMetadata() {
        val expected = NetworkResponse(
            code = 301,
            requestMillis = 1701673257L,
            responseMillis = 1701674491L,
            headers = NetworkHeaders.Builder()
                .set("name1", "value1")
                .set("name2", listOf("value2", "微信图片"))
                .build(),
        )
        val decoded = CacheNetworkResponse.read(CacheNetworkResponse.write(expected))
        assertNotNull(decoded)
        assertEquals(expected.code, decoded.code)
        assertEquals(expected.requestMillis, decoded.requestMillis)
        assertEquals(expected.responseMillis, decoded.responseMillis)
        assertEquals(expected.headers, decoded.headers)
    }

    @Test
    fun rejectsTruncatedMetadata() {
        val encoded = CacheNetworkResponse.write(NetworkResponse(code = 200))
        assertEquals(null, CacheNetworkResponse.read(encoded.copyOf(encoded.size - 1)))
    }
}
