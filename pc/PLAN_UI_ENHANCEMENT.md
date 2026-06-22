# ALin UI 优化美化 & 新增功能方案

## 一、现状诊断

### 核心问题

| 类别 | 问题 | 影响 |
|------|------|------|
| 🔴 硬编码中文 | 所有 Screen 文件中 100+ 处中文未走 strings.xml | 国际化失效、不可维护 |
| 🔴 硬编码颜色 | 80+ 处 `Color(0xFF...)` / `Color.White` / `Color.Gray` | 暗色模式/主题切换时颜色冲突 |
| 🟡 字体未定制 | Type.kt 只定义了 bodyLarge | ACG 风格应用缺乏个性 |
| 🟡 主题色板不完整 | ThemePresets 未覆盖 error/surfaceVariant/outline | 非默认主题下颜色不协调 |
| 🟡 Workspace 纯占位 | 编程模式工作台和代码片段无实际功能 | 编程模式不可用 |
| 🟡 删除无确认 | 角色删除、习惯删除等无二次确认 | 误操作风险 |
| 🟢 新增功能 UI 粗糙 | 纪念日/习惯/信物等页面设计基础 | 视觉吸引力不足 |

---

## 二、优化方案（按优先级排序）

### Phase 1: 视觉基础升级（全局影响）

#### 1.1 字体系统升级 [Type.kt]

```
新增自定义字体：
- 标题字体：使用 Google Fonts 的 "Noto Sans SC" 可变字体（支持中文）
- 正文字体：系统默认（性能最优）
- 代码字体：JetBrains Mono（编程模式专用）

定义完整 TextStyle 层级：
- displayLarge/Small → 大标题（闪屏、空状态）
- headlineLarge/Small → 页面标题
- titleLarge/Medium/Small → 卡片标题、列表标题
- bodyLarge/Medium/Small → 正文、描述
- labelLarge/Medium/Small → 按钮、标签、时间戳
```

#### 1.2 主题色板补全 [ThemePresets.kt]

```
每个预设补充：
- error / onError → 从 primary 派生
- surfaceVariant / onSurfaceVariant → 柔和过渡色
- outline / outlineVariant → 边框层次色
- inverseSurface / inversePrimary → 反色场景

新增主题预设：
- 樱花物语 (Spring) → 粉白渐变
- 深海秘境 (Ocean) → 深蓝青
- 极光之夜 (Aurora) → 绿紫渐变
```

#### 1.3 通用动画库 [新建 Animations.kt]

```
统一封装常用动画：
- fadeInSlideUp() → 入场上滑淡入
- fadeInScale() → 入场缩放淡入
- shimmerBackground() → 骨架屏闪光
- pulseGlow() → 心跳脉冲光效
- breatheEffect() → 呼吸效果（角色模型）
- staggeredListEnter() → 列表交错入场
```

#### 1.4 暗色模式全面适配

```
修复所有硬编码颜色：
- Color.White → MaterialTheme.colorScheme.onSurface
- Color.Gray → MaterialTheme.colorScheme.onSurfaceVariant
- Color(0xFF...) → 提取为 Theme 扩展色

GlassmorphicSurface 暗色适配：
- 默认背景色改为跟随 isSystemInDarkTheme()
```

---

### Phase 2: 核心界面美化

#### 2.1 聊天界面优化 [ChatScreens.kt]

**气泡样式增强：**
- 用户气泡：渐变背景（primary→tertiary），圆角不对称（右上小圆角）
- AI 气泡：毛玻璃效果背景，左上小圆角
- 气泡入场动画：逐条 fadeIn + slideIn，营造打字机效果
- 时间戳显示优化：智能显示（同分钟内只显示一次）

**输入栏美化：**
- 圆角胶囊形输入框，带渐变边框聚焦态
- 工具栏图标增加涟漪 + 缩放反馈
- 发送按钮：禁用态灰色 → 启用态渐变 + 脉冲动画

**消息操作增强：**
- 长按菜单：引用回复、复制、收藏、置顶、删除
- 收藏消息：带星标动画
- 消息搜索：高亮匹配文字

#### 2.2 设置页面重构 [ProviderScreens.kt]

**拆分文件：**
```
ProviderScreens.kt (1161行) → 拆分为：
- SettingsScreen.kt → 设置主页（卡片列表）
- LlmProviderScreen.kt → LLM 服务商管理
- TtsProviderScreen.kt → TTS 服务商管理
- CompanionSettingsScreen.kt → 伴侣行为设置
- AppearanceSettingsScreen.kt → 外观个性化设置
```

**视觉升级：**
- 设置卡片：毛玻璃背景 + 图标渐变圆底
- 模型选择：BottomSheet 替代 AlertDialog，带搜索和分类
- 开关控件：自定义渐变色 Switch
- 滑块控件：自定义轨道渐变 + 脉冲指示器

#### 2.3 角色管理美化 [CharacterScreens.kt]

**角色卡片重设计：**
- 头像：带光环效果（呼吸动画 + 好感度颜色边框）
- 信息区：心情 emoji + 好感度进度条 + 亲密度等级标签
- 操作区：滑动显示编辑/删除（SwipeToReveal）
- 删除确认：Material3 AlertDialog + 震动反馈

**创建/编辑页面优化：**
- 头像选择器：圆形裁剪 + 预览 + 相册/拍照选择
- 表单：分步向导式（Step 1 基本信息 → Step 2 人设 → Step 3 高级）
- 实时预览卡片

#### 2.4 登录/注册页面优化 [AuthScreens.kt]

- 密码可见性切换按钮
- 输入框聚焦动画（边框渐变流动）
- 登录按钮加载态（圆形进度 + 渐变）
- 错误提示：卡片弹出动画（shake + fadeIn）

---

### Phase 3: 新增功能界面美化

#### 3.1 纪念日页面 [FeatureScreens.kt → AnniversaryScreen]

**视觉设计：**
- 倒计时大数字：翻牌动画效果
- 纪念日卡片：左侧渐变色条（根据类型：初遇=粉、里程碑=金、自定义=蓝）
- 空状态：漂浮的心形粒子动画
- 添加弹窗：日期选择器改为日历卡片式

#### 3.2 角色日记页面 [FeatureScreens.kt → CharacterDiaryScreen]

**视觉设计：**
- 日记卡片：纸张纹理背景 + 手写字体
- 生成中状态：墨水晕染动画
- 心情标签：彩色胶囊 + emoji
- 时间线：左侧竖线 + 节点圆点

#### 3.3 默契问答页面 [FeatureScreens.kt → CompatibilityQuizScreen]

**视觉设计：**
- 问题卡片：3D 翻转动画显示
- 选项按钮：渐变背景 + 选中缩放 + 正确/错误颜色动画
- 结果展示：Confetti 撒花动画（答对）/ 安慰动画（答错）
- 统计面板：环形进度图 + 数字滚动动画

#### 3.4 爱情信物页面 [FeatureScreens.kt → LoveTokenScreen]

**视觉设计：**
- 信物卡片：3D 透视效果 + 光泽反射动画
- 稀有度边框：传说=金色流光、史诗=紫色粒子、稀有=蓝色脉冲
- 收集进度：宝箱开启动画
- 信物详情：长按放大 + 背景故事

#### 3.5 习惯追踪页面 [FeatureScreens.kt → HabitTrackerScreen]

**视觉设计：**
- 习惯卡片：左侧打卡圆圈（点击涟漪 + 完成打勾动画）
- 连续天数：火焰图标 + 数字增长动画
- 日历热力图：GitHub 贡献图风格
- 统计图表：柱状图/折线图（最近30天）

#### 3.6 情绪天气页面 [FeatureScreens.kt → EmotionWeatherScreen]

**视觉设计：**
- 天气卡片：动态天气图标（下雨粒子、太阳光芒、雪花飘落）
- 趋势图：平滑贝塞尔曲线 + 渐变填充
- 情绪标签：彩色气泡 + 浮动动画
- 月历视图：每天一个天气小图标

#### 3.7 增强互动页面 [FeatureScreens.kt → EnhancedInteractionScreen]

**2D 优化：**
- 触摸涟漪：点击位置产生水波纹扩散
- 表情切换：平滑过渡动画（crossfade + scale）
- 粒子特效增强：根据互动类型变化（摸头=爱心、拥抱=光环）
- 换装预览：实时切换 + 闪光效果

**3D 优化：**
- model-viewer 配置优化：自动旋转速度、光照强度
- 手势支持：双指缩放、单指旋转
- 加载状态：3D 骨架屏旋转动画

---

### Phase 4: 全局体验提升

#### 4.1 空状态统一美化

```
所有空状态使用统一组件 EnhancedEmptyState：
- 入场动画：图标弹入 + 文字上滑
- 插图：使用 AI 生成的场景图（替代 emoji）
- 操作按钮：渐变背景 + 脉冲提示
```

#### 4.2 加载状态统一

```
- 骨架屏：列表页使用 Shimmer 骨架屏
- 按钮加载：圆形进度 + 文字变化
- 页面加载：渐变进度条 + 呼吸 Logo
```

#### 4.3 错误状态统一

```
- 网络错误：断线重连插图 + 重试按钮
- 数据为空：友好提示 + 引导操作
- 操作失败：Snackbar + 震动反馈
```

#### 4.4 底部导航优化

```
当前侧边栏改为底部导航栏（伴侣模式下）：
- 首页（聊天）
- 朋友圈
- 心动空间
- 发现（小游戏/问答/信物）
- 我的（会员中心/设置）

保留侧边栏手势呼出作为快捷入口
```

---

### Phase 5: 新增功能

#### 5.1 消息操作增强 [ChatScreens.kt]

- **长按菜单**：引用回复、复制、收藏、置顶、删除、转发
- **消息搜索**：全文搜索 + 高亮匹配
- **消息收藏列表**：独立页面查看所有收藏
- **定时消息**：输入框旁添加时钟图标，选择发送时间

#### 5.2 角色广场 [新建 CharacterSquareScreen.kt]

- 浏览热门社区角色
- 一键导入角色配置
- 角色评分和评论
- 角色创作排行榜

#### 5.3 双人小游戏增强 [FeatureScreens.kt]

- **文字接龙**：AI 和用户轮流接词
- **故事接龙**：共同创作一个故事
- **猜谜游戏**：AI 出谜，用户猜
- **记忆翻牌**：配对小游戏

#### 5.4 每日惊喜彩蛋 [新建 DailySurpriseWorker.kt]

- 每日首次打开随机触发
- 彩蛋类型：角色送花、隐藏信物、特殊对话、积分奖励
- 触发动画：全屏粒子特效 + 角色特殊台词

---

## 三、实施顺序

| 阶段 | 内容 | 工作量 |
|------|------|--------|
| **Phase 1** | 字体系统 + 主题色板 + 动画库 + 暗色适配 | 中 |
| **Phase 2** | 聊天/设置/角色/登录界面美化 | 大 |
| **Phase 3** | 新功能界面美化（纪念日/日记/问答/信物/习惯/天气/互动） | 大 |
| **Phase 4** | 全局空状态/加载/错误统一 + 底部导航 | 中 |
| **Phase 5** | 消息增强 + 角色广场 + 小游戏 + 彩蛋 | 中 |

建议从 **Phase 1** 开始，因为它是所有后续美化的基础。
