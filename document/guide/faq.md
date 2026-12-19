---
title: FAQ
description: Common questions about Compencil's scope, platforms, and behavior.
---

# FAQ

## Is Compencil Jetpack Compose?

No. Compencil borrows Compose's declarative programming model and many public
semantics, but it owns its runtime, compiler plugin, UI tree, layout, display
list, and rendering stack. It is not an AndroidX ABI-compatible Compose
distribution.

## Does Compencil use Skia?

No. SDL3 supplies windows and input; ThorVG supplies vector assets and
real-font text. Rendering uses SDL_GPU/WebGPU/WebGL or the portable software
rasterizer.

## Is the current release production-ready?

No. The current release is a developer preview. The UI surface, platform coverage, and release
engineering are still evolving. See the release notes for the supported scope
and known limitations.

## Which platforms are supported?

Library targets cover JVM, Android, JS, Wasm, macOS, Linux, Windows, iOS, tvOS,
watchOS, and Android Native. Runtime evidence is stronger on macOS, Android,
and the browser than on every native target. The platform matrix lists the
verified status.

## Why do some Material or Fluent components look different?

Material 3 and Fluent 2 are implemented from their public design guidance, not
by embedding the web React libraries. Some components and state details are
still being completed. The galleries show the currently implemented inventory.

## Does text support Chinese and other complex scripts?

Real-font engines use HarfBuzz on JVM and native desktop, platform text engines
on Android and iOS, and browser shaping on the web. Coverage depends on the
installed fonts and the selected engine. The deterministic bitmap fallback is
limited.

## How do I add my own design system?

Build tokens and components on Foundation and UI primitives. Expose tokens
through composition locals, then use them from your components. Material and
Fluent are consumers of the same lower layers; they are not required.

## Where can I find examples?

Run the Material or Fluent gallery from the repository, or browse the component
examples and screenshots in the source tree. The guides in this site focus on
the application-facing API.

## Are Navigation, Koin, Coil, and Paging available?

Yes. They are optional utility libraries with independent versions. See the
[utilities guide](/guide/utilities) for coordinates, supported behavior, and
samples. They are not part of the core runtime artifact.
