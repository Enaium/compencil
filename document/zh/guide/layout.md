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

## 自定义绘制与图层

绘制修饰符会在修饰符链中的当前位置执行：

```kotlin
Box(
    Modifier
        .size(120.dp)
        .drawBehind { drawRect(Color(0xFFE8DEF8)) }
        .drawWithContent {
            drawContent()
            drawLine(
                from = Offset(0f, size.height - 1f),
                to = Offset(size.width, size.height - 1f),
                color = Color.Black,
                width = 2f,
            )
        },
) {
    Text("表面")
}
```

- `drawBehind` 在内部修饰符链和内容之前绘制。
- `drawWithContent` 接管内部绘制；只有块内调用 `drawContent()` 才会绘制节点和子内容。
- `drawWithCache` 按尺寸、密度和布局方向缓存路径、画刷或绘制状态，并在观察到的快照状态变化时重建：

```kotlin
Box(
    Modifier.size(48.dp).drawWithCache {
        val outline = Path().addRoundRect(Rect(0f, 0f, size.width, size.height), CornerRadius.all(12f))
        onDrawBehind { drawPath(outline, Color(0xFF6750A4)) }
    },
)
```

需要不改变布局的变换或合成效果时使用 `graphicsLayer`：

```kotlin
Box(
    Modifier.graphicsLayer {
        alpha = 0.85f
        rotationZ = 6f
        scaleX = 1.05f
        scaleY = 1.05f
        renderEffect = ImageFilter.blur(4f)
        ambientShadowColor = MaterialTheme.colorScheme.shadow
        spotShadowColor = MaterialTheme.colorScheme.shadow
    },
)
```

`Modifier.alpha` 会按 Compose 语义裁剪到组件边界；过渡动画需要绘制到边界外时使用 `graphicsLayer { alpha = ... }`。
`Modifier.blur` 和 `Modifier.backdropBlur` 分别提供元素模糊与背景模糊；任意 `Shape`
outline 都会被裁剪、边框、阴影和模糊边缘处理正确遵循。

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

### 嵌套滚动

父容器可以通过 `Modifier.nestedScroll` 观察并消费子项的滚动增量：

```kotlin
val connection = object : NestedScrollConnection {
    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset =
        Offset.Zero
    override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource,
    ): Offset = Offset.Zero
}

Column(
    Modifier
        .nestedScroll(connection)
        .verticalScroll(rememberScrollState()),
) {
    // ...
}
```

`NestedScrollConnection` 会在拖拽、抛滑和滚轮来源下收到滚动前/滚动后回调，以及滚动前后抛滑的挂起回调。返回非零偏移量会在子项滚动前或滚动后消费对应的可用增量。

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

`LazyListState` 提供 `animateScrollToItem`、`animateScrollBy` 和 `requestScrollToItem`，用于协程驱动滚动和下一次测量时生效的滚动请求；`LazyGridState` 和交错网格状态也提供对应方法。在 lazy 列表中使用 `stickyHeader(key = ...)`，可以让分区标题在该分区可见期间固定在视口起点。

## 分页

`HorizontalPager` 和 `VerticalPager` 提供带吸附和可保存状态的分页懒加载滚动：

```kotlin
val pager = rememberPagerState(pageCount = { 4 })
HorizontalPager(
    state = pager,
    modifier = Modifier.fillMaxSize(),
    pageSpacing = 12.dp,
) { page ->
    OnboardingPage(page)
}
```

通过 `pager.currentPage` 观察最近页面，在协程中使用 `animateScrollToPage` 或 `scrollToPage` 切换页面，或使用 `requestScrollToPage` 发起延迟请求。`beyondViewportPageCount` 会在分页过程中保留有限数量的相邻页面组合。

## 响应式界面

通过 `LocalWindowSize` 读取窗口尺寸，通过 `LocalDensity` 获取密度：

```kotlin
val width = LocalWindowSize.current.width
val compact = with(LocalDensity.current) { width.toDp().value < 600f }

if (compact) CompactNavigation() else DesktopNavigation()
```

设计系统控件参见[组件](/zh/guide/components)。
