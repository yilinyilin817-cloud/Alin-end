# 动态主题效果使用指南

本项目为Android应用添加了丰富的动态主题效果，包括流动渐变、粒子动画、光晕效果，以及针对特定主题的特殊效果（星空、极光、萤火虫、赛博朋克等）。

### 1. DynamicTheme.kt - 核心动态效果组件

- **DynamicThemeBackground** - 动态背景
  - 自动根据当前主题色（Primary, Secondary, Tertiary）生成流动渐变。
  - 自动集成粒子效果和特定主题特效。
- **ParticleEffect** - 粒子效果系统
  - 模拟微光、气泡或花瓣在背景中缓缓升起/飘落。
- **GlowOverlay** - 光晕覆盖层
  - 为界面添加柔和的径向渐变光晕，提升高级感。

### 2. ThemeSelector.kt - 增强版主题选择器

- **ThemePreviewCard** - 主题预览卡片
  - 展示主题的核心配色和动态缩略图。
- **ThemeMiniEffect** - 迷你动态效果
  - 在选择器中展示主题特色的实时预览。
- **DynamicThemeSelector** - 完整主题选择器
  - 优雅的网格布局，支持主题搜索和等级解锁逻辑。

### 3. Decorations.kt - 装饰效果库

- **AnimatedBorder** - 动态边框
  - 围绕容器旋转的流光边框。
- **CornerDecorations** - 角落装饰
  - 在组件角落添加精致的几何光效装饰。
- **FloatingParticles** - 漂浮粒子
  - 随机运动的浮动微粒，适合作为顶层装饰。
- **PulseRing** - 脉冲光环
  - 向外扩散的同心圆环，适合强调特定元素。
- **WavingBanner** - 动态横幅
  - 带有波浪动画和渐变效果的文本标签。
- **DiamondDecoration** - 钻石装饰
  - 闪烁的菱形图案装饰。
- **GradientOverlay** - 渐变覆盖层
  - 通用的动态渐变遮罩。
- **Badge** - 专属徽章
  - 带有流光效果的精美徽章容器。

### 4. 如何在页面中使用

#### 4.1 全局主题集成 (Theme.kt)
在 `ALinTheme` 中，你可以通过传入 `isPremium` 参数来决定是否开启高级动效：

```kotlin
@Composable
fun ALinTheme(
    themeId: Int,
    isPremium: Boolean = true,
    content: @Composable () -> Unit
) {
    val preset = themePresets[themeId]
    MaterialTheme(...) {
        Box {
            if (isPremium && preset.isPremiumOnly) {
                DynamicThemeBackground(preset = preset)
            }
            Surface(...) {
                content()
            }
        }
    }
}
```

#### 4.2 独立组件使用
你也可以在任何地方单独使用装饰组件：

```kotlin
Column {
    AnimatedBorder(preset = selectedPreset) {
        // 你的内容
    }
    
    FloatingParticles(preset = selectedPreset)
}
```

### 5. 示例代码 (ThemeExamples.kt)
查看 `ui/components/examples/ThemeExamples.kt` 获取完整使用示例，包括：
- `DynamicThemeExample` - 动态背景展示
- `DecorationsExample` - 各种装饰效果全家桶
- `DynamicCardExample` - 动态卡片设计
- `ThemeSelectorExample` - 主题选择器集成

### 6. 注意事项
1. 专属效果需要配合 `isPremiumOnly` 和用户状态使用。
2. 粒子数量和动画频率已根据性能优化，建议在复杂长列表谨慎使用大量动态边框。
