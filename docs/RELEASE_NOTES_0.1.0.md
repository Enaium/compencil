# Compencil 0.1.0 Developer Preview

Compencil 0.1.0 is the first developer-preview release of the independent,
GPU-first Compose-style UI framework for Kotlin Multiplatform.

## Highlights

- Kotlin `2.4.21` and Gradle `9.9.3`, with JVM, Android, JS, Wasm, and Kotlin/Native
  library publications.
- Compose-style declarative runtime, snapshot state, composition, layout,
  modifiers, input, focus, semantics, lazy layouts, animation, and text.
- SDL3 window/input hosts, Vulkan-first SDL_GPU rendering, OpenGL/GLES, Metal,
  WebGPU/WebGL2, and a deterministic software renderer.
- Material 3 and Fluent 2 component galleries with responsive mobile targets.
- Portable graphic resources, ImageVector, Painter, ImageFilter, BlendMode, path
  operations, arbitrary path clips, GraphicsLayer effects, and SVG/Lottie
  support through ThorVG.
- Real-font shaping through HarfBuzz on JVM and native desktop, platform text
  engines on Android/iOS, browser shaping on the web, and colored emoji masks.
- Window-scoped back handling with modal priority, composition lifecycle
  cleanup, Android system back integration, and an opt-in predictive-back
  event model.

## Publication scope

Maven Central publications include the library modules and
`cn.enaium.compencil:compencil-compiler`. Samples, benchmarks, and the Gradle
Plugin Portal publication are outside the Central release workflow.

## Known limitations

This is not a production-ready Compose replacement. The 0.1.0 release is a
developer preview; the release qualification and the exact platform evidence
are in [`RELEASE_QUALIFICATION.md`](RELEASE_QUALIFICATION.md). In particular:

- snapshot multi-writer conflict semantics and long-duration soak testing are
  incomplete;
- Windows, Linux, iOS-device, and Android GPU presentation have not been
  exercised on hardware;
- the complete Compose API and animated-vector/shared-element surface is not
  implemented;
- some path-clip and image-effect backends fall back to software;
- browser history back and platform predictive-back animations are not wired
  yet.
