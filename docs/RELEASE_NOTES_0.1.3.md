# Compencil 0.1.3 Developer Preview

Compencil 0.1.3 is a developer-preview release that follows 0.1.2. It expands
Compose 1.13 parity across runtime, layout, input, text, graphics, animation,
and design-system components, closes the follow-up review findings, and moves
graphics layers and Web path clipping onto GPU backends.

## Highlights

- Expanded Compose-style drawing modifiers with `drawBehind`, `drawWithContent`,
  `drawWithCache`, `ContentDrawScope`, `CacheDrawScope`, and `DrawResult`.
  `Modifier.alpha` now clips to its bounds as Compose does, while
  `graphicsLayer` exposes rotation axes, camera distance, ambient/spot shadow
  colors, and a `renderEffect` alias. Arbitrary-outline clip, border, shadow,
  and blur edge treatment follow real paths.
- Interaction feedback is drawable through `Indication.drawIndication`;
  `DefaultIndication` provides a minimal pressed-state overlay. Popups, dialogs,
  menus, sheets, drawers, tooltips, and pickers use the window-level composition
  overlay without `PopupHost` or local overlay slots.
- SDL_GPU (Vulkan/Metal), OpenGL/GLES, WebGL2, and WebGPU render
  `DrawLayer`/`graphicsLayer` content into offscreen textures with premultiplied
  compositing. WebGL2 and WebGPU evaluate arbitrary path-clip records in their
  fragment shaders. Blur kernels are normalized; unsupported layer filters stay
  on isolated per-layer CPU fallbacks, while procedural `Brush.Shader` still
  falls back to the CPU frame renderer on GPU backends.
- Added Compose parity coverage for restart skipping and memoized composable
  lambdas, snapshot collections, movable content, flow/lifecycle bridges,
  intrinsics, Subcompose/Lookahead/BoxWithConstraints, pointer gestures, focus,
  semantics merging, window insets, clipboard, rich text, selection, expanded
  text fields, DrawScope primitives, shader brushes, 4x4 matrices, wide color
  spaces, image decoding, generic `Animatable`, springs, keyframes, infinite
  animations, animated vectors, and shared transitions.
- Expanded Material 3 tokens, components, text-field labels, pickers, menus, and
  expressive controls; completed missing Material and Fluent 2 component
  animation states; stabilized lazy grid scrolling at the end of a list.
- Fixed HarfBuzz/ThorVG text caches, rich-text wrapping and spans, text-field
  IME composition, selection pruning, software layer transforms, shader
  premultiplied alpha and Decal sampling, image decoding metadata, snapshot
  iteration, lifecycle reentrancy, and gesture/focus edge cases.

## Artifacts

Core libraries and `cn.enaium.compencil:compencil-compiler` use the `0.1.3`
version. Utility artifacts remain independently versioned:

- Navigation: `navigationUtilities = 0.1.0`
- Koin: `koinUtilities = 0.1.0`
- Coil: `coilUtilities = 0.1.0`
- Paging: `pagingUtilities = 0.1.0`

The Gradle plugin remains independently versioned at
`compencilGradlePlugin = 0.1.1`; its compiler artifact follows the core
`compencil` version.

## Known limitations

This remains a developer preview, not a production-ready Compose replacement.
Unsupported layer filters (`ImageFilter.Color`, `ProgressiveBlur` on GPU paths),
whole-frame CPU fallback for procedural `Brush.Shader` on GPU backends, non-production release
qualification, platform hardware coverage, and long-soak evidence still apply.
See [`RELEASE_QUALIFICATION.md`](RELEASE_QUALIFICATION.md) for the production
gates.
