---
title: 窗口与平台
description: 在桌面、移动端和浏览器上运行 Compencil。
---

# 窗口与平台

Compencil 将 UI 组合与窗口宿主分离。宿主创建表面、发布窗口状态、转发输入并驱动帧。

## SDL 桌面

```kotlin
import cn.enaium.compencil.platform.WindowConfig
import cn.enaium.compencil.platform.sdl.SdlApplication

fun main() {
    SdlApplication().run(
        WindowConfig(
            title = "我的 Compencil 应用",
            width = 960,
            height = 640,
        ),
    ) {
        App()
    }
}
```

`SdlApplication` 选择渲染器、创建窗口、转发指针和键盘事件并呈现帧。Kotlin/Native 桌面可执行文件在主线程运行；macOS 上的 JVM 宿主需要 `-XstartOnFirstThread`。

## 浏览器

浏览器宿主将同一组合挂载到页面，转发 DOM 指针和组合事件，并通过 WebGPU、WebGL2 或 Canvas 2D 呈现。示例模块包含 JS 和 Wasm 浏览器目标。整页应用可使用 `WebApplicationHost(fillViewport = true)`，让画布尺寸跟随浏览器可视区域并在窗口大小变化时更新；仓库中的浏览器示例均使用此模式。

浏览器历史返回和 Escape 都会进入窗口返回分发器。浏览器宿主安装历史保护逻辑，使启用的 `BackHandler` 或模态在历史退出前接收 `popstate`。SDL Wasm 还把语义树镜像到透明的 DOM 无障碍层，并在 SDL 画布上捕获 DOM 输入法组合事件。

## Android

使用 `SdlApplicationActivity` 作为 Activity 基类，并提供窗口配置和组合内容。Activity 转发尺寸、插入区域、输入法和系统返回事件，包括 API 34 预测性返回阶段。输入法在 UI 返回链之前处理自己的关闭。Android JVM 提供虚拟无障碍节点提供器；Android Native 示例通过 `CompencilNativeActivity` 的虚拟节点覆盖层桥接语义快照。应用进入后台再回到前台时，宿主保留组合状态和已选择的 GPU 渲染器，由 SDL 重建窗口表面；恢复后的第一帧会等待新表面后再呈现。

### Android 原生视图

在 Android JVM 上，`AndroidView` 通过每个 Activity 的 `FrameLayout` 覆盖层把 `android.view.View` 嵌入到 SDL 表面上方。factory、update 和 release 回调在 Android 主线程执行。Compencil 在布局和滚动期间同步原生视图的像素边界、可见性和 Z 序；原生视图自行接收触摸和键盘输入，其范围外的触摸继续交给 Compencil 表面。

```kotlin
import android.webkit.WebView
import android.webkit.WebViewClient
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.ui.AndroidView
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.height

@Composable
fun EmbeddedWebView(url: String) {
    AndroidView(
        factory = { context ->
            WebView(context).apply {
                settings.javaScriptEnabled = true
                webViewClient = WebViewClient()
                tag = url
                loadUrl(url)
            }
        },
        modifier = Modifier.fillMaxWidth().height(320.dp),
        update = { webView ->
            if (webView.tag != url) {
                webView.tag = url
                webView.loadUrl(url)
            }
        },
        onRelease = { webView ->
            webView.stopLoading()
            webView.webViewClient = WebViewClient()
            webView.destroy()
        },
    )
}
```

原生视图位于 Compencil 绘制内容之上：Compencil 的弹出层和对话框无法覆盖它，目前只同步根区域的矩形可见性以及平移/滚动位置，不镜像祖先裁剪、任意形状裁剪或绘制阶段变换与透明度。Android Native 宿主不提供 `AndroidView`。可运行示例位于 `samples/webview`；自定义 Android 宿主通过 `LocalAndroidViewHost` 提供覆盖层。

## iOS 与原生平台

原生 SDL 宿主在 Apple 平台创建 AppKit 或 UIKit 窗口。iOS 使用平台文本整形和 UIKit 无障碍元素。同一套组合代码可以运行在 macOS、Linux 和 Windows 原生目标上。

### 原生 UIKit 视图

在 iOS 和 tvOS 上，`UIKitView` 通过 SDL 根视图上方的透明 UIKit 覆盖层嵌入 `UIView`。`SdlApplication` 安装每个窗口的宿主，并通过 `LocalUIKitViewHost` 提供。factory、update 和 release 回调在主线程执行。Compencil 在布局和滚动期间同步原生视图的 frame、可见性和 Z 序；宿主会把落在原生视图之外的触摸传递给 SDL 表面，原生视图自行接收其范围内的触摸和键盘输入。

```kotlin
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.UIKitView
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.height
import platform.CoreGraphics.CGRectMake
import platform.Foundation.NSURL
import platform.Foundation.NSURLRequest
import platform.WebKit.WKWebView
import platform.WebKit.WKWebViewConfiguration

private class WebViewRequestTracker {
    var lastUrl: String? = null
}

@Composable
fun EmbeddedWKWebView(url: String) {
    val requests = remember { WebViewRequestTracker() }
    UIKitView(
        factory = {
            WKWebView(
                frame = CGRectMake(0.0, 0.0, 0.0, 0.0),
                configuration = WKWebViewConfiguration(),
            )
        },
        modifier = Modifier.fillMaxWidth().height(320.dp),
        update = { webView ->
            if (requests.lastUrl != url) {
                val nsUrl = NSURL.URLWithString(url) ?: return@UIKitView
                requests.lastUrl = url
                webView.loadRequest(NSURLRequest(nsUrl))
            }
        },
        onRelease = { webView ->
            webView.stopLoading()
            webView.navigationDelegate = null
            webView.UIDelegate = null
        },
    )
}
```

原生视图位于 Compencil 绘制内容之上：Compencil 的弹出层和对话框无法覆盖它，目前只同步根区域的矩形可见性以及 frame/滚动位置，不镜像祖先裁剪、任意形状裁剪、绘制阶段变换或透明度。宿主不负责与 Compencil 滚动进行协作式手势仲裁；原生视图自己负责其边界内的触摸。自定义 UIKit 宿主通过 `LocalUIKitViewHost` 提供覆盖层。可运行的 WKWebView 示例位于 `samples/webview`（Xcode 工程位于 `samples/webview/ios`）。

## 渲染与效果

SDL_GPU（Vulkan/Metal）、OpenGL/GLES、WebGL2 和 WebGPU 会把 `graphicsLayer`、透明度组和模糊层渲染到离屏纹理，并按预乘
alpha 正确合成。SDL GPU 和 Web 后端在 GPU 裁剪链中计算任意路径裁剪；软件光栅化器继续作为参考与回退路径。
支持的范围模糊层使用归一化滤波，非模糊图层滤镜会隔离到单图层 CPU 回退路径；过程式 `Brush.Shader` 目前在 GPU 后端仍会回退到整帧 CPU 渲染。

外部视频、摄像头、WebView 或 GPU 渲染器的输出可以通过 `ExternalSurface` 嵌入；帧池和 OpenGL 零拷贝路径参见[文本、图片与图标](/zh/guide/text-graphics)。帧通知只触发重绘，不重组调用方。

## 组合宿主

在自定义宿主中嵌入 Compencil 时，创建 `UiComposition`，提供平台状态（密度、插入区域、窗口尺寸、外观、文本引擎），发送输入事件，并在每帧调用 `sendFrame` 和 `render`。完整宿主实现参见平台 API 和仓库示例。

## 平台状态

不同目标的验证程度不同。请查看仓库的平台矩阵，不要因为某个目标可以编译就假设它的 GPU 呈现或无障碍能力已经过验证。
