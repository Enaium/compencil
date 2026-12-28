---
title: 主题
description: 应用 Material 3 与 Fluent 2 主题，或创建自定义设计系统。
---

# 主题

主题向组件提供颜色、字体、形状、间距和密度 token。Compencil 将主题状态放在应用层，界面切换时不需要重建组合宿主。

## 默认外观

未显式设置主题时，Material 组件使用默认的 Material 3 浅色配色，主色为默认紫色。传入
`lightColorScheme()` 或 `darkColorScheme()` 可选择浅色或深色配色。不带参数调用
`MaterialTheme` 会继承当前作用域中的 token。

在应用不手动选择主题时，可以使用 `cn.enaium.compencil.foundation` 中的 `isSystemInDarkTheme()` 跟随宿主外观：

```kotlin
val dark = isSystemInDarkTheme()
MaterialTheme(colorScheme = if (dark) darkColorScheme() else lightColorScheme()) {
    AppContent()
}
```

## Material 3

```kotlin
@Composable
fun AppTheme(
    dark: Boolean,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (dark) darkColorScheme() else lightColorScheme(),
        typography = Typography(),
        shapes = Shapes(),
        content = content,
    )
}
```

通过 `MaterialTheme.colorScheme`、`MaterialTheme.typography` 和 `MaterialTheme.shapes` 读取 token。

使用语义颜色，而不是硬编码色值：

```kotlin
Text(
    "重要",
    color = MaterialTheme.colorScheme.error,
    style = MaterialTheme.typography.labelLarge,
)
```

## Fluent 2

```kotlin
@Composable
fun FluentAppTheme(dark: Boolean, content: @Composable () -> Unit) {
    FluentTheme(
        colorScheme = if (dark) darkFluentColorScheme() else lightFluentColorScheme(),
        density = FluentDensity.Comfortable,
        content = content,
    )
}
```

Fluent 暴露 `colors`、`typography`、`spacing`、`radii` 和 `density`。

## 切换主题

将模式保存在快照状态中，并通过控件切换：

```kotlin
var dark by remember { mutableStateOf(false) }

MaterialTheme(
    colorScheme = if (dark) darkColorScheme() else lightColorScheme(),
) {
    Column {
        Button(onClick = { dark = !dark }) {
            Text(if (dark) "使用浅色主题" else "使用深色主题")
        }
        AppContent()
    }
}
```

建议在根节点只保留一个 `AppTheme`，让导航、浮层和对话框继承同一套 token。

## 自定义设计系统

在 Foundation 上构建 token 和组件，不依赖 Material 或 Fluent 的内部实现：

```kotlin
data class BrandColors(
    val background: Color,
    val surface: Color,
    val accent: Color,
)

val LocalBrandColors = staticCompositionLocalOf {
    BrandColors(
        background = Color.White,
        surface = Color(0xFFF7F7F7),
        accent = Color(0xFF4F46E5),
    )
}

@Composable
fun BrandTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalBrandColors provides LocalBrandColors.current) {
        content()
    }
}
```

通过 `BrandTheme` 对象暴露 token，让组件读取。这样应用代码不会绑定到某个具体设计系统。
