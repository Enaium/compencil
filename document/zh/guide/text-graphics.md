---
title: 文本、图片与图标
description: 渲染文本样式、位图、矢量图标和矢量资源。
---

# 文本、图片与图标

Compencil 将文本、图片和矢量图形与渲染器分离。三者都会生成显示列表命令，所有后端都能消费。

## 文本

使用 `Text` 并提供显式样式，或使用周围主题的默认样式：

```kotlin
Text("标题", style = MaterialTheme.typography.headlineMedium)
Text("辅助文本", style = MaterialTheme.typography.bodyMedium)
```

需要精确值时可以直接创建样式：

```kotlin
Text(
    "自定义标签",
    style = TextStyle(
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold,
        lineHeight = 20.sp,
    ),
    color = MaterialTheme.colorScheme.primary,
)
```

使用 `maxLines` 和 `overflow` 限制标签。文本整形、字体回退和中文覆盖范围取决于宿主文本引擎；桌面宿主使用系统字体链或配置的真实字体引擎。

在 Linux 上，桌面加载器通过 fontconfig（`fc-match`）解析默认 sans、serif、monospace、cursive 字体族，并以扫描字体目录作为回退，覆盖 `/usr/share/fonts`、`/usr/local/share/fonts`、`/run/host/fonts`、`/run/current-system/sw/share/fonts`、XDG 数据/配置目录及用户字体目录。字体按需读取：启动时只加载一个默认字体面，其他字重、斜体、等宽/衬线/手写字体族、脚本回退（例如 Noto Sans Arabic、Devanagari、Thai、Bengali、Tamil）和 CJK 字体集合在需要时才加载。

CJK 字体集合按字体族名称和语言区域（JP、KR、SC、TC、HK）选择字体面，而不是固定索引。可以向 `loadDesktopTextEngine("ja-JP")` 传入显式 BCP-47 标签，或依赖 `LC_ALL`/`LC_CTYPE`/`LANG`。安装 Noto Color Emoji 时提供彩色 emoji；若只安装 Noto Emoji，则作为单色回退。缺失字体会通过 `HarfBuzzTextEngine.fontDiagnostics` 报告，并在 text 示例中显示。复杂 emoji 序列（ZWJ 家庭、国旗、肤色、keycap、变体选择符）会保留在同一簇内；RTL 与混合方向文本使用括号镜像、隔离控制符和 HarfBuzz 语言标签。

Linux 上建议安装以下字体包以获得 CJK、emoji 和脚本覆盖：

- Debian/Ubuntu：`fonts-noto-cjk fonts-noto-color-emoji fonts-noto-core`
- Arch：`noto-fonts-cjk noto-fonts-emoji noto-fonts`
- Fedora：`google-noto-sans-cjk-fonts google-noto-emoji-color-fonts`，以及对应脚本的 `google-noto-sans-*-fonts` 包。

### 富文本与自定义字体

`Text` 和 `BasicText` 也接受 `AnnotatedString`，用于按范围设置样式：

```kotlin
val label = buildAnnotatedString {
    append("合计：")
    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = Color(0xFF6750A4))) {
        append("42")
    }
}
Text(label)
```

`SpanStyle` 涵盖颜色、背景、字号、字重、字形、字间距、行高、装饰和字体族。`withParagraphStyle` 设置段落对齐与行高，`withLink` 和 `withAnnotation` 附加 URL 或 TTS 元数据。

打包字体可以通过 `FontResources` 延迟引用：

```kotlin
FontResources.install { resource -> loadPackagedBytes(resource) }
val bodyFont = FontFamily(Font.resource("fonts/Inter-Regular.ttf"))
Text("Hello", style = TextStyle(fontFamily = bodyFont))
```

`Font` 也可以直接携带字节（`Font(identity, data = bytes)`）或引用文本引擎中注册的字形。资源缺失时会回退到引擎的正常字体链。

### 本地化资源

字符串和图片资源无需平台资源编译器即可按语言区域选择：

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

查找顺序为精确语言区域（例如 `zh-CN`）、仅语言资源包（`zh`）、回退语言区域，然后是任何回退的 `Resources` 提供者。资源缺失时，`stringResourceOrNull` 返回 null，而不是资源键。

## 选区

使用 `SelectionContainer` 包裹可选文本：

```kotlin
SelectionContainer {
    Column {
        Text("第一个可选段落")
        Text("第二个可选段落")
    }
}
```

拖拽可选择范围，双击选择单词，拖动手柄可调整范围。文本内容的选区工具栏提供复制和全选；可编辑输入框还提供剪切与粘贴。Cmd/Ctrl+C 通过 `LocalClipboardManager` 复制，Escape 清除选区。

## 图标

Material 和 Fluent 图标都是 `ImageVector`。使用 `Icon` 渲染带 tint 的操作图标：

```kotlin
Icon(
    Icons.Default.Add,
    contentDescription = "添加项目",
    tint = MaterialTheme.colorScheme.primary,
)
```

`contentDescription` 会进入语义树。有意义的控件应设置它，纯装饰图标可以省略。
当操作图标不是 `ImageVector` 时，`Icon` 也接受 `Painter` 或 `ImageBitmap`。

## 图片

使用 `Image` 渲染不可变位图：

```kotlin
Image(
    image = bitmap,
    contentDescription = "头像",
    modifier = Modifier.size(96.dp).clip(CircleShape),
    contentScale = ContentScale.Crop,
)
```

`Image` 支持 `ContentScale.Fit`、`Crop`、`FillBounds`、`Inside`、`FillWidth`、`FillHeight` 和 `None`。对齐参数控制缩放结果在边界内的位置。可使用 `filterQuality` 和 `clipToBounds` 控制采样与裁剪，并通过 `painterResource(id)` 或 `imageResource(id)` 解析 `LocalResources` 中安装的资源。

位图填充完成后不会再改变时调用 `seal()`。渲染器随后可以复用已上传的图集快照，
无需每帧比较像素内容；不支持修改已封印位图的 `pixels` 数组。

```kotlin
val portrait = ImageBitmap(width, height, pixels).seal()
```

需要逐帧播放的编码图片可以使用 `AnimatedImage` 与受支持的 `ImageDecoder`：

```kotlin
AnimatedImage(
    source = ImageSource.lottie(lottieData),
    contentDescription = "加载动画",
    modifier = Modifier.size(96.dp),
)
```

`AnimatedImage` 从 decoder 读取动画元数据，并随组合帧时钟推进帧。传入 `frame` 可固定某一帧，`iterations` 可限制循环次数。Lottie 资源依赖 SDL 宿主安装的 ThorVG decoder。

## 外部帧

当帧来自组合树之外（例如视频播放器、摄像头、WebView 或离屏 GPU 渲染器）时，使用 `ExternalSurface`。它绘制借用的 `ExternalFrame`，收到新帧通知时只触发重绘而不重组调用方；尺寸或旋转元数据变化会触发布局。

```kotlin
val pool = OpenGlOffscreenFramePool(OffscreenFrameSize(1280, 720))

ExternalSurface(
    frameSource = pool,
    modifier = Modifier.fillMaxSize(),
    contentDescription = "视频",
)
```

在 OpenGL 上下文当前的 producer 线程中，使用 `pool.acquireWriteFrame()` 获取 writer，渲染到 `writer.openGlTarget.framebufferId`，再调用 `writer.publish()`。`OpenGlOffscreenFramePool` 创建共享的 RGBA8 texture/FBO 槽位并带每槽 GL fence 同步；OpenGL 渲染器直接采样发布的纹理，不做 CPU 拷贝。其他后端可以使用 `OffscreenFramePool` 搭配 CPU 句柄（`ExternalImageHandle.Cpu`），通过普通图片路径渲染。Vulkan、Metal 和 D3D11 句柄目前只是为未来后端导入预留的描述符。在非 UI 线程发布帧时，应安装 `UiComposition.externalFrameDispatcher` 使通知在 UI 线程执行。

绘制源不是位图时使用 `Painter`：

```kotlin
Image(
    painter = rememberVectorPainter(Icons.Default.Add),
    contentDescription = null,
    modifier = Modifier.size(32.dp),
)
```

## 矢量资源

`ImageVector` 保存视口、分组、路径、填充、描边和裁剪值。Builder 和解析后的 SVG 资源会生成相同的不可变表示，因此图标可以随密度缩放而不会重新采样。

SVG 和 Lottie 资源使用 Compencil 集成的 ThorVG。图标、图表和需要随密度缩放的插画优先使用矢量资源。矢量动画可以通过 `AnimatedImageVector` 构建，并通过 `rememberAnimatedVectorPainter` 或 `Image` 渲染。

## 形状、着色器与滤镜

表面需要切角而不是圆角时使用 `CutCornerShape`；使用 `ImageFilter.offset`/`ImageFilter.chain` 组合光栅或图层滤镜：

```kotlin
val panelShape = CutCornerShape(12.dp)
val filter = ImageFilter.chain(
    outer = ImageFilter.color(ColorFilter.tint(Color.Blue)),
    inner = ImageFilter.blur(4f),
)
Box(Modifier.size(200.dp, 48.dp).background(Color(0xFFE8DEF8), panelShape))
Box(Modifier.size(96.dp).graphicsLayer(filter = filter))
```

过程式着色器实现 `Shader`（或使用内置渐变着色器类型），并可以包装为画刷：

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

GPU 后端会将受支持的纯色、渐变和带 tint 的着色器画刷保留在加速路径上。后端无法在 GPU 阶段求值的图层滤镜会隔离为 CPU 图层回退。

## 语义

带描述的图片和图标会以 `Image` 角色出现在语义树中。输入框单独暴露编辑状态。自定义绘制具有交互行为时，使用 `Modifier.semantics` 添加标签或角色。
