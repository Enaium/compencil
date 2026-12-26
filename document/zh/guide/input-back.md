---
title: 输入与返回键
description: 处理指针、焦点、键盘输入、输入法文本和系统返回。
---

# 输入与返回键

输入通过保留式 UI 树分发。宿主将原生事件转换为指针、按键和文本输入事件；UI 分发器执行命中测试、焦点路由和语义更新。

## 指针输入

普通操作使用 `clickable`：

```kotlin
Box(
    Modifier
        .size(48.dp)
        .clickable { onSelect() },
) {
    Text("选择")
}
```

需要按压、移动、释放或滚轮数据的手势使用 `pointerInput`。语义操作会映射到可点击控件，使键盘和无障碍用户也能触发。

对于协程风格的手势循环，Compencil 在 `cn.enaium.compencil.ui` 中提供指针辅助函数：

```kotlin
Modifier.pointerInput(Unit) {
    awaitEachGesture {
        val down = awaitFirstDown()
        val completed = drag(down.id) { change ->
            onDrag(change.position - change.previousPosition)
        }
        if (!completed) {
            // 手势被取消或被其他处理器消费。
        }
    }
}
```

`awaitEachGesture` 和 `forEachGesture` 会为每次手势重复执行代码块；`awaitFirstDown`、`waitForUpOrCancellation` 和 `awaitDragOrCancellation` 等待单个手势阶段；`drag`、`horizontalDrag` 和 `verticalDrag` 会跟随指针直到释放或取消。更高层的 `detectTapGestures`、`detectDragGestures`、`detectDragGesturesAfterLongPress`、`detectHorizontalDragGestures`、`detectVerticalDragGestures` 和 `detectTransformGestures` 也仍然可用。

## 交互反馈

`clickable`、`combinedClickable`、`selectable` 和 `toggleable` 可接收可选的 `Indication`。传入 `DefaultIndication`
会绘制按压态覆盖层，也可以实现 `Indication.drawIndication` 在节点内容之上绘制应用自定义反馈：

```kotlin
Box(
    Modifier
        .size(48.dp)
        .background(MaterialTheme.colorScheme.primaryContainer)
        .clickable(indication = DefaultIndication) { onSelect() },
) {
    Text("选择")
}
```

反馈在节点的绘制作用域中绘制，因此会遵循当前主题、裁剪和透明度组，不需要额外的浮层宿主。

## 焦点与键盘

可聚焦元素参与 Tab 顺序和键盘激活。输入框在点击时请求焦点，并向宿主暴露编辑状态。

```kotlin
var name by remember { mutableStateOf("") }

OutlinedTextField(
    value = name,
    onValueChange = { name = it },
    label = "姓名",
    modifier = Modifier.onKeyEvent { event ->
        if (event.key == Key.Escape) {
            false // 交给返回分发器处理 Escape。
        } else {
            false
        }
    },
)
```

Tab 向前移动焦点，Shift+Tab 向后移动。支持激活的焦点控件会响应 Enter 和 Space。

输入框支持主修饰键快捷键：全选（`A`）、复制（`C`）、剪切（`X`）、粘贴（`V`）、撤销（`Z`）、重做（`Y` 或 Shift+`Z`），以及 Alt、Ctrl 或 Meta 配合的按词/按行跳转和 Home/End。`SelectionContainer` 支持拖拽选择、双击选词、选择手柄和工具栏操作、Cmd/Ctrl+`C`、Cmd/Ctrl+`A` 以及 Escape 清除选区。

剪贴板通过 `LocalClipboardManager` 访问。SDL 和 Web 宿主会安装平台剪贴板桥接；`UiComposition` 默认使用进程内的 `MemoryClipboardManager`，也适合测试使用。

## 输入法与文本输入

平台宿主负责软键盘。活动输入框会暴露文本、选区、组合范围和光标边界。Android、iOS、浏览器和原生 SDL 宿主使用这些值放置候选窗口并提交文本。

输入框接收组合更新、选区变化和已提交文本，同时保留草稿。需要跨重建保存的草稿使用 `rememberSaveable`。

## 平台服务

`LocalUriHandler`、`LocalHapticFeedback` 和 `LocalViewConfiguration` 通过组合局部值暴露宿主服务和手势时序：

```kotlin
val uriHandler = LocalUriHandler.current
val haptic = LocalHapticFeedback.current

Button(
    onClick = {
        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
        uriHandler.openUri("https://compencil.enaium.cn")
    },
) {
    Text("打开网站")
}
```

`UriHandler` 用于打开外部 URI，`HapticFeedback` 执行带类型的触觉反馈，`ViewConfiguration` 提供指针输入使用的触摸阈值和手势超时。默认实现是安全的空操作；Web 宿主会安装 `window.open` URI 处理器，宿主或测试可以通过 `CompositionLocalProvider` 覆盖任意服务。

## 返回键处理

为页面、对话框或抽屉注册返回处理器：

```kotlin
var open by remember { mutableStateOf(true) }

BackHandler(enabled = open) {
    open = false
}
```

处理器是窗口级的。最近注册且启用的处理器优先；活动模态会先被关闭，再进入处理器链。组合离开时处理器会自动移除。

桌面和浏览器的 Escape，以及 Android 系统返回键，使用同一个分发器。Android 返回会投递到组合事件循环线程，只有无人消费时才回退到 Activity 默认行为。

## 预测性返回

`PredictiveBackHandler` 预留了手势进度、取消和提交回调。Android JVM 通过平台返回动画回调转发 API 34 阶段；Android Native 示例通过 `CompencilNativeActivity` 的 `nativeBackPhase` 转发相同阶段。普通返回按钮仍然可以使用 `BackHandler`。浏览器历史返回会在历史退出前进入同一条处理链。
