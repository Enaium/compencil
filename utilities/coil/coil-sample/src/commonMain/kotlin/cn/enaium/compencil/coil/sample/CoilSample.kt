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

package cn.enaium.compencil.coil.sample

import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.ImageBitmap
import cn.enaium.compencil.material3.Button
import cn.enaium.compencil.material3.Card
import cn.enaium.compencil.material3.MaterialTheme
import cn.enaium.compencil.material3.lightColorScheme
import cn.enaium.compencil.material3.OutlinedButton
import cn.enaium.compencil.material3.Scaffold
import cn.enaium.compencil.material3.TopAppBar
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.runtime.key
import cn.enaium.compencil.ui.Column
import cn.enaium.compencil.ui.ContentScale
import cn.enaium.compencil.ui.HorizontalArrangement
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.Row
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.VerticalArrangement
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.height
import cn.enaium.compencil.ui.padding
import cn.enaium.compencil.ui.weight
import cn.enaium.compencil.coil.compose.AsyncImage

/** Runnable demonstration of the Coil utility. */
@Composable
fun CoilSample() {
    MaterialTheme(lightColorScheme()) {
        val index = remember { mutableStateOf(0) }
        val status = remember { mutableStateOf("Waiting for the first request.") }
        val reload = remember { mutableStateOf(0) }
        val models = remember {
            listOf<Any>(
                sampleBitmap(320, 180, 0),
                "data:image/png;base64,$SAMPLE_DATA_URI",
            )
        }
        val model = models[index.value % models.size]

        Scaffold(
            topBar = {
                TopAppBar(title = { Text("Compencil Coil") })
            },
        ) { _ ->
            Column(
                modifier = Modifier.fillMaxWidth().padding(24.dp),
                verticalArrangement = VerticalArrangement.spacedBy(16.dp),
            ) {
                Text("AsyncImage", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Requests are loaded through the ported Coil pipeline and " +
                        "rendered with Compencil's image painter.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = VerticalArrangement.spacedBy(12.dp),
                    ) {
                        key(reload.value) {
                            AsyncImage(
                                model = model,
                                contentDescription = "Coil sample image",
                                modifier = Modifier.fillMaxWidth().height(240.dp),
                                contentScale = ContentScale.Fit,
                                onLoading = {
                                    status.value = "Loading..."
                                },
                                onSuccess = { success ->
                                    status.value = "Loaded ${success.result.image.width} x " +
                                        "${success.result.image.height} from " +
                                        "${success.result.dataSource}"
                                },
                                onError = { error ->
                                    status.value = "Error: ${error.result.throwable.message}"
                                },
                            )
                        }
                        Text(status.value, style = MaterialTheme.typography.bodyMedium)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = HorizontalArrangement.spacedBy(12.dp),
                ) {
                    Button(
                        onClick = {
                            index.value = index.value + 1
                            status.value = "Requesting the next model..."
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Next image")
                    }
                    OutlinedButton(
                        onClick = {
                            status.value = "Re-requesting the current model..."
                            reload.value = reload.value + 1
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Reload")
                    }
                }

                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = VerticalArrangement.spacedBy(6.dp),
                    ) {
                        Text("Pipeline", style = MaterialTheme.typography.titleLarge)
                        Text("AsyncImage -> ImageRequest -> Fetcher -> ThorVG/Canvas -> MemoryCache")
                        Text(
                            "The sample alternates between an in-memory ImageBitmap and a " +
                                "base64 PNG data URI.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

/** The first model is kept in memory. */
private fun sampleBitmap(width: Int, height: Int, phase: Int): ImageBitmap {
    val pixels = IntArray(width * height)
    for (y in 0 until height) {
        for (x in 0 until width) {
            val r = (40 + x * 180 / width + phase) and 0xFF
            val g = (60 + y * 160 / height) and 0xFF
            val b = (120 + (x + y) * 80 / (width + height)) and 0xFF
            pixels[y * width + x] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }
    }
    return ImageBitmap(width, height, pixels)
}

/** A 4x4 RGBA PNG used to exercise the data URI fetcher and decoder. */
private const val SAMPLE_DATA_URI =
    "iVBORw0KGgoAAAANSUhEUgAAAAQAAAAECAYAAACp8Z5+AAAANklEQVR4nA3IQQEAMAwCMZRUCUqqBCVTgr9b84wkYQ2RqRbJg23ipc5FjLMkoXkXXdyQPtryAbjxINHKk4IyAAAAAElFTkSuQmCC"
