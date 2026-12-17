---
title: 动画
description: 在 Compencil 中为数值、可见性、内容和布局尺寸添加动画。
---

# 动画

动画由帧驱动。它更新快照状态，因此普通的组合、布局和绘制流程会消费动画值，不需要单独的动画渲染树。

## 为数值添加动画

```kotlin
@Composable
fun ExpandButton() {
    var expanded by remember { mutableStateOf(false) }
    val width by animateDpAsState(if (expanded) 240.dp else 120.dp)

    Button(onClick = { expanded = !expanded }) {
        Box(Modifier.width(width)) {
            Text(if (expanded) "展开" else "打开")
        }
    }
}
```

`animate*AsState` 返回 `State<T>`，支持 float、颜色、dp 和整数。传入 `tween`、`spring` 或其他动画规格可以调整时序。

## 可见性动画

```kotlin
AnimatedVisibility(
    visible = visible,
    enter = fadeIn(),
    exit = fadeOut(),
) {
    Text("已保存")
}
```

内容在退场动画期间保持组合，动画结束后才被移除。也可以使用 `slideInVertically`、`slideOutVertically` 以及自定义进出场过渡。

## 内容交叉淡化

```kotlin
Crossfade(targetState = page) { current ->
    when (current) {
        Page.Home -> Home()
        Page.Settings -> Settings()
    }
}
```

过渡期间离场和入场内容都会保持组合。

## 使用 updateTransition 协调属性

```kotlin
val transition = updateTransition(selected)

val alpha by transition.animateFloat { selected ->
    if (selected) 1f else 0.4f
}

val offset by transition.animateDp { selected ->
    if (selected) 8.dp else 0.dp
}
```

多个属性需要共享帧时钟并同时结束时，使用 `updateTransition`。

## Animatable

需要命令式控制时，使用 `AnimatableFloat` 并从协程启动动画：

```kotlin
val scale = remember { AnimatableFloat(1f) }
val scope = rememberCoroutineScope()

Button(onClick = {
    scope.launch { scale.animateTo(1.2f, tween(180)) }
}) {
    Text("弹一下")
}
```

在布局或绘制中读取 `scale.value`。如果 alpha、位移或裁剪可以表达同样的效果，避免动画化会触发完整组合的属性。
过渡动画需要绘制到布局边界外时，使用 `graphicsLayer { alpha, translation, scaleX, scaleY }` 更新合成属性；
`Modifier.alpha` 按设计会裁剪到组件边界。
