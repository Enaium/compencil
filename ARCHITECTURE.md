# Compencil Architecture

Compencil is organized as a strict dependency stack. A layer may depend on the
layers below it, never on a layer above it, and third-party engines are kept at
the infrastructure boundary.

```text
samples / applications
        │
design systems        material3   fluent2
        │
foundation            Box Row Column Text Image Canvas Scroll Icons …
        │
ui                    tree · layout · modifiers · input · focus · semantics
        │
graphics              display list · paths · brushes · images · text contracts
        │
renderer              Renderer contract · SoftwareRenderer
        │
platform contracts    Window · ApplicationHost · input mapping
        │
platform hosts        platform-sdl (SDL3)   platform-web (DOM/Canvas)
        │
infrastructure        sdl-kmp              thorvg-kmp
```

`runtime` is orthogonal to rendering: `ui`, `graphics`, and `renderer` depend on
the runtime's snapshot and composition primitives, but the runtime never imports
a renderer, a windowing API, or a design system.

## 1. Runtime and composition

The runtime provides:

- `SnapshotState` / `mutableStateOf` with per-composition read observation.
- A slot table owned by `Composer`. Slots are positional; `remember` keys allow
  explicit identity, and `key(...)` reorders retained nodes.
- `Recomposer` with a scope queue and a frame clock. State writes mark the scope
  that observed the state as dirty. Recomposer re-executes dirty scopes before
  the next measure/layout/draw pass.
- Composition locals with static and dynamic variants.
- Effects (`LaunchedEffect`, `DisposableEffect`, `SideEffect`) and derived state.

`UiComposition` owns the root scope and retained tree. The K2 IR plugin groups
each composable call by source location and loop occurrence. Explicit `key`
groups follow the supplied identity. Named non-inline functions keep their
exported signatures and pass a `Composer` to a generated local implementation.

For eligible top-level scalar-input `Unit` functions, the runtime tracks reads,
inputs, and local bindings. An unchanged UI group replays the siblings it emitted
on the previous pass. If the parent cursor or the nodes' emission versions differ,
the body runs again. A state read invalidates the generated group and schedules
its nearest explicit UI scope so node emission runs with an active parent.

`rememberSaveable` registers a value provider at a keyed node and slot address.
A registry snapshot detaches lists and maps and records the latest field values.
A `Saver` converts application types to portable data. Lazy containers keep
one `SaveableStateHolder` per container, allowing an edited item to move to a
different grid line or leave the viewport while its effects are disposed.

The host reconciles the retained tree by node tag, key and position.

- same tag, same key, same position → reuse node and update its properties;
- explicit key moved → reuse node at the new position;
- missing node → dispose it and its descendants;
- new node → create it and compose its children.

## 2. Retained UI tree

`UiNode` is the retained base type. Every node stores:

- tag, key, parent, and children;
- modifier chain;
- measure/placement geometry (`x`, `y`, `absoluteX/Y`, `contentX/Y`, size);
- layout direction and density inherited from the composition.

Concrete nodes:

| Node | Purpose |
| --- | --- |
| `LayoutNode` | Generic measure policy; used by `Box`, `Row`, `Column`, `Spacer`, and custom layouts |
| `TextNode` | Measures and draws a `TextLayout` |
| `ImageNode` | Measures an image and draws it with a content scale |
| `CanvasNode` | Runs arbitrary display-list drawing code |
| `BasicTextFieldNode` | Editable text, caret, focus, and text input |
| `ExternalSurfaceNode` | Displays frames from an `ExternalFrameSource`; owns leases and emits draw-only invalidations |

The tree is the source of truth for layout, hit-testing, focus order, and
semantics. Display lists are derived from the retained tree; `UiComposition`
caches the last immutable display list until layout, draw, or frame
invalidation requires a rebuild.

## 3. Measure, place, draw

A frame runs these phases on the UI thread:

1. **Recompose** dirty scopes (state, composition locals, effects).
2. **Measure** the root with `Constraints.fixed(width, height)`. Each node runs
   its modifier chain from outermost to innermost, then invokes its measure
   policy. Layout modifiers can shrink constraints, apply padding, or clamp size.
3. **Place** nodes using the resulting `Placeable` data. Absolute coordinates
   are computed during placement for hit-testing and drawing.
4. **Draw** the tree into a `DisplayListBuilder` when layout or draw invalidation
   requires a new list; otherwise reuse the cached immutable display list.
5. **Consume** the immutable display list in a renderer, then present.

The SDL host schedules monotonic frame deadlines using the current display mode.
It refreshes the period when the window moves to another display or the mode
changes, and uses 60 Hz when the driver supplies no rate. Browser hosts receive
their frame timestamps from `requestAnimationFrame`.

Lazy lists, packed grids and staggered grids describe data in intervals. Default
spans map directly from item indices to lines. Custom spans pack runs on demand,
including the spans before a distant scroll target. The layout measures visible
items and a bounded prefetch window in the direction of travel. Unseen extents
start from an estimate. Actual extents determine spacing and the end boundary.
Dragging and flinging share the same scroll state. A new gesture or explicit
scroll cancels the previous fling.

Layout policies are deliberately simple and deterministic:

- `Box`: children measured with loosened constraints; node size is the maximum
  child size constrained by the incoming constraints.
- `Row`: non-weighted children measured along the main axis; weighted children
  divide the remaining bounded main-axis space. Main size is the sum of children
  (or the consumed weight space); cross size is the tallest child.
- `Column`: the vertical dual of `Row`.
- `FlowRow`/`FlowColumn`: children are measured once along the unbounded cross
  axis, grouped into lines by the available main-axis size, then each line is
  arranged with its own arrangement. Intrinsic flow measurement is not
  implemented.
- Scroll containers measure their content with an infinite main-axis constraint,
  clamp to the viewport, and translate content by the scroll offset. A pointer
  drag and a wheel delta both update the same scroll state; pointer movements
  carry the real previous position so drag deltas are not lost.

Modifiers run as a chain. Layout modifiers participate in measure; draw and
pointer modifiers are applied during their respective passes. This is why an
animation that only changes alpha or translation can stay in the draw/placement
stage in future releases.

## 4. Display list and renderers

`DisplayList` is an immutable list of sealed `DrawCommand`s:

- rectangles, rounded rectangles, circles, paths, lines, borders;
- text runs with a pre-rasterized coverage mask;
- images with source/destination rectangles;
- external frames with borrowed GPU or CPU handles, orientation/color metadata,
  and optional synchronization hooks;
- shadows, rectangular and arbitrary-path clips, transforms, alpha groups and
  offscreen graphics layers with filters.

Commands carry resolved brushes and colors. Gradients are sampled at draw time
(or at mesh/vertex generation for the SDL renderer), so no UI node retains a
mutable painting object.

### `SoftwareRenderer`

A common-Kotlin scanline rasterizer. It implements:

- convex/concave path fill with nonzero and even-odd rules;
- anti-aliased edges via coverage accumulation;
- linear and radial gradients;
- clipping, transforms, and alpha groups;
- text tinting from alpha masks;
- image scaling and blending.

It is the reference implementation used for screenshot fixtures and for
platforms without a GPU path. Performance is secondary to determinism.

### Desktop and browser GPU devices

The SDL host prefers Metal on Apple platforms and Vulkan elsewhere. The Vulkan
and Metal paths use SDL_GPU command buffers, sampled source images, a graphics
pipeline, and a color target that
is blitted to the swapchain. The GL paths use a desktop GL or GLES 3 context.
The backend probe reads pixels from the actual color target, mutates an image,
resizes the window, and checks a second frame before presentation. A software
backend presents the reference renderer's pixels when selected. Solid
rectangles use instanced batches; rounded shapes, borders, images, text masks
and uniform-scale transformed primitives have specialized SDL_GPU pipelines.
The large generic and layer shaders compile lazily on first use, and small icon
paths rasterize to cached coverage masks on first sighting instead of forcing
the general shader during startup.

The browser host tries WebGPU and then WebGL2. Both consume the same display
list. Geometry and glyph masks go to the active device. Canvas 2D presents the
reference framebuffer while an adapter is unavailable. Keeping the input canvas
separate from the GPU canvas preserves the editor and accessibility tree during
device or context replacement.

### Offscreen external frames

`ExternalSurface` embeds frames produced outside the composition tree (video
players, cameras, WebViews, or GPU renderers). A new frame publishes through an
`ExternalFrameSource` and emits `DrawCommand.DrawExternalFrame`; the caller does
not recompose. `OffscreenFramePool` keeps reusable slots with latest-frame-wins
ownership, reference-counted leases, and a default three-slot minimum so a
producer can render ahead of the consumer. Size or rotation metadata changes
trigger layout; frame updates alone invalidate drawing.

GPU handles carry a backend tag. The OpenGL renderer samples
`ExternalImageHandle.OpenGl` texture ids directly, and
`OpenGlOffscreenFramePool` allocates RGBA8 texture/FBO slots with per-slot GL
fence synchronization so a producer waits for consumer submission before
reusing a slot. CPU handles take the ordinary image path on software, SDL, and
web renderers. Vulkan, Metal, and D3D11 handles are typed descriptors reserved
for future backend import; unsupported backends and CPU-rasterization fallbacks
skip non-CPU handles rather than reading them back.

## 5. Animation

Animations are frame-driven and write snapshot state, so the ordinary
recomposition and measure passes consume their values. `AnimatableFloat` and
the `animate*AsState` helpers suspend on the injected `MonotonicFrameClock`.
`AnimatedVisibility` keeps content composed until its exit completes. A reversal
starts at the displayed opacity and offset. `Crossfade` keys layers by target
state and retains their current opacity and paint order when interrupted.
`updateTransition` coordinates properties with separate durations on the same
clock. A retarget starts at the displayed values. `animateContentSize` measures
the target child and reports the interpolated size to its parent so siblings
move on intermediate frames. Overlay and control components may keep an
animation `State` and read it inside `graphicsLayer` or `drawBehind` so fades,
scales, scrims and state layers update without recomposing their content;
state-backed popup anchors are read during popup measurement in the same way.

## 6. Input, focus, and semantics

`InputDispatcher` transforms pointer events into hit-tested node paths:

- pointer press/release/click, move, scroll, and hover;
- focus traversal and keyboard events;
- preedit, selection, cancellation, and committed text routed to the focused field;
- semantics with stable IDs, bounds, action callbacks, selection and focus.

Pointer drags update scroll offsets. Wheel input propagates from the innermost
scroll modifier toward its ancestors along each axis until the delta is consumed.
A vertical wheel also scrolls a standalone horizontal viewport. Positive deltas
move toward the end of the content. A modal subtree owns hit testing, tab order,
and accessibility actions until it is dismissed. Browser hosts mirror semantics
into DOM controls. Apple Native hosts expose AppKit or UIKit accessibility elements.

### Back dispatch

Back is a window-scoped runtime capability; it is not a navigation stack.
`UiComposition` owns a `BackDispatcher` alongside its input dispatcher. A
`BackHandler` registers an entry for its composition lifetime and the most
recently registered enabled entry is consulted first, so dialogs, drawers, and
screen-local handlers naturally outrank navigation and application handlers.
Navigation libraries consume the same `BackHandlerEntry`/`BackDispatcher`
contract without being imported by the runtime.

`UiComposition.dispatchBack` first dismisses an active modal, then dispatches
through the handler chain. Keyboard Escape uses the same path after focused-node
handling, so desktop and browser hosts need no separate back stack. Android
Activity back is enqueued through `PlatformBackBridge` and executed on the SDL
event-loop thread; the callback posts the platform default back only when no
handler consumed the event. The IME remains platform-owned: Android checks the
IME inset before dispatching, and focused-field key handling runs before the
handler chain.

`BackEvent` also carries predictive gesture progress, edge, and touch position.
`PredictiveBackHandler` sessions are captured by the dispatcher so started,
progressed, cancelled, and committed events always target one handler. The
platform gesture bridge is opt-in; without it, platforms use a completed
`dispatchBack`.

## 7. Text

`TextEngine` is a graphics-level contract: text + style + constraints →
`TextLayout` (lines, metrics, and an ARGB coverage mask). This keeps text out of
the renderer ABI.

- `BitmapTextEngine` supplies deterministic 8×8 glyphs for screenshots and
  hosts without a font engine. Browser hosts prefer Canvas 2D system fonts.
- `HarfBuzzTextEngine` (JVM, Android JVM and native desktop) shapes through the
  local `cn.enaium.harfbuzz` binding, resolves a platform fallback face chain,
  and rasterizes outlines returned by HarfBuzz's draw API (TrueType and CFF)
  into the same mask contract. `loadDesktopTextEngine()` selects it on JVM and
  native desktops; `loadAndroidHarfBuzzTextEngine()` exposes it as an Android
  opt-in while `AndroidTextEngine` remains the platform default.
- `ThorVgTextEngine` remains the native/Web fallback that registers font bytes
  with ThorVG and rasterizes real glyphs.
- `CanvasTextEngine` uses the browser's installed fonts and shaping machinery,
  with whole-grapheme wrapping in browsers that provide `Intl.Segmenter`. It
  produces white coverage masks for the software and GPU renderers.
- Text engines remain injectable through `LocalTextEngine`; a future FreeType
  raster backend can replace the coverage-mask producer without changing
  `Text`, layout policies, or renderers.

Text is measured with the current density and layout direction. Masks are
tinted by the renderer; the engine never needs to know the final text color.

## 8. Threading

The implementation has one UI driver per recomposer: composition, measure,
layout, draw, and event dispatch run on the host's UI thread. SDL calls are made
on that thread. The display list is immutable, so a dedicated render thread can
consume it without sharing mutable Kotlin UI objects.

Snapshot state is safe to read and mutate from a background thread. The current
snapshot, active composer/locals, and composition read observer are
thread-local; global state commits are serialized; observer registration and
recomposer invalidation queues are thread-safe. A background write invalidates
the owning UI scopes and the next frame recomposes them. Nested snapshots are
thread-confined and merge into their parent; applying a top-level snapshot
returns a conflict when a state changed concurrently. Full Compose multi-version
merge/retry semantics for multiple writers remain future work.
External frame producers on background threads queue listener notifications
through `UiComposition.externalFrameDispatcher`; the default queue is drained at
the start of `UiComposition.render`, and hosts with a custom render loop can
install a dispatcher that wakes their loop instead.

## 9. Extension points

- **Design systems** depend on foundation and UI only. They must not be imported
  by foundation or UI.
- **Renderers** implement `Renderer` and consume `DisplayList`; they must not
  import UI nodes.
- **Text engines** implement `TextEngine` and can be injected through
  `LocalTextEngine`.
- **Window hosts** implement `ApplicationHost` and map native input into
  `PointerEvent`/`KeyEvent`. Platform hosts own their event loops.
- **ThorVG** is used only for asset and text rasterization; it is not the UI
  scene renderer.
