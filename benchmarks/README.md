# Benchmarks

## Multi-scenario Compencil vs GPUI suite

`python3 benchmarks/scenarios.py` builds the Kotlin/Native (default) or JVM
Compencil scenario executable and the equivalent GPUI 0.3.0 release binary, then
runs each scenario in its own process for both frameworks.

```bash
python3 benchmarks/scenarios.py --output benchmarks/apple-m5-scenarios.json
# Optional: --runtime jvm --scenarios layout,effects,text,shapes,lazy
# Optional: --backend Metal|Vulkan|OpenGl|OpenGlEs|Software --warmup 60 --samples 180
```

Each scenario exercises a different UI workload with matching geometry and
content in both frameworks:

| Scenario | Workload | What it stresses |
| --- | --- | --- |
| `layout` | 160 dashboard cards (10×16) with nested flex rows/columns, rounded backgrounds, borders, headers and chips; header width changes each frame | composition, flex layout, display-list/scene build, GPU submission |
| `effects` | 80 rounded cards with borders, shadows and conditional group alpha | layer/shadow rendering, alpha compositing, scene build |
| `text` | 80 cells (20×4) with two real-font labels per cell; changing phase text forces fresh shaping | text shaping/layout, text paint, display-list/scene build |
| `shapes` | 3,000 deterministic moving rounded rectangles/circles in a Canvas (same LCG and geometry in both) | dense vector draw submission, batching, scene build |
| `lazy` | 10,000-row virtualized list scrolled 4 logical pixels per frame; rounded rows, accent bars and one label per visible row | lazy virtualized composition/layout, visible-row painting, scrolling |

### Measurement contract

- Compencil records three phases on the UI thread:
  - `update`: state write, `sendFrame`, and recomposition.
  - `build`: `UiComposition.render` measure/layout and display-list build; the
    runner reports `update + build` as **Compencil front-end** (`frame - draw`).
  - `draw`: `DeviceFrame` conversion, vertex/parameter packing, atlas updates
    and SDL_GPU (`Metal` by default) `drawOffscreen` submission to a 2560×1600
    framebuffer.
- GPUI records state update and a manual `Window::draw` (view render, Taffy
  layout, prepaint, paint and scene construction). **`Window::draw` does not
  call `present()`**, so its Metal submission/rasterization is not part of that
  timing. The primary ratio therefore compares **Compencil front-end** against
  **GPUI scene build**; Compencil's SDL_GPU draw and total are reported
  separately. Both read back a 2560×1600 framebuffer after the measured loop.
- Presentation, vsync, scanout/photon latency, input latency, GPUI GPU
  submission/rasterization and per-frame GPU completion are excluded. One
  readback after all samples waits for submitted GPU work. The timing measures
  CPU/front-end work and, on the Compencil side separately, command submission,
  not GPU shader execution time.
- The runner prints median/p95/p99 and writes per-sample arrays to JSON. The
  current Apple M5 report is in `benchmarks/apple-m5-scenarios.json`.

The existing focused benchmarks remain available: `compare.py` (layout only),
`window_frames.py` (real-window callback cadence), `bouncing_squares.py`
(5k/10k moving rectangles in a real window), and the `benchmarks:compencil`
`bouncingComponents` / `graphicsModifiers` tasks.
