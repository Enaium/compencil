---
title: 布局与修饰符
description: 使用 Compencil 的布局原语和修饰符排列界面。
---

# 布局与修饰符

布局组件测量子项并在可用空间内放置它们。修饰符用于控制尺寸、内边距、背景、交互等。

## Column、Row 与 Box

`Column` 垂直堆叠子项，`Row` 水平排列，`Box` 将子项叠加在同一空间：

```kotlin
Column(
    modifier = Modifier.fillMaxSize().padding(24.dp),
    verticalArrangement = VerticalArrangement.spacedBy(12.dp),
) {
    Text("标题", style = MaterialTheme.typography.headlineSmall)
    Row(
        horizontalArrangement = HorizontalArrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Button(onClick = {}) { Text("保存") }
        OutlinedButton(onClick = {}) { Text("取消") }
    }
}
```

对齐值来自 `cn.enaium.compencil.geometry.Alignment`，排列值来自 UI 包。

## 修饰符

修饰符链有顺序，顺序会影响结果：

```kotlin
Modifier
    .fillMaxWidth()
    .padding(16.dp)
    .background(MaterialTheme.colorScheme.surfaceVariant)
    .clip(RoundedCornerShape(12.dp))
```

常用修饰符包括：

- `size`、`width`、`height`、`fillMaxSize`、`fillMaxWidth`、`weight`
- `padding`，支持物理或逻辑 `start`/`end`
- `background`、`border`、`clip`、`shadow`
- `clickable`、`pointerInput`、`focusable`、`hoverable`
- `semantics`，用于无障碍和测试

`weight` 是 `Row` 或 `Column` 子项的属性：

```kotlin
Row(Modifier.fillMaxWidth()) {
    Text("导航", Modifier.weight(1f))
    Text("操作")
}
```

## 约束与对齐

布局遵循父级传入的有界约束。子项请求超过父级允许的尺寸时会被限制。使用 `fillMaxSize` 占满可用空间，内容需要保持测量尺寸时使用 `wrapContentSize`。

## 滚动

子项较少时可以使用 `verticalScroll` 或 `horizontalScroll`：

```kotlin
Column(
    Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
) {
    // ...
}
```

## Lazy 布局

大量数据使用虚拟化容器：

```kotlin
LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = Insets(16.dp),
) {
    items(10_000, key = { it }) { index ->
        Text("第 $index 行", Modifier.fillMaxWidth().padding(vertical = 12.dp))
    }
}
```

`LazyRow`、`LazyVerticalGrid`、`LazyHorizontalGrid` 和交错网格使用相同模型。稳定 key 可以在插入和删除时保留子项状态。

## 响应式界面

通过 `LocalWindowSize` 读取窗口尺寸，通过 `LocalDensity` 获取密度：

```kotlin
val width = LocalWindowSize.current.width
val compact = with(LocalDensity.current) { width.toDp().value < 600f }

if (compact) CompactNavigation() else DesktopNavigation()
```

设计系统控件参见[组件](/zh/guide/components)。
