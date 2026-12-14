/*
 * Copyright (c) 2026 Enaium
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

package cn.enaium.compencil.navigation.sample

import cn.enaium.compencil.foundation.Icon
import cn.enaium.compencil.foundation.Icons
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.material3.Button
import cn.enaium.compencil.material3.Card
import cn.enaium.compencil.material3.IconButton
import cn.enaium.compencil.material3.MaterialTheme
import cn.enaium.compencil.material3.OutlinedButton
import cn.enaium.compencil.material3.Scaffold
import cn.enaium.compencil.material3.Surface
import cn.enaium.compencil.material3.TopAppBar
import cn.enaium.compencil.navigation.runtime.NavBackStack
import cn.enaium.compencil.navigation.runtime.NavKey
import cn.enaium.compencil.navigation.runtime.entryProvider
import cn.enaium.compencil.navigation.runtime.rememberNavBackStack
import cn.enaium.compencil.navigation.scene.DialogProperties
import cn.enaium.compencil.navigation.scene.DialogSceneStrategy
import cn.enaium.compencil.navigation.scene.SinglePaneSceneStrategy
import cn.enaium.compencil.navigation.ui.NavDisplay
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.ui.Column
import cn.enaium.compencil.ui.HorizontalArrangement
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.Row
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.VerticalArrangement
import cn.enaium.compencil.ui.fillMaxSize
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.padding
import cn.enaium.compencil.ui.weight

internal data object Home : NavKey
internal data class Details(val id: Int) : NavKey
internal data object AboutDialog : NavKey

/** A runnable Navigation sample with a home screen, detail screen and dialog overlay. */
@Composable
fun NavigationSample() {
    MaterialTheme {
        NavigationSampleContent(rememberNavBackStack(Home))
    }
}

@Composable
internal fun NavigationSampleContent(backStack: NavBackStack<NavKey>) {
    val provider = entryProvider<NavKey> {
        entry(Home) {
            HomeScreen(
                stackSize = backStack.size,
                onOpenDetails = { backStack.add(Details(id = 42)) },
                onOpenDialog = { backStack.add(AboutDialog) },
            )
        }
        entry<Details> { details ->
            DetailsScreen(
                details = details,
                stackSize = backStack.size,
                onBack = { backStack.removeLastOrNull() },
                onOpenDetails = { backStack.add(Details(details.id + 1)) },
                onOpenDialog = { backStack.add(AboutDialog) },
            )
        }
        entry(
            AboutDialog,
            metadata = DialogSceneStrategy.dialog(
                DialogProperties(containerColor = MaterialTheme.colorScheme.surface),
            ),
        ) {
            AboutDialogContent(onClose = { backStack.removeLastOrNull() })
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        NavDisplay(
            backStack = backStack,
            modifier = Modifier.fillMaxSize(),
            onBack = { backStack.removeLastOrNull() },
            sceneStrategies = listOf(DialogSceneStrategy(), SinglePaneSceneStrategy()),
            entryProvider = provider,
        )
    }
}

@Composable
private fun HomeScreen(
    stackSize: Int,
    onOpenDetails: () -> Unit,
    onOpenDialog: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Compencil Navigation") })
        },
    ) { _ ->
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = VerticalArrangement.spacedBy(20.dp),
        ) {
            Column(verticalArrangement = VerticalArrangement.spacedBy(8.dp)) {
                Text(
                    "Navigation sample",
                    style = MaterialTheme.typography.headlineMedium,
                )
                Text(
                    "A back stack driven by NavDisplay.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = VerticalArrangement.spacedBy(8.dp),
                ) {
                    Text("Home", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Back stack depth: $stackSize",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        "Open a detail screen or show a dialog entry. " +
                            "System back pops the same stack.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Button(
                onClick = onOpenDetails,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Open details")
            }
            OutlinedButton(
                onClick = onOpenDialog,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Show about dialog")
            }

            Text(
                "The dialog is a NavEntry with DialogSceneStrategy metadata. " +
                    "It renders above the current scene without replacing it.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DetailsScreen(
    details: Details,
    stackSize: Int,
    onBack: () -> Unit,
    onOpenDetails: () -> Unit,
    onOpenDialog: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Details") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { _ ->
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = VerticalArrangement.spacedBy(20.dp),
        ) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = VerticalArrangement.spacedBy(8.dp),
                ) {
                    Text(
                        "Detail destination",
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    Text("key = Details(id = ${details.id})")
                    Text(
                        "Back stack depth: $stackSize",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Button(
                onClick = onOpenDialog,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Open about dialog")
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = HorizontalArrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = onBack,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Pop detail")
                }
                Button(
                    onClick = onOpenDetails,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Push detail")
                }
            }
        }
    }
}

@Composable
private fun AboutDialogContent(onClose: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = VerticalArrangement.spacedBy(16.dp),
    ) {
        Text(
            "About this sample",
            style = MaterialTheme.typography.headlineSmall,
        )
        Text(
            "This destination is a NavEntry with dialog metadata. " +
                "DialogSceneStrategy renders it above the current screen, " +
                "and Back dismisses only the dialog.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Button(
            onClick = onClose,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Close dialog")
        }
    }
}
