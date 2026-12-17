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

package cn.enaium.compencil.samples.material

import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.material3.AlertDialog
import cn.enaium.compencil.material3.Badge
import cn.enaium.compencil.material3.Button
import cn.enaium.compencil.material3.Checkbox
import cn.enaium.compencil.material3.CircularProgressIndicator
import cn.enaium.compencil.material3.Dialog
import cn.enaium.compencil.material3.LinearProgressIndicator
import cn.enaium.compencil.material3.MaterialTheme
import cn.enaium.compencil.material3.OutlinedButton
import cn.enaium.compencil.material3.Snackbar
import cn.enaium.compencil.material3.SnackbarData
import cn.enaium.compencil.material3.SnackbarDuration
import cn.enaium.compencil.material3.SnackbarHost
import cn.enaium.compencil.material3.Surface
import cn.enaium.compencil.material3.TextButton
import cn.enaium.compencil.material3.rememberSnackbarHostState
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.runtime.rememberCoroutineScope
import cn.enaium.compencil.ui.Column
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.Row
import cn.enaium.compencil.ui.SemanticsRole
import cn.enaium.compencil.ui.Spacer
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.height
import cn.enaium.compencil.ui.padding
import cn.enaium.compencil.ui.semantics
import cn.enaium.compencil.ui.width
import kotlinx.coroutines.launch

internal val materialFeedbackEntries = listOf(
    GalleryEntry("Badges", GalleryCategory.Feedback, GalleryArt.Badge,
        "Track unread updates with a dot badge and a numbered badge.", listOf("Badge")) { UpdateBadges() },
    GalleryEntry("Progress indicators", GalleryCategory.Feedback, GalleryArt.Progress,
        "Follow the same transfer with linear and circular indicators as the total becomes known.",
        listOf("LinearProgressIndicator", "CircularProgressIndicator")) { TransferProgress() },
    GalleryEntry("Dialogs", GalleryCategory.Feedback, GalleryArt.Dialog,
        "Choose a walking route in a custom dialog or clear it with a confirmation alert.",
        listOf("Dialog", "AlertDialog")) { RouteDialogs() },
    GalleryEntry("Snackbars", GalleryCategory.Feedback, GalleryArt.Snackbar,
        "Dismiss a message, undo a saved pin or let a hosted snackbar expire.",
        listOf("Snackbar", "SnackbarData", "SnackbarHost", "SnackbarHostState", "rememberSnackbarHostState", "SnackbarDuration")) {
        PinSnackbars()
    },
)

@Composable
private fun UpdateBadges() {
    val unread = remember { mutableStateOf(2) }
    SampleGroup("Dot") {
        Row(verticalAlignment = Alignment.Center) {
            Text(if (unread.value > 0) "New activity" else "No new activity")
            if (unread.value > 0) {
                Spacer(Modifier.width(8.dp))
                Badge(Modifier.semantics { label = "Unread activity" })
            }
        }
    }
    SampleGroup("Number") {
        Row(verticalAlignment = Alignment.Center) {
            Text("Inbox")
            if (unread.value > 0) {
                Spacer(Modifier.width(8.dp))
                Badge(Modifier.semantics { label = "${unread.value} unread updates" }) {
                    Text(if (unread.value > 99) "99+" else unread.value.toString(), style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        Button({ unread.value++ }) { Text("Receive update") }
        TextButton({ unread.value = 0 }, enabled = unread.value > 0) { Text("Mark all as read") }
    }
}

@Composable
private fun TransferProgress() {
    val transferred = remember { mutableStateOf(1) }
    val known = remember { mutableStateOf(true) }
    val progress = if (known.value) transferred.value / 4f else null
    val status = if (known.value) "${transferred.value} of 4 files" else "Total unknown"
    SampleGroup("Linear") {
        LinearProgressIndicator(modifier = Modifier.semantics {
            label = "Linear progress"
            stateDescription = status
        },
            progress = progress)
    }
    SampleGroup("Circular") {
        CircularProgressIndicator(modifier = Modifier.width(40.dp).height(40.dp).semantics {
            label = "Circular progress"
            stateDescription = status
        }, progress = progress)
        SampleNote(status)
        Row(verticalAlignment = Alignment.Center) {
            Checkbox(known.value, { known.value = it }, Modifier.semantics { label = "Show file total" })
            Spacer(Modifier.width(8.dp))
            Text("Show file total")
        }
        Button({ transferred.value = (transferred.value + 1) % 5 }, enabled = known.value) {
            Text(if (transferred.value == 4) "Start again" else "Transfer next file")
        }
    }
}

@Composable
private fun RouteDialogs() {
    val route = remember { mutableStateOf("Riverside") }
    val showPicker = remember { mutableStateOf(false) }
    val confirmClear = remember { mutableStateOf(false) }
    SampleNote(if (route.value.isEmpty()) "No route selected" else "Selected route: ${route.value}")
    SampleGroup("Dialog") {
        Button(onClick = { showPicker.value = true }) { Text("Choose a route") }
        if (showPicker.value) {
            RoutePicker({ showPicker.value = false }) { choice ->
                route.value = choice
                showPicker.value = false
            }
        }
    }
    SampleGroup("Alert dialog") {
        OutlinedButton(
            onClick = { confirmClear.value = true },
            enabled = route.value.isNotEmpty(),
        ) { Text("Clear route") }
        if (confirmClear.value) {
            AlertDialog(
                onDismissRequest = { confirmClear.value = false },
                title = { Text("Clear route?") },
                text = { Text("Remove ${route.value} from your itinerary?") },
                confirmButton = {
                    TextButton({
                        route.value = ""
                        confirmClear.value = false
                    }) { Text("Clear") }
                },
                dismissButton = {
                    TextButton({ confirmClear.value = false }) { Text("Keep") }
                },
            )
        }
    }
}

@Composable
private fun RoutePicker(close: () -> Unit, choose: (String) -> Unit) {
    Dialog(onDismissRequest = close, modifier = Modifier.semantics {
        role = SemanticsRole.Dialog
        label = "Choose a route"
    }) {
        Surface(modifier = Modifier.padding(16.dp).width(288.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = MaterialTheme.shapes.extraLarge, shadowElevation = 6.dp) {
            Column(Modifier.padding(20.dp)) {
                Text("Choose a route", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(12.dp))
                TextButton({ choose("Riverside") }) { Text("Riverside") }
                TextButton({ choose("Coast path") }) { Text("Coast path") }
                TextButton(close) { Text("Cancel") }
            }
        }
    }
}

@Composable
private fun PinSnackbars() {
    val visible = remember { mutableStateOf(true) }
    val host = rememberSnackbarHostState()
    val scope = rememberCoroutineScope()
    val count = remember { mutableStateOf(0) }
    SampleGroup("Standalone") {
        if (visible.value) {
            Snackbar(data = SnackbarData("Map ready", withDismissAction = true), onDismiss = { visible.value = false })
        } else {
            OutlinedButton({ visible.value = true }) { Text("Show message") }
        }
    }
    SampleGroup("Snackbar host") {
        SampleNote("Saved pins: ${count.value}")
        Button({
            count.value++
            scope.launch {
                host.showSnackbar("Pin saved", actionLabel = "Undo", duration = SnackbarDuration.Short) { count.value-- }
            }
        }) { Text("Save a pin") }
        TextButton({
            scope.launch {
                host.showSnackbar("Saved pins: ${count.value}", withDismissAction = true, duration = SnackbarDuration.Indefinite)
            }
        }) { Text("Show pin count") }
        SnackbarHost(host)
    }
}
