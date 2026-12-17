---
title: 组件
description: 在 Compencil 应用中使用 Material 3 和 Fluent 2 组件。
---

# 组件

Compencil 在同一套 Foundation 之上提供两套设计系统：Material 3 和 Fluent 2。应用可以选择其中一套，也可以在确实需要混合界面时同时使用。

## Material 3

使用 `MaterialTheme` 包裹内容，然后使用 Material 组件：

```kotlin
MaterialTheme(colorScheme = lightColorScheme()) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp)) {
            Text("账户", style = MaterialTheme.typography.titleLarge)
            Text("管理个人资料和偏好设置。")

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = HorizontalArrangement.spacedBy(8.dp),
            ) {
                Button(onClick = {}) { Text("保存") }
                TextButton(onClick = {}) { Text("取消") }
            }
        }
    }
}
```

常用 Material 控件包括 `Button`、`FilledTonalButton`、`OutlinedButton`、`TextButton`、`Card`、`TextField`、`OutlinedTextField`、`Checkbox`、`RadioButton`、`Switch`、`Slider`、`SegmentedButton`、`TopAppBar`、`NavigationBar`、`NavigationDrawer`、`DropdownMenu`、`ExposedDropdownMenuBox`、`SearchBar`、`DatePicker`、`DateRangePicker`、`TimePicker`、`ModalBottomSheet`、`Tooltip`、`Dialog`、`AlertDialog` 和 `Snackbar`。

## Fluent 2

Fluent 有独立的主题和组件命名空间：

```kotlin
FluentTheme(colorScheme = lightFluentColorScheme()) {
    Column(verticalArrangement = VerticalArrangement.spacedBy(12.dp)) {
        Text("工作区", style = FluentTheme.typography.title2)

        Row(horizontalArrangement = HorizontalArrangement.spacedBy(8.dp)) {
            Button(onClick = {}) { Text("共享") }
            Button(
                onClick = {},
                appearance = FluentButtonAppearance.Secondary,
            ) { Text("取消") }
        }
    }
}
```

Fluent 控件包括按钮、输入框、选择控件、拾取器、下拉框、菜单、对话框、消息栏、Toast、工具提示、徽章、卡片、标签页、列表、表格、树、滑块、进度指示器和导航表面。

## 输入控件

Material 输入框接收当前值和更新回调：

```kotlin
var name by remember { mutableStateOf("") }

OutlinedTextField(
    value = name,
    onValueChange = { name = it },
    label = "姓名",
    singleLine = true,
    modifier = Modifier.fillMaxWidth(),
)
```

Lazy 布局中的可编辑行应使用稳定 key 和 `rememberSaveable`。

## 对话框与浮层

对话框 API 属于各自的设计系统。浮层会连同调用处的组合局部值、模态状态、遮罩和本地清理逻辑一起组合到窗口级浮层中，不需要单独安装 `PopupHost`。Material 提供 `Dialog`、`AlertDialog`、菜单、面板和拾取器；Fluent 提供 `Dialog`、菜单、浮出控件和拾取器。

返回键和 Escape 会先关闭活动模态浮层，再交给页面级返回处理器。参见[输入与返回键](/zh/guide/input-back)。

## 自定义组件

使用 Foundation 原语组合可复用组件，再通过设计系统 token 设置样式。设计系统组件不应包含应用状态或业务逻辑。

```kotlin
@Composable
fun FormSection(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = VerticalArrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        content()
    }
}
```

完整可交互清单可以运行仓库中的 Material 或 Fluent Gallery。
