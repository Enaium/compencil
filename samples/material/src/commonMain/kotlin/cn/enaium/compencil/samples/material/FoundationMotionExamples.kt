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

import cn.enaium.compencil.animation.AnimatableFloat
import cn.enaium.compencil.animation.AnimatedVisibility
import cn.enaium.compencil.animation.Crossfade
import cn.enaium.compencil.animation.EaseOutEasing
import cn.enaium.compencil.animation.FastOutSlowInEasing
import cn.enaium.compencil.animation.LinearEasing
import cn.enaium.compencil.animation.animateColorAsState
import cn.enaium.compencil.animation.animateContentSize
import cn.enaium.compencil.animation.animateDpAsState
import cn.enaium.compencil.animation.animateFloatAsState
import cn.enaium.compencil.animation.animateIntAsState
import cn.enaium.compencil.animation.fadeIn
import cn.enaium.compencil.animation.fadeOut
import cn.enaium.compencil.animation.slideInVertically
import cn.enaium.compencil.animation.slideOutVertically
import cn.enaium.compencil.animation.spring
import cn.enaium.compencil.animation.tween
import cn.enaium.compencil.animation.updateTransition
import cn.enaium.compencil.foundation.Icon
import cn.enaium.compencil.foundation.Icons
import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.geometry.lerp
import cn.enaium.compencil.material3.MaterialTheme
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.LaunchedEffect
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Column
import cn.enaium.compencil.ui.HorizontalArrangement
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.Row
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.VerticalArrangement
import cn.enaium.compencil.ui.alpha
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.clipToBounds
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.height
import cn.enaium.compencil.ui.offset
import cn.enaium.compencil.ui.padding
import cn.enaium.compencil.ui.size
import kotlin.math.roundToInt

internal val foundationMotionEntries = listOf(
    GalleryEntry("Animated visibility", GalleryCategory.Motion, GalleryArt.Motion,
        "Show or hide two notices to compare a fade with a vertical slide.",
        listOf("AnimatedVisibility", "EnterTransition", "ExitTransition", "fadeIn", "fadeOut", "slideInVertically", "slideOutVertically"), ::VisibilityExample),
    GalleryEntry("Crossfade", GalleryCategory.Motion, GalleryArt.Motion,
        "Fade between the departure and arrival cards of a route.",
        listOf("Crossfade"), ::CrossfadeExample),
    GalleryEntry("Animated content size", GalleryCategory.Motion, GalleryArt.Motion,
        "Expand trail notes and watch the container ease to the height of its contents.",
        listOf("animateContentSize", "spring"), ::ContentSizeExample),
    GalleryEntry("Animated state values", GalleryCategory.Motion, GalleryArt.Progress,
        "Animate a bar’s width, height, color and numeric readout as its target changes.",
        listOf("animateFloatAsState", "animateDpAsState", "animateColorAsState", "animateIntAsState", "tween", "FastOutSlowInEasing"), ::AnimatedStateExample),
    GalleryEntry("Coordinated transitions", GalleryCategory.Motion, GalleryArt.Motion,
        "Move a trail marker and update its tint, opacity and distance on one timeline.",
        listOf("updateTransition", "Transition", "animateFloat", "animateDp", "animateColor", "animateInt"), ::TransitionExample),
    GalleryEntry("Animatable sequence", GalleryCategory.Motion, GalleryArt.Motion,
        "Replay a two-stage signal that rises at a steady rate and eases back to rest.",
        listOf("AnimatableFloat", "animateTo", "snapTo", "AnimationSpec", "tween", "LinearEasing", "EaseOutEasing"), ::AnimatableExample),
)

private val trailTween = tween(700, FastOutSlowInEasing)
private val trailSpring = spring(650)

@Composable
private fun MotionNotice(text: String, alternate: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    Box(Modifier.fillMaxWidth().background(if (alternate) colors.tertiaryContainer else colors.primaryContainer,
        MaterialTheme.shapes.medium).padding(14.dp)) {
        Text(text, color = if (alternate) colors.onTertiaryContainer else colors.onPrimaryContainer,
            style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun VisibilityExample() {
    val visible = remember { mutableStateOf(true) }
    FoundationAction(if (visible.value) "Hide both notices" else "Show both notices") { visible.value = !visible.value }
    SampleGroup("Fade in and out") {
        Box(Modifier.fillMaxWidth().height(64.dp).clipToBounds()) {
            AnimatedVisibility(visible.value, enter = fadeIn(trailTween), exit = fadeOut(trailTween)) {
                MotionNotice("Trail open")
            }
        }
    }
    SampleGroup("Slide in and out vertically") {
        Box(Modifier.fillMaxWidth().height(64.dp).clipToBounds()) {
            AnimatedVisibility(visible.value, enter = slideInVertically(24.dp, trailTween), exit = slideOutVertically(24.dp, trailTween)) {
                MotionNotice("Bridge open", alternate = true)
            }
        }
    }
}

@Composable
private fun CrossfadeExample() {
    val arrived = remember { mutableStateOf(false) }
    SampleGroup("Route status") {
        Crossfade(arrived.value, Modifier.fillMaxWidth(), trailTween) { destination ->
            MotionNotice(if (destination) "Arrival at Cedar Lake" else "Departure from Pine Grove", alternate = destination)
        }
        FoundationAction(if (arrived.value) "Show departure" else "Show arrival") { arrived.value = !arrived.value }
    }
}

@Composable
private fun ContentSizeExample() {
    val expanded = remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    SampleGroup("Trail notes") {
        FoundationAction(if (expanded.value) "Collapse notes" else "Expand notes") { expanded.value = !expanded.value }
        Column(Modifier.fillMaxWidth().background(colors.secondaryContainer, MaterialTheme.shapes.medium)
            .animateContentSize(trailSpring).padding(14.dp),
            verticalArrangement = VerticalArrangement.spacedBy(8.dp)) {
            Text("Cedar Lake", color = colors.onSecondaryContainer, style = MaterialTheme.typography.titleMedium)
            if (expanded.value) {
                Text("Length · 6 km", color = colors.onSecondaryContainer)
                Text("Climb · 230 m", color = colors.onSecondaryContainer)
                Text("Follow the eastern shore to reach the picnic area.", color = colors.onSecondaryContainer)
            }
        }
    }
}

@Composable
private fun AnimatedStateExample() {
    val full = remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    val width by animateFloatAsState(if (full.value) 0.9f else 0.2f, trailTween)
    val height by animateDpAsState(if (full.value) 32.dp else 12.dp, trailTween)
    val tint by animateColorAsState(if (full.value) colors.tertiary else colors.primary, trailTween)
    val percent by animateIntAsState(if (full.value) 90 else 20, trailTween)
    SampleGroup("Charge level") {
        Box(Modifier.fillMaxWidth().height(56.dp).background(colors.surfaceContainer, MaterialTheme.shapes.medium)
            .padding(horizontal = 10.dp), contentAlignment = Alignment.CenterStart) {
            Box(Modifier.fillMaxWidth(width).height(height).background(tint, MaterialTheme.shapes.small)) {}
        }
        SampleNote("Charge $percent% · bar height ${height.value.roundToInt()} dp")
        FoundationAction(if (full.value) "Set charge to 20%" else "Set charge to 90%") { full.value = !full.value }
    }
}

@Composable
private fun TransitionExample() {
    val atLookout = remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    val trip = updateTransition(atLookout.value)
    val position by trip.animateDp(trailTween) { if (it) 96.dp else 0.dp }
    val opacity by trip.animateFloat(trailTween) { if (it) 1f else 0.7f }
    val tint by trip.animateColor(trailTween) { if (it) colors.tertiary else colors.primary }
    val distance by trip.animateInt(trailTween) { if (it) 800 else 0 }
    SampleGroup("Walk to the lookout") {
        Column(Modifier.fillMaxWidth().background(colors.surfaceContainer, MaterialTheme.shapes.medium).padding(12.dp),
            verticalArrangement = VerticalArrangement.spacedBy(6.dp)) {
            Box(Modifier.fillMaxWidth().height(34.dp)) {
                Icon(Icons.Person, "Walker", Modifier.offset(x = position).size(32.dp).alpha(opacity), tint)
            }
            Text("$distance m from camp", color = colors.onSurface, style = MaterialTheme.typography.labelLarge)
        }
        SampleNote(if (trip.isRunning) "Walking" else if (trip.currentState) "At the lookout" else "At camp")
        FoundationAction(if (atLookout.value) "Return to camp" else "Walk to lookout") { atLookout.value = !atLookout.value }
    }
}

@Composable
private fun AnimatableExample() {
    val strength = remember { AnimatableFloat(0f) }
    val play = remember { mutableStateOf(0) }
    LaunchedEffect(play.value) {
        strength.snapTo(0f)
        strength.animateTo(1f, tween(900, LinearEasing))
        strength.animateTo(0f, tween(1100, EaseOutEasing))
    }
    val level by strength.value
    val colors = MaterialTheme.colorScheme
    SampleGroup("Beacon signal") {
        Row(Modifier.fillMaxWidth().height(72.dp).background(colors.surfaceContainer, MaterialTheme.shapes.medium)
            .padding(10.dp), horizontalArrangement = HorizontalArrangement.spacedBy(4.dp), verticalAlignment = Alignment.BottomStart) {
            for (bar in 1..7) {
                val charge = (level * 7f - (bar - 1)).coerceIn(0f, 1f)
                Box(Modifier.size(12.dp, (8 + bar * 5).dp)
                    .background(lerp(colors.outlineVariant, colors.primary, charge), MaterialTheme.shapes.extraSmall)) {}
            }
        }
        SampleNote("Signal strength ${(level * 100).roundToInt()}%")
        FoundationAction("Replay signal") { play.value++ }
    }
}
