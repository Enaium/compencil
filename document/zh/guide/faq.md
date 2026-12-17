---
title: 常见问题
description: 关于 Compencil 范围、平台和行为的常见问题。
---

# 常见问题

## Compencil 是 Jetpack Compose 吗？

不是。Compencil 借鉴 Compose 的声明式编程模型和许多公开语义，但拥有自己的运行时、编译器插件、UI 树、布局、显示列表和渲染栈。它不是 AndroidX ABI 兼容的 Compose 发行版。

## Compencil 使用 Skia 吗？

不使用。SDL3 提供窗口和输入，ThorVG 提供矢量资源和真实字体文本。渲染使用 SDL_GPU/WebGPU/WebGL 或可移植的软件光栅化器。

## 0.1.3 可以用于生产吗？

不可以。0.1.3 是开发者预览版。UI 表面、平台覆盖和发布工程仍在演进。支持范围和已知限制参见发布说明。

## 支持哪些平台？

库目标覆盖 JVM、Android、JS、Wasm、macOS、Linux、Windows、iOS、tvOS、watchOS 和 Android Native。macOS、Android 和浏览器的运行时证据比部分原生目标更充分。平台矩阵列出了已验证状态。

## 为什么有些 Material 或 Fluent 组件看起来不同？

Material 3 和 Fluent 2 依据公开设计指南实现，而不是嵌入 Web React 库。部分组件和状态细节仍在完善。Gallery 展示了当前已实现的清单。

## 文本支持中文等复杂文字吗？

真实字体引擎在 JVM 和原生桌面使用 HarfBuzz，Android 和 iOS 使用平台文本引擎，浏览器使用浏览器整形。覆盖范围取决于已安装字体和所选引擎。确定性的位图回退字体覆盖有限。

## 如何添加自己的设计系统？

在 Foundation 和 UI 原语上构建 token 与组件。通过组合局部值暴露 token，再从组件读取。Material 和 Fluent 也是同一底层之上的消费者，并非必需依赖。

## 在哪里查看示例？

运行仓库中的 Material 或 Fluent Gallery，或浏览源码中的组件示例和截图。本指南重点介绍应用侧 API。

## Navigation、Koin、Coil 和 Paging 可用吗？

可用。它们是独立版本的可选实用库。坐标、支持范围和示例参见[实用库指南](/zh/guide/utilities)。它们不属于核心运行时构件。
