# 修复对话列表头像重复显示逻辑 (Chat Avatar UI Fix)

解决对话气泡在连续多条消息中重复显示头像的问题。仿照微信逻辑，仅在消息组（同一发送者且时间间隔较短）的第一条消息显示头像。

## 用户评审要求

- **逻辑一致性**：确认用户消息和 AI 消息是否都需要应用此逻辑。根据截图，用户希望两边都保持简洁。

## 拟议变更

### UI 表现层

#### [ChatScreens.kt](file:///A:/Alin/app/src/main/java/com/example/ALin/ui/screens/ChatScreens.kt)

- 修改 `MessageBubble` 组件中用户头像（isUser 为 true 时）的渲染逻辑，增加 `if (isFirstInGroup)` 判断。
- 确保 `Box` 容器的大小在不显示头像时仍然保持占位（或者根据视觉需求决定是否完全隐藏），为了保持气泡对齐，通常保持 Box 占位但不渲染内容。

```kotlin
// 伪代码示例：
if (isUser) {
    Spacer(modifier = Modifier.width(8.dp))
    Box(modifier = Modifier.size(36.dp)...) {
        if (isFirstInGroup) { // 增加此判断
            // 渲染用户头像
        }
    }
}
```

## 验证计划

### 手动验证
- **模拟连续消息**：发送多条连续消息，验证仅第一条显示头像。
- **模拟交替消息**：发送 AI 和用户交替的消息，验证每条都显示头像。
- **对齐检查**：验证不显示头像的消息气泡是否与有头像的消息气泡对齐。
