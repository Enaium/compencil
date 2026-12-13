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

`Image` 支持 `ContentScale.Fit`、`Crop`、`FillBounds`、`Inside`、`FillWidth`、`FillHeight` 和 `None`。对齐参数控制缩放结果在边界内的位置。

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

SVG 和 Lottie 资源使用 Compencil 集成的 ThorVG。图标、图表和需要随密度缩放的插画优先使用矢量资源。

## 语义

带描述的图片和图标会以 `Image` 角色出现在语义树中。输入框单独暴露编辑状态。自定义绘制具有交互行为时，使用 `Modifier.semantics` 添加标签或角色。
