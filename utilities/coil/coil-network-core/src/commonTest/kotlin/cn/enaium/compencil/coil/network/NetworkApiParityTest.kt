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

import cn.enaium.compencil.coil.Extras
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class NetworkApiParityTest {

    @Test
    fun byteArrayBodiesRoundTrip() = runTest {
        val requestBody = NetworkRequestBody(byteArrayOf(1, 2, 3))
        assertContentEquals(byteArrayOf(1, 2, 3), requestBody.bytes())
        val responseBody = NetworkResponseBody(byteArrayOf(4, 5))
        assertContentEquals(byteArrayOf(4, 5), responseBody.bytes())
        responseBody.close()
    }

    @Test
    fun networkRequestCopiesExtras() {
        val key = Extras.Key("value")
        val request = NetworkRequest(
            url = "https://example.com",
            method = "POST",
            body = NetworkRequestBody(byteArrayOf(1)),
            extras = Extras.Builder().set(key, "x").build(),
        )
        val copy = request.copy(method = "PUT")
        assertEquals("PUT", copy.method)
        assertEquals("x", copy.extras[key])
        assertNotNull(request.body)
    }

    @Test
    fun defaultNetworkComponentsAreAvailable() {
        assertEquals(NetworkHeaders.EMPTY, NetworkHeaders.EMPTY.newBuilder().build())
        assertTrue(ConnectivityChecker.ONLINE.isOnline())
        assertEquals(CacheStrategy.DEFAULT, CacheStrategy.DEFAULT)
        assertEquals(CacheStrategy.WriteResult.DISABLED, CacheStrategy.WriteResult.DISABLED)
    }
}
