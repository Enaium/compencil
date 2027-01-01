---
title: Text, images, and icons
description: Render text styles, bitmaps, vector icons, and vector assets.
---

# Text, images, and icons

Compencil keeps text, images, and vector graphics separate from the renderer.
All three produce display-list commands that every backend can consume.

## Text

Use `Text` with an explicit style or rely on the surrounding theme:

```kotlin
Text("Headline", style = MaterialTheme.typography.headlineMedium)
Text("Supporting text", style = MaterialTheme.typography.bodyMedium)
```

Create a style directly when an application needs exact values:

```kotlin
Text(
    "Custom label",
    style = TextStyle(
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold,
        lineHeight = 20.sp,
    ),
    color = MaterialTheme.colorScheme.primary,
)
```

Use `maxLines` and `overflow` for bounded labels. Text shaping, font fallback,
and CJK coverage depend on the host text engine; desktop hosts use the system
font chain or a configured real-font engine.

On Linux the desktop loader resolves default sans, serif, monospace, and
cursive families through fontconfig (`fc-match`) and falls back to a scanned
font catalog covering `/usr/share/fonts`, `/usr/local/share/fonts`,
`/run/host/fonts`, `/run/current-system/sw/share/fonts`, XDG data/config
directories, and user font folders. Fonts are read lazily: startup loads one
default face, while additional weights, italic faces, monospace/serif/cursive
families, script fallbacks (for example Noto Sans Arabic, Devanagari, Thai,
Bengali, and Tamil), and CJK collections are loaded when requested.

CJK collection faces are selected by family name and locale (JP, KR, SC, TC,
or HK) rather than a fixed index. Pass an explicit BCP-47 tag to
`loadDesktopTextEngine("ja-JP")` or rely on `LC_ALL`/`LC_CTYPE`/`LANG`. When
Noto Color Emoji is installed it provides color emoji; if only Noto Emoji is
installed it acts as a monochrome fallback. Missing fonts are reported through
`HarfBuzzTextEngine.fontDiagnostics` and displayed by the text sample. Complex
emoji sequences (ZWJ families, flags, skin tones, keycaps, and variation
selectors) stay in one cluster, while RTL/mixed-direction text uses bracket
mirroring, isolate controls, and HarfBuzz language tags.

Install the Linux font packages for CJK, emoji, and script coverage:

- Debian/Ubuntu: `fonts-noto-cjk fonts-noto-color-emoji fonts-noto-core`
- Arch: `noto-fonts-cjk noto-fonts-emoji noto-fonts`
- Fedora: `google-noto-sans-cjk-fonts google-noto-emoji-color-fonts`
  plus the `google-noto-sans-*-fonts` packages for additional scripts.

### Rich text and custom fonts

`Text` and `BasicText` also accept an `AnnotatedString` for per-range styling:

```kotlin
val label = buildAnnotatedString {
    append("Total: ")
    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = Color(0xFF6750A4))) {
        append("42")
    }
}
Text(label)
```

`SpanStyle` covers color, background, size, weight, style, letter spacing, line
height, decoration, and font family. `withParagraphStyle` applies paragraph
alignment and line height, while `withLink` and `withAnnotation` attach URL or
TTS metadata.

Packaged fonts can be referenced lazily through `FontResources`:

```kotlin
FontResources.install { resource -> loadPackagedBytes(resource) }
val bodyFont = FontFamily(Font.resource("fonts/Inter-Regular.ttf"))
Text("Hello", style = TextStyle(fontFamily = bodyFont))
```

`Font` can also carry explicit bytes (`Font(identity, data = bytes)`) or name
a face registered with the selected text engine. A missing resource falls back
to the engine's normal font chain.

### Localized resources

String and image resources can be selected by locale without a platform
resource compiler:

```kotlin
val locale = ResourceLocale.parse("zh-CN")
val resources = LocalizedResources(
    locale = locale,
    resources = mapOf(
        ResourceLocale("en") to MapResources(mapOf("greeting" to "Hello")),
        ResourceLocale("zh") to MapResources(mapOf("greeting" to "你好")),
    ),
    fallbackLocale = ResourceLocale("en"),
)
CompositionLocalProvider(LocalResources provides resources) {
    Text(stringResource("greeting"))
}
```

Resolution checks the exact locale (for example `zh-CN`), the language-wide
bundle (`zh`), the fallback locale, and then any fallback `Resources` provider.
`stringResourceOrNull` returns null instead of the key when a resource is
missing.

## Selection

Wrap selectable text in `SelectionContainer`:

```kotlin
SelectionContainer {
    Column {
        Text("First selectable paragraph")
        Text("Second selectable paragraph")
    }
}
```

Drag selects a range, double-tap selects a word, and handles let the user refine
the range. The selection toolbar provides Copy and Select all for text content;
editable fields also expose Cut and Paste. Cmd/Ctrl+C copies through
`LocalClipboardManager`, and Escape clears the selection.

## Icons

Material and Fluent icon sets are `ImageVector` values. Use `Icon` for tinted
action glyphs:

```kotlin
Icon(
    Icons.Default.Add,
    contentDescription = "Add item",
    tint = MaterialTheme.colorScheme.primary,
)
```

`contentDescription` feeds the semantics tree. Set it for meaningful controls
and omit it for decorative icons. `Icon` also accepts a `Painter` or
`ImageBitmap` when an action glyph is not an `ImageVector`.

## Images

Render an immutable bitmap with `Image`:

```kotlin
Image(
    image = bitmap,
    contentDescription = "Profile photo",
    modifier = Modifier.size(96.dp).clip(CircleShape),
    contentScale = ContentScale.Crop,
)
```

`Image` supports `ContentScale.Fit`, `Crop`, `FillBounds`, `Inside`,
`FillWidth`, `FillHeight`, and `None`. Alignment controls the position of the
scaled result inside its bounds. Use `filterQuality` and `clipToBounds` to
control sampling and clipping, and resolve host-installed resources with
`painterResource(id)` or `imageResource(id)` from `LocalResources`.

Call `seal()` after filling a bitmap whose pixels will never change. Renderers
can then reuse their uploaded atlas snapshots without comparing pixel contents
on every frame; mutating a sealed bitmap's `pixels` array is unsupported.

```kotlin
val portrait = ImageBitmap(width, height, pixels).seal()
```

For frame-animated encoded images, use `AnimatedImage` with a supported
`ImageDecoder`:

```kotlin
AnimatedImage(
    source = ImageSource.lottie(lottieData),
    contentDescription = "Loading animation",
    modifier = Modifier.size(96.dp),
)
```

`AnimatedImage` reads animation metadata from the decoder and advances frames on
the composition frame clock. Pass `frame` for a fixed frame or `iterations` for
a finite loop count. Lottie sources work through the ThorVG decoder installed by
SDL hosts.

## External frames

Use `ExternalSurface` for frames produced outside the composition tree such as
video players, cameras, WebViews, or offscreen GPU renderers. It draws a
borrowed `ExternalFrame` and updates on frame notifications without recomposing
its caller; size or rotation metadata changes trigger layout.

```kotlin
val pool = OpenGlOffscreenFramePool(OffscreenFrameSize(1280, 720))

ExternalSurface(
    frameSource = pool,
    modifier = Modifier.fillMaxSize(),
    contentDescription = "Video",
)
```

On a producer thread with the OpenGL context current, acquire a writer with
`pool.acquireWriteFrame()`, render into `writer.openGlTarget.framebufferId`, and
call `writer.publish()`. `OpenGlOffscreenFramePool`
creates shared RGBA8 texture/FBO slots with per-slot GL fence synchronization;
the OpenGL renderer samples the published texture without a CPU copy. Other
backends can use `OffscreenFramePool` with CPU handles
(`ExternalImageHandle.Cpu`), which render through the normal image path. Vulkan,
Metal, and D3D11 handles are typed descriptors for future backend import.
Producers publishing off the UI thread should install
`UiComposition.externalFrameDispatcher` so notifications run on the UI thread.

Use a `Painter` when the drawing source is not a bitmap:

```kotlin
Image(
    painter = rememberVectorPainter(Icons.Default.Add),
    contentDescription = null,
    modifier = Modifier.size(32.dp),
)
```

## Vector assets

`ImageVector` stores a viewport, groups, paths, fills, strokes, and trim values.
Builders and parsed SVG assets produce the same immutable representation, so
icons scale without bitmap resampling.

For SVG and Lottie assets, use the ThorVG integration packaged with Compencil.
Prefer vector assets for icons, charts, and illustrations that need to scale
with density. Vector animations can be built with `AnimatedImageVector` and
rendered through `rememberAnimatedVectorPainter` or `Image`.

## Shapes, shaders, and filters

Use `CutCornerShape` when a surface needs chamfered instead of rounded corners,
and `ImageFilter.offset`/`ImageFilter.chain` to compose raster or layer filters:

```kotlin
val panelShape = CutCornerShape(12.dp)
val filter = ImageFilter.chain(
    outer = ImageFilter.color(ColorFilter.tint(Color.Blue)),
    inner = ImageFilter.blur(4f),
)
Box(Modifier.size(200.dp, 48.dp).background(Color(0xFFE8DEF8), panelShape))
Box(Modifier.size(96.dp).graphicsLayer(filter = filter))
```

Procedural shaders implement `Shader` (or use the built-in gradient shader
types) and can be wrapped as a brush:

```kotlin
val brush = ShaderBrush(
    LinearGradientShader(
        from = Offset.Zero,
        to = Offset(200f, 0f),
        colors = listOf(Color.Red, Color.Blue),
    ),
)
Box(Modifier.size(200.dp, 48.dp).background(brush, CutCornerShape(12.dp)))
```

GPU backends keep supported solid, gradient, and tinted shader brushes on their
accelerated paths. Layer filters that a backend cannot evaluate in its GPU pass
are isolated as CPU layer fallbacks.

## Semantics

Images and icons with a description appear in the semantics tree with the
`Image` role. Text fields expose editor state separately. Use `Modifier.semantics`
to add labels or roles when a custom drawing is interactive.
