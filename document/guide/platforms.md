---
title: Windows and platforms
description: Run Compencil on desktop, mobile, and the web.
---

# Windows and platforms

Compencil separates the UI composition from the window host. A host creates a
surface, publishes window state, forwards input, and drives frames.

## Desktop with SDL

```kotlin
import cn.enaium.compencil.platform.WindowConfig
import cn.enaium.compencil.platform.sdl.SdlApplication

fun main() {
    SdlApplication().run(
        WindowConfig(
            title = "My Compencil app",
            width = 960,
            height = 640,
        ),
    ) {
        App()
    }
}
```

`SdlApplication` selects a renderer, creates the window, forwards pointer and
keyboard events, and presents frames. On macOS, run on the first thread.

## Browser

The browser host mounts the same composition into a page, forwards DOM pointer
and composition events, and presents through WebGPU, WebGL2, or Canvas 2D. The
sample modules include JS and Wasm browser targets.

Browser back history and Escape are separate inputs. Escape can reach the
window back dispatcher; browser history integration is a host concern.

## Android

Use `SdlApplicationActivity` as the activity base and provide the window
configuration and composable content. The activity forwards size, insets, IME,
and system back events. The IME owns its dismissal before the UI back chain runs.

## iOS and native platforms

Native SDL hosts create AppKit or UIKit windows on Apple platforms. iOS uses
platform text shaping and UIKit accessibility elements. The same composition
code can run on macOS, Linux, and Windows native targets.

## Composition host

If you are embedding Compencil in a custom host, create a `UiComposition`,
provide platform state (density, insets, window size, appearance, text engine),
send input events, and call `sendFrame` and `render` once per frame. See the
platform API and the repository samples for a complete host implementation.

## Platform status

Targets and verified device coverage vary. Check the repository platform matrix
for the current evidence rather than assuming that a target that compiles also
has verified GPU presentation or accessibility.
