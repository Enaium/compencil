# Architecture Decision Records

Each record captures a decision that constrains the rest of the framework. New
records are appended; superseded records are marked as such rather than deleted.

## ADR-001: Build an independent runtime instead of embedding Compose

**Status:** accepted (2026-12)

**Context.** The goal is a Compose-style framework with its own compiler,
runtime, renderer, and design systems, free of Skia and AndroidX ABI
dependencies.

**Decision.** Compencil owns snapshot state, composition, slot reconciliation,
UI nodes, layout, input, and display lists. `@Composable` is a Compencil
annotation. Public APIs use Compose's declarative *semantics* but not its package
names or internal ABI.

**Consequences.** The framework can evolve independently and run on targets
without AndroidX. It must implement and test its own recomposition and
compiler tooling; parity with Compose internals is not assumed.

## ADR-002: Keep SDL3 and ThorVG below the UI layer

**Status:** accepted

**Context.** Window/input and vector/text infrastructure could otherwise leak
into runtime and component APIs.

**Decision.** SDL-kmp is imported only by `platform-sdl`; ThorVG-kmp only by
`thorvg`. UI code talks to `ApplicationHost`, `Renderer`, and `TextEngine`
contracts.

**Consequences.** A native Vulkan backend, a different window system, or a
different text engine can be added without changing components. Platform hosts
must map input and present frames themselves.

## ADR-003: Display lists are the renderer boundary

**Status:** accepted (extended by ADR-011)

**Context.** Retained UI nodes cannot be shared with renderer threads or native
backends without a deep, unstable ABI.

**Decision.** Every frame produces an immutable `DisplayList` of resolved draw
commands. Renderers consume commands only. Text is delivered as an alpha mask;
images as immutable pixel buffers; paths as immutable recorded geometry.

**Consequences.** Renderers are replaceable and can run on another thread later.
Display-list commands must remain renderer-expressible; no renderer-specific
objects appear in commands, except for the explicit borrowed external-frame
handles governed by ADR-011.

## ADR-004: Ship a deterministic CPU renderer as the reference

**Status:** accepted

**Context.** GPU paths are unavailable in most CI environments, and screenshot
tests need stable pixels.

**Decision.** `SoftwareRenderer` is a first-class backend on every target, not a
test mock. It implements the display-list contract (path fills, gradients,
clipping, alpha, masks, image scaling).

**Consequences.** Layout/draw bugs can be distinguished from GPU bugs. The CPU
renderer's performance is not the product target, but its output is a golden
reference.

## ADR-005: Use SDL's accelerated renderer before native command backends

**Status:** superseded for the default host by the device backends described in ARCHITECTURE.md

**Context.** The roadmap requires Vulkan by default, plus OpenGL/GLES, while the
display-list API and UI must be usable immediately.

**Decision.** `SdlDisplayListRenderer` submits meshes and textures to SDL's
accelerated renderer, which selects Vulkan, Metal, or OpenGL/GLES. The
`renderer` contract remains the long-term boundary for dedicated Vulkan/GL
backends.

**Consequences.** The framework has a real GPU path early. Some advanced
features are approximations until native backends exist: rounded clipping is
rectangular in SDL, transforms are applied to geometry but not text rotation,
and path fills are triangulated via a star-shaped fan.

## ADR-006: Make text a pluggable engine with a deterministic default

**Status:** accepted

**Context.** Without Skia, glyph shaping and rasterization are separate problems;
shipping a font and a full shaper on every target from day one would block the
rest of the framework.

**Decision.** `TextEngine` returns `TextLayout` with lines and an ARGB coverage
mask. The default `BitmapTextEngine` is deterministic and font-free.
`ThorVgTextEngine` supplies real fonts through ThorVG. JVM clients can select
`HarfBuzzTextEngine`, which shapes through the local `cn.enaium.harfbuzz`
binding, resolves a platform face fallback chain, and extracts TrueType/CFF
outlines through HarfBuzz's draw API while producing the same coverage-mask
contract. JVM and native desktop select it automatically; Android exposes an
opt-in loader and keeps its platform engine as the default. Applications inject
an engine via `LocalTextEngine`.

**Consequences.** Components are text-engine agnostic. The JVM desktop engine
uses HarfBuzz on JVM and native desktops; Android JVM can opt into the HarfBuzz
engine but defaults to its platform shaper; iOS uses its platform shaper, native
ThorVG remains an explicit fallback, and browser targets use Canvas shaping. Caret/line
metadata for all real-font engines remains approximate until a broader shaper
backend lands on every target.

## ADR-007: Use explicit composition scopes in 0.1.x

**Status:** superseded for plugin-enabled compilations by the K2 lowering described in ARCHITECTURE.md

**Context.** A full Compose compiler plugin (FIR signature changes, hidden
composer parameters, groups, skip logic, and cross-module metadata) is a large
independent project. The runtime needs to be exercised end-to-end first.

**Decision.** `@Composable` is a declaration marker in `0.1.x`. Components that
own content compose it into a restart scope attached to their UI node. State
reads invalidate that scope. Recomposition reconciles nodes by position, tag,
and explicit keys.

**Consequences.** The API, tree, layout, and renderers are testable now, and
there is a working end-to-end vertical slice. Recomposition granularity is
coarser than Compose's, composable calls outside scopes are not rejected by the
compiler, and code that depends on skip behavior will not get it yet. ADR-001's
compiler work must add groups and restartable calls without changing the
component API.

## ADR-008: Virtualize lazy layouts through a measured composition window

**Status:** accepted (2026-12)

**Context.** Compose-style lazy layouts need to compose only visible items, but
the 0.1.x runtime has no subcomposition API and no compiler-generated groups.

**Decision.** A lazy composable reads the first visible index, scroll offset,
measured viewport, and an item-height cache, then composes a window plus
overscan into its node's content scope. The measure policy records actual sizes,
publishes visible-item information, and increments a version state when the
window or measurements need another pass. Rows of a grid are composed through
the same lazy column, with cells grouped by a row.

**Consequences.** Lists and grids dispose off-screen subtrees and retain their
saveable fields by item key. The current policy supports horizontal and vertical
grids, custom spans, bounded directional prefetch, and frame-driven fling.
Measured extents determine the end bound. Seeking through a run of custom spans
may require evaluating the spans before the requested item.

## ADR-009: Implement dialogs and snackbars as retained-tree overlays

**Status:** accepted

**Context.** The host layer has no native popup-window abstraction, but Material
dialogs, menus, and snackbars must be usable now.

**Decision.** `Dialog`, `AlertDialog`, and `SnackbarHost` compose full-size
overlays in the retained tree. The caller places them after page content in a
root-sized box. A scrim consumes pointer input; snackbars animate in and out
with `AnimatedVisibility`.

**Consequences.** Overlays are bounded by their parent. The topmost modal owns
focus, pointer input, and accessibility actions. The invoking control regains
focus after dismissal when it still belongs to the tree.

## ADR-010: Dispatch back at the window boundary, not in navigation

**Status:** accepted (2026-12)

**Context.** Back intents are generated by Android's system back, Escape, and
future predictive gestures. A navigation stack cannot be the only consumer:
dialogs, drawers, and text editors need to consume back before navigation, and
an application without a navigation library still needs back behavior.

**Decision.** `UiComposition` owns a `BackDispatcher`. Composition-scoped
`BackHandler` entries are registered in order and run from the most recent
enabled entry to the oldest. Active modals are dismissed before the chain.
`BackEvent` and `PredictiveBackHandler` model gesture progress, cancellation,
and commit without introducing routes. `BackDispatcher` is window-scoped, never
a process singleton.

Platform hosts enqueue back through `PlatformBackBridge`; the actual
composition mutation runs on the window event-loop thread. Android posts the
default Activity behavior back to its UI thread only when the chain rejects the
event. Browser history and Escape both route through the same back dispatcher.

**Consequences.** A future navigation library registers one entry and needs no
changes to the runtime. Handler lookup is bounded by the number of enabled
handlers and biased toward the most recent entry; the current 1000-handler
benchmark is sub-microsecond for a full rejection scan. Predictive back requires
each platform bridge to forward start/progress/cancel/commit. Android JVM uses
`OnBackAnimationCallback`; Android Native samples export `nativeBackPhase` and
`CompencilNativeActivity` forwards the four phases. `WebApplicationHost` wires
browser `popstate` back through the dispatcher before allowing history to exit;
desktop Escape continues to use the same chain.

## ADR-011: Pass external frames as borrowed versioned handles

**Status:** accepted (2026-12)

**Context.** Video, camera, WebView, and GPU offscreen producers already own
textures or bitmaps that should reach the UI without a per-frame CPU copy or
recomposition, while renderer APIs must stay portable across JVM, native, and
web targets.

**Decision.** `DisplayList` adds `DrawExternalFrame` carrying an `ExternalFrame`
with `OffscreenFrameInfo` metadata and a sealed `ExternalImageHandle`. Handles
name a backend (`OpenGl`, `Vulkan`, `Metal`, `D3D11`, `Cpu`, or `Custom`) and
are borrowed for the frame while an `ExternalFrameLease` is held.
`OffscreenFramePool` supplies reusable latest-frame-wins slots; OpenGL slots
include framebuffer ids and per-slot `ExternalTextureSync` fences. Renderers
sample supported handles directly (OpenGL renderers use zero-copy texture
binds) and skip unsupported non-CPU handles; CPU handles use the normal image
path.

**Consequences.** Frame updates invalidate rendering without changing
composition, and producers can publish off the UI thread through the external
frame dispatcher. API and backend support for Vulkan, Metal, and D3D11 import,
YUV/HDR conversion, and CPU readback is explicitly deferred; consumers must
release leases and respect backend fence/reuse contracts.

## ADR-012: Read overlay and control animation state in the draw phase

**Status:** accepted (2026-12)

**Context.** Popup, menu, dialog, toast, focus/state-layer, and selection
control transitions can animate for 90–180 ms. Reading their animation
`State.value` during composition recomposes the component and its children on
every frame, which adds send/recomposition overhead when Android overlays open
and under the `SC-013` overlay stress scenario.

**Decision.** Components keep only discrete state (`expanded`, `focused`,
`checked`, `selected`) in composition and pass animation `State<Float>` or
`State<Color>` into `graphicsLayer` or `drawBehind` modifiers, using
`CompositingStrategy.ModulateAlpha` for fades. `PopupProperties` accepts
`scrimAlphaState`; state-backed anchors
(`rememberPopupPositionProvider(State<Rect>)`, Material
`DropdownMenu(anchor: State<Rect>)`) are read during popup measurement.

**Consequences.** Fades, scale, scrim progress, focus rings and state layers
invalidate draw without recomposing content. Modifier order and clip semantics
must match the previous composition-driven versions, and animations that
affect layout or semantics remain composition-driven.
