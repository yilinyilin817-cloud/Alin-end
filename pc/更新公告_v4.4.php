<?php
// v4.4 更新公告配置
$config = [
    'version' => '4.4',
    'build' => '44',
    'releaseDate' => '2026年5月26日',
    'appName' => 'AI 智能助手',
    'updateType' => '核心版本升级',
    'tagline' => '情感深化与智能陪伴新纪元'
];

// 核心功能亮点数据
$highlights = [
    [
        'icon' => '💌',
        'title' => '情感深化系统',
        'description' => '纪念日、角色日记、爱的信物、默契问答，全方位深化情感联结',
        'color' => 'from-pink-500 to-rose-500'
    ],
    [
        'icon' => '📖',
        'title' => '情景剧本系统',
        'description' => '多幕互动剧本，根据好感度解锁剧情，沉浸式角色扮演体验',
        'color' => 'from-purple-500 to-indigo-500'
    ],
    [
        'icon' => '📅',
        'title' => '生活助手',
        'description' => '习惯追踪、情感天气、待办事项，成为您的贴心生活伙伴',
        'color' => 'from-blue-500 to-cyan-500'
    ],
    [
        'icon' => '🔒',
        'title' => '安全加密',
        'description' => 'AES/GCM 加密保护，数据安全更有保障',
        'color' => 'from-green-500 to-teal-500'
    ],
    [
        'icon' => '🔔',
        'title' => '智能通知',
        'description' => '完善的通知系统，不错过任何重要消息',
        'color' => 'from-orange-500 to-amber-500'
    ],
    [
        'icon' => '🎮',
        'title' => '娱乐社交',
        'description' => '小游戏、角色服装系统，增添互动乐趣',
        'color' => 'from-red-500 to-pink-500'
    ],
    [
        'icon' => '🌐',
        'title' => '微信互联',
        'description' => '支持接收微信消息，多平台无缝互动',
        'color' => 'from-teal-500 to-green-500'
    ]
];

// 版本对比数据
$versionComparison = [
    ['feature' => '文字对话', 'v42' => '✅', 'v44' => '✅'],
    ['feature' => '语音交互 (ASR/TTS)', 'v42' => '✅', 'v44' => '✅'],
    ['feature' => '图片/文档理解', 'v42' => '✅', 'v44' => '✅'],
    ['feature' => '<strong>消息通知系统</strong>', 'v42' => '❌', 'v44' => '✅ 新增'],
    ['feature' => '<strong>情景剧本系统</strong>', 'v42' => '❌', 'v44' => '✅ 新增'],
    ['feature' => '<strong>每日任务系统</strong>', 'v42' => '❌', 'v44' => '✅ 新增'],
    ['feature' => '<strong>加密工具模块</strong>', 'v42' => '❌', 'v44' => '✅ 新增'],
    ['feature' => '<strong>用户记忆系统</strong>', 'v42' => '❌', 'v44' => '✅ 新增'],
    ['feature' => '<strong>情感深化模块</strong>', 'v42' => '❌', 'v44' => '✅ 新增'],
    ['feature' => '<strong>生活助手模块</strong>', 'v42' => '❌', 'v44' => '✅ 新增'],
    ['feature' => '<strong>聊天增强模块</strong>', 'v42' => '❌', 'v44' => '✅ 新增'],
    ['feature' => '<strong>娱乐社交模块</strong>', 'v42' => '❌', 'v44' => '✅ 新增'],
    ['feature' => '<strong>微信互联</strong>', 'v42' => '❌', 'v44' => '✅ 新增']
];

// 性能数据
$performanceData = [
    ['metric' => '应用启动速度', 'v42' => '1.2s', 'v44' => '0.8s', 'improvement' => '+33%', 'positive' => true],
    ['metric' => '消息发送延迟', 'v42' => '80ms', 'v44' => '50ms', 'improvement' => '+38%', 'positive' => true],
    ['metric' => '内存占用', 'v42' => '120MB', 'v44' => '100MB', 'improvement' => '-17%', 'positive' => false],
    ['metric' => '电量消耗', 'v42' => '基准', 'v44' => '-15%', 'improvement' => '-15%', 'positive' => false],
    ['metric' => '数据库操作速度', 'v42' => '基准', 'v44' => '+40%', 'improvement' => '+40%', 'positive' => true]
];

// 功能详解数据
$features = [
    [
        'icon' => '💌',
        'title' => '情感深化系统',
        'subtitle' => '让您与 AI 的关系更加深厚，充满温情与回忆',
        'sections' => [
            ['title' => '💕 纪念日管理', 'items' => ['记录重要的纪念日：初次相遇、表白、生日等', '自定义提醒时间，提前收到温馨提示', '支持重复提醒，每年自动纪念']],
            ['title' => '📔 角色日记', 'items' => ['AI 角色会根据聊天记录自动撰写日记', '记录每天的心情和感悟', '支持查看历史日记，回顾美好时光']],
            ['title' => '💍 爱的信物', 'items' => ['根据好感度里程碑解锁专属信物', '从初见信笺到灵魂水晶，见证感情成长', '信物系统包含 6 个稀有度等级：普通、稀有、史诗、传说']],
            ['title' => '🧠 默契问答', 'items' => ['每日一题，测试您对角色的了解程度', '答对可获得好感度奖励', '增进彼此了解，提升默契度']]
        ],
        'codeRef' => 'AlinRepository.kt#L416-568'
    ],
    [
        'icon' => '📖',
        'title' => '情景剧本系统',
        'subtitle' => '沉浸式互动剧情体验，开启专属故事篇章',
        'sections' => [
            ['title' => '剧本特点', 'items' => ['<strong>多幕剧情</strong>：每个剧本包含多个章节，逐步解锁', '<strong>好感度解锁</strong>：部分章节需要达到指定好感度才能开启', '<strong>剧情摘要</strong>：自动生成剧情回顾，便于长剧本体验', '<strong>多种题材</strong>：日常、冒险、悬疑、治愈、浪漫、奇幻']],
            ['title' => '内置剧本示例', 'table' => [['雨夜咖啡馆', '治愈', '⭐⭐', '15分钟'], ['星空下的告白', '浪漫', '⭐⭐⭐', '20分钟'], ['神秘古堡探险', '悬疑', '⭐⭐⭐⭐', '30分钟']]]
        ],
        'codeRef' => 'CompanionScenarios.kt'
    ],
    [
        'icon' => '📅',
        'title' => '生活助手模块',
        'subtitle' => '成为您生活中的贴心伙伴，共同成长进步',
        'sections' => [
            ['title' => '✅ 习惯追踪', 'items' => ['创建个人习惯目标', '每日打卡记录进度', '统计连续打卡天数，激励坚持']],
            ['title' => '🌤️ 情感天气', 'items' => ['根据角色心情生成对应天气', '记录心情变化趋势', '可视化情感曲线']],
            ['title' => '📝 待办事项', 'items' => ['个人任务管理', '优先级标记', '完成状态追踪']]
        ],
        'codeRef' => 'Entities.kt#L506-572'
    ],
    [
        'icon' => '🔒',
        'title' => '安全加密模块',
        'subtitle' => '保护您的数据安全，隐私无忧',
        'sections' => [
            ['title' => '安全特性', 'items' => ['<strong>AES/GCM 加密算法</strong>：采用 Android KeyStore 安全存储密钥', '<strong>端对端加密</strong>：敏感数据本地加密存储', '<strong>安全传输</strong>：API 请求签名验证，防止数据篡改']]
        ],
        'codeRef' => 'AlinRepository.kt#L352-400'
    ],
    [
        'icon' => '🔔',
        'title' => '智能通知系统',
        'subtitle' => '不错过任何重要时刻',
        'sections' => [
            ['title' => '通知功能', 'items' => ['<strong>多类型通知</strong>：系统通知、角色消息、活动提醒', '<strong>优先级管理</strong>：重要消息优先推送', '<strong>通知归档</strong>：历史通知管理，随时回顾', '<strong>智能清理</strong>：自动删除过期通知']]
        ],
        'codeRef' => 'Entities.kt#L700-719'
    ],
    [
        'icon' => '🎮',
        'title' => '娱乐社交模块',
        'subtitle' => '增添互动乐趣，让陪伴更加精彩',
        'sections' => [
            ['title' => '🎯 小游戏系统', 'items' => ['记录游戏得分和结果', '支持多种游戏类型', '与角色一同游戏互动']],
            ['title' => '👗 角色服装', 'items' => ['多套服装可供选择', '不同稀有度服装收集', '装备服装改变角色形象']]
        ],
        'codeRef' => 'Entities.kt#L627-682'
    ],
    [
        'icon' => '🌐',
        'title' => '微信互联',
        'subtitle' => '打破平台界限，随时随地互动',
        'sections' => [
            ['title' => '互联功能', 'items' => ['<strong>接收微信消息</strong>：直接在应用内查看微信消息', '<strong>智能回复</strong>：AI 自动响应微信消息', '<strong>命令处理</strong>：支持命令指令快捷操作']]
        ],
        'codeRef' => 'AlinRepository.kt#L799-839'
    ],
    [
        'icon' => '🔊',
        'title' => '语音合成增强',
        'subtitle' => '更丰富的语音选择，更自然的表达',
        'sections' => [
            ['title' => '多平台支持', 'table' => [['Fish Audio', '情感丰富，支持多种语音风格'], ['悟声', '高质量音色，支持自定义声音'], ['SiliconFlow', '稳定可靠，多种预设音色']]],
            ['title' => '情感注入', 'items' => ['根据文本情感标签自动调整语音语调', '支持笑、叹气、愤怒、惊讶等多种情感表达', '智能停顿处理，语音更自然流畅']]
        ],
        'codeRef' => 'Apis.kt#L80-182'
    ]
];

// 更新日志数据
$changelog = [
    [
        'version' => 'v4.4 (Build 44)',
        'date' => '2026年5月26日',
        'new' => [
            '情感深化系统：纪念日管理、角色日记生成、爱的信物、默契问答',
            '情景剧本系统：多幕互动剧本、好感度解锁、剧情摘要',
            '生活助手模块：习惯追踪、情感天气记录、待办事项管理',
            '聊天增强模块：消息置顶、定时消息功能',
            '娱乐社交模块：小游戏记录、角色服装系统',
            '消息通知系统：完整的通知管理功能',
            '加密工具模块：AES/GCM 数据加密保护',
            '用户记忆系统：长效记忆存储与管理',
            '微信互联：支持接收和响应微信消息',
            'TTS 增强：新增 Fish Audio、悟声语音平台支持'
        ],
        'improvements' => [
            '应用启动速度提升 33%',
            '消息发送延迟降低 38%',
            '内存占用降低 17%',
            '数据库操作速度提升 40%',
            '语音合成情感注入优化',
            '文本清洗算法改进，去除非口语化标记'
        ],
        'fixes' => [
            '修复部分机型语音延迟问题',
            '修复背景图拉伸变形问题',
            '修复通知推送不稳定问题',
            '修复内存泄漏问题',
            '修复其他已知问题'
        ]
    ],
    [
        'version' => 'v4.3 (Build 43)',
        'date' => '2026年5月15日',
        'new' => [],
        'improvements' => ['优化语音识别准确率', '新增 Material 3 主题适配'],
        'fixes' => ['修复聊天消息排序问题', '稳定性改进']
    ],
    [
        'version' => 'v4.2 (Build 42)',
        'date' => '2026年5月10日',
        'new' => ['全链路语音交互系统', '多模态视觉理解', '拟人化行为引擎', 'Material 3 UI 重构', '云端漫游 2.0'],
        'improvements' => [],
        'fixes' => []
    ]
];
?>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title><?php echo $config['appName']; ?> v<?php echo $config['version']; ?> 更新公告</title>
    <script src="https://cdn.tailwindcss.com"></script>
    <link href="https://fonts.googleapis.com/css2?family=Noto+Sans+SC:wght@300;400;500;700&display=swap" rel="stylesheet">
    <style>
        html {
            scroll-behavior: smooth;
        }
        body {
            font-family: 'Noto Sans SC', sans-serif;
        }
        .gradient-text {
            background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
            -webkit-background-clip: text;
            -webkit-text-fill-color: transparent;
            background-clip: text;
        }
        .card-hover {
            transition: all 0.3s ease;
        }
        .card-hover:hover {
            transform: translateY(-8px);
            box-shadow: 0 20px 40px rgba(0,0,0,0.15);
        }
        .feature-card {
            transition: all 0.4s cubic-bezier(0.4, 0, 0.2, 1);
        }
        .feature-card:hover {
            transform: translateY(-10px) scale(1.02);
        }
        .animate-float {
            animation: float 3s ease-in-out infinite;
        }
        @keyframes float {
            0%, 100% { transform: translateY(0px); }
            50% { transform: translateY(-10px); }
        }
        .animate-pulse-slow {
            animation: pulse 4s cubic-bezier(0.4, 0, 0.6, 1) infinite;
        }
        @keyframes pulse {
            0%, 100% { opacity: 1; }
            50% { opacity: 0.7; }
        }
        .progress-bar {
            transition: width 1s ease-out;
        }
        .accordion-item {
            transition: all 0.3s ease;
        }
        .accordion-content {
            max-height: 0;
            overflow: hidden;
            transition: max-height 0.3s ease;
        }
        .accordion-content.active {
            max-height: 2000px;
        }
        .scroll-indicator {
            animation: bounce 2s infinite;
        }
        @keyframes bounce {
            0%, 20%, 50%, 80%, 100% { transform: translateY(0); }
            40% { transform: translateY(-10px); }
            60% { transform: translateY(-5px); }
        }
    </style>
</head>
<body class="bg-gradient-to-br from-slate-50 to-slate-100">
    <!-- Hero Section -->
    <section class="relative min-h-screen flex items-center justify-center overflow-hidden">
        <div class="absolute inset-0 bg-gradient-to-br from-indigo-500 via-purple-500 to-pink-500 opacity-90"></div>
        <div class="absolute inset-0 bg-[radial-gradient(circle_at_30%_20%,rgba(255,255,255,0.15),transparent_50%)"></div>
        <div class="absolute inset-0 bg-[radial-gradient(circle_at_70%_80%,rgba(255,255,255,0.1),transparent_50%)"></div>
        
        <div class="relative z-10 text-center px-4 max-w-5xl mx-auto">
            <div class="inline-flex items-center gap-2 bg-white/20 backdrop-blur-sm rounded-full px-4 py-2 mb-6">
                <span class="text-2xl">🚀</span>
                <span class="text-white/90 font-medium">版本升级公告</span>
            </div>
            
            <h1 class="text-5xl md:text-7xl font-bold text-white mb-4 animate-float">
                v<?php echo $config['version']; ?>
            </h1>
            
            <p class="text-2xl md:text-3xl text-white/90 mb-4 font-light">
                <?php echo $config['tagline']; ?>
            </p>
            
            <div class="flex flex-wrap justify-center gap-4 mb-8">
                <div class="bg-white/15 backdrop-blur-sm rounded-lg px-6 py-3">
                    <span class="text-white/80 text-sm">版本号</span>
                    <p class="text-white font-semibold"><?php echo $config['version']; ?> (Build <?php echo $config['build']; ?>)</p>
                </div>
                <div class="bg-white/15 backdrop-blur-sm rounded-lg px-6 py-3">
                    <span class="text-white/80 text-sm">更新类型</span>
                    <p class="text-white font-semibold"><?php echo $config['updateType']; ?></p>
                </div>
                <div class="bg-white/15 backdrop-blur-sm rounded-lg px-6 py-3">
                    <span class="text-white/80 text-sm">发布日期</span>
                    <p class="text-white font-semibold"><?php echo $config['releaseDate']; ?></p>
                </div>
            </div>
            
            <div class="mb-8">
                <a href="https://rqsd.lanzoue.com/it6KX3qfix4f" target="_blank" 
                   class="inline-flex items-center gap-3 bg-gradient-to-r from-green-500 to-emerald-500 hover:from-green-600 hover:to-emerald-600 text-white font-bold px-8 py-4 rounded-full shadow-lg hover:shadow-xl transition-all transform hover:scale-105">
                    <svg class="w-6 h-6" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                        <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M4 16v1a3 3 0 003 3h10a3 3 0 003-3v-1m-4-4l-4 4m0 0l-4-4m4 4V4"></path>
                    </svg>
                    <span class="text-lg">立即下载 v<?php echo $config['version']; ?></span>
                </a>
                <p class="text-white/70 text-sm mt-3">
                    <span class="bg-white/10 px-3 py-1 rounded-full mr-2">🔑 密码: <strong class="text-white">ebcb</strong></span>
                </p>
            </div>
            
            <a href="#highlights" class="inline-flex flex-col items-center text-white/80 hover:text-white transition-colors scroll-indicator">
                <span class="text-sm mb-2">探索新功能</span>
                <svg class="w-6 h-6" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                    <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M19 14l-7 7m0 0l-7-7m7 7V3"></path>
                </svg>
            </a>
        </div>
    </section>

    <!-- Navigation -->
    <nav class="sticky top-0 z-50 bg-white/80 backdrop-blur-md border-b border-gray-100">
        <div class="max-w-7xl mx-auto px-4">
            <div class="flex items-center justify-between h-16">
                <div class="flex items-center gap-2">
                    <span class="text-2xl">🚀</span>
                    <span class="font-bold text-gray-800"><?php echo $config['appName']; ?></span>
                </div>
                <div class="hidden md:flex items-center gap-6">
                    <a href="#highlights" class="text-gray-600 hover:text-indigo-600 transition-colors">更新亮点</a>
                    <a href="#comparison" class="text-gray-600 hover:text-indigo-600 transition-colors">版本对比</a>
                    <a href="#features" class="text-gray-600 hover:text-indigo-600 transition-colors">功能详解</a>
                    <a href="#performance" class="text-gray-600 hover:text-indigo-600 transition-colors">性能数据</a>
                    <a href="#changelog" class="text-gray-600 hover:text-indigo-600 transition-colors">更新日志</a>
                </div>
            </div>
        </div>
    </nav>

    <!-- Highlights Section -->
    <section id="highlights" class="py-20 bg-white">
        <div class="max-w-7xl mx-auto px-4">
            <div class="text-center mb-16">
                <h2 class="text-4xl font-bold gradient-text mb-4">⚡ 更新亮点速览</h2>
                <p class="text-gray-600 max-w-2xl mx-auto">v<?php echo $config['version']; ?> 带来了多项革命性的新功能，让 AI 陪伴更加智能、贴心、有温度</p>
            </div>
            
            <div class="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4 gap-6">
                <?php foreach ($highlights as $highlight): ?>
                <div class="bg-gradient-to-br <?php echo $highlight['color']; ?> rounded-2xl p-6 text-white feature-card">
                    <div class="text-4xl mb-4"><?php echo $highlight['icon']; ?></div>
                    <h3 class="text-xl font-semibold mb-2"><?php echo $highlight['title']; ?></h3>
                    <p class="text-white/80 text-sm leading-relaxed"><?php echo $highlight['description']; ?></p>
                </div>
                <?php endforeach; ?>
            </div>
        </div>
    </section>

    <!-- Version Comparison Section -->
    <section id="comparison" class="py-20 bg-gray-50">
        <div class="max-w-5xl mx-auto px-4">
            <div class="text-center mb-12">
                <h2 class="text-4xl font-bold gradient-text mb-4">📊 版本对比</h2>
                <p class="text-gray-600">v<?php echo $config['version']; ?> vs v4.2 功能对比</p>
            </div>
            
            <div class="bg-white rounded-2xl shadow-lg overflow-hidden">
                <div class="grid grid-cols-3 bg-gradient-to-r from-indigo-500 to-purple-500 text-white py-4">
                    <div class="text-center font-semibold">功能特性</div>
                    <div class="text-center font-semibold">v4.2</div>
                    <div class="text-center font-semibold">v<?php echo $config['version']; ?></div>
                </div>
                <?php foreach ($versionComparison as $row): ?>
                <div class="grid grid-cols-3 border-b border-gray-100 py-3 hover:bg-gray-50 transition-colors">
                    <div class="px-6 flex items-center">
                        <span class="text-gray-800"><?php echo $row['feature']; ?></span>
                    </div>
                    <div class="text-center">
                        <span class="<?php echo $row['v42'] === '✅' ? 'text-green-500' : 'text-gray-300'; ?> text-xl">
                            <?php echo $row['v42']; ?>
                        </span>
                    </div>
                    <div class="text-center">
                        <span class="text-lg">
                            <?php if ($row['v44'] === '✅'): ?>
                            <span class="text-green-500">✅</span>
                            <?php elseif (strpos($row['v44'], '新增') !== false): ?>
                            <span class="inline-flex items-center gap-1 bg-green-100 text-green-700 px-2 py-1 rounded-full text-sm">
                                <span>✅</span>
                                <span>新增</span>
                            </span>
                            <?php else: ?>
                            <span class="text-gray-300">❌</span>
                            <?php endif; ?>
                        </span>
                    </div>
                </div>
                <?php endforeach; ?>
            </div>
        </div>
    </section>

    <!-- Features Section -->
    <section id="features" class="py-20 bg-white">
        <div class="max-w-7xl mx-auto px-4">
            <div class="text-center mb-16">
                <h2 class="text-4xl font-bold gradient-text mb-4">✨ 新增功能详解</h2>
                <p class="text-gray-600 max-w-2xl mx-auto">深入了解 v<?php echo $config['version']; ?> 的各项新功能</p>
            </div>
            
            <?php foreach ($features as $index => $feature): ?>
            <div class="mb-16 last:mb-0">
                <div class="flex items-start gap-4 mb-6">
                    <div class="text-5xl shrink-0"><?php echo $feature['icon']; ?></div>
                    <div>
                        <h3 class="text-2xl font-bold text-gray-800 mb-2"><?php echo ($index + 1) . '、' . $feature['title']; ?></h3>
                        <p class="text-gray-600"><?php echo $feature['subtitle']; ?></p>
                        <div class="mt-2">
                            <a href="file:///a:/Alin/app/src/main/java/com/example/ALin/data/<?php echo $feature['codeRef']; ?>" 
                               class="inline-flex items-center gap-1 text-sm text-indigo-600 hover:text-indigo-800"
                               target="_blank">
                                <svg class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                                    <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M10 20l4-16m4 4l4 4-4 4M6 16l-4-4 4-4"></path>
                                </svg>
                                <span>代码参考</span>
                            </a>
                        </div>
                    </div>
                </div>
                
                <div class="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-4">
                    <?php foreach ($feature['sections'] as $section): ?>
                    <div class="bg-gray-50 rounded-xl p-5 card-hover">
                        <h4 class="font-semibold text-gray-800 mb-3"><?php echo $section['title']; ?></h4>
                        <?php if (isset($section['table'])): ?>
                        <div class="space-y-2">
                            <?php foreach ($section['table'] as $row): ?>
                            <div class="flex items-center justify-between text-sm">
                                <span class="text-gray-700 font-medium"><?php echo $row[0]; ?></span>
                                <span class="text-gray-500"><?php echo $row[1]; ?></span>
                            </div>
                            <?php endforeach; ?>
                        </div>
                        <?php else: ?>
                        <ul class="space-y-2">
                            <?php foreach ($section['items'] as $item): ?>
                            <li class="flex items-start gap-2 text-sm text-gray-600">
                                <span class="text-indigo-500 mt-1">•</span>
                                <span><?php echo $item; ?></span>
                            </li>
                            <?php endforeach; ?>
                        </ul>
                        <?php endif; ?>
                    </div>
                    <?php endforeach; ?>
                </div>
            </div>
            <?php endforeach; ?>
        </div>
    </section>

    <!-- Performance Section -->
    <section id="performance" class="py-20 bg-gradient-to-br from-indigo-500 via-purple-500 to-pink-500 text-white">
        <div class="max-w-7xl mx-auto px-4">
            <div class="text-center mb-16">
                <h2 class="text-4xl font-bold mb-4">📈 性能优化数据</h2>
                <p class="text-white/80 max-w-2xl mx-auto">v<?php echo $config['version']; ?> 在性能方面的显著提升</p>
            </div>
            
            <div class="grid grid-cols-1 md:grid-cols-3 lg:grid-cols-5 gap-6 mb-12">
                <?php foreach ($performanceData as $perf): ?>
                <div class="bg-white/10 backdrop-blur-sm rounded-xl p-6 text-center">
                    <div class="text-sm text-white/70 mb-2"><?php echo $perf['metric']; ?></div>
                    <div class="text-3xl font-bold mb-1">
                        <?php if ($perf['positive']): ?>
                        <span class="text-green-300"><?php echo $perf['improvement']; ?></span>
                        <?php else: ?>
                        <span class="text-blue-300"><?php echo $perf['improvement']; ?></span>
                        <?php endif; ?>
                    </div>
                    <div class="text-sm text-white/60">
                        <?php echo $perf['v42']; ?> → <?php echo $perf['v44']; ?>
                    </div>
                </div>
                <?php endforeach; ?>
            </div>
            
            <div class="bg-white/10 backdrop-blur-sm rounded-xl p-6">
                <h3 class="font-semibold mb-4">兼容性</h3>
                <div class="grid grid-cols-1 md:grid-cols-3 gap-4">
                    <div class="bg-white/10 rounded-lg p-4">
                        <div class="text-lg font-medium mb-1">Android</div>
                        <div class="text-sm text-white/70">最低版本：8.0 (API 26)</div>
                        <div class="text-sm text-white/70">推荐版本：12.0+</div>
                    </div>
                    <div class="bg-white/10 rounded-lg p-4">
                        <div class="text-lg font-medium mb-1">iOS</div>
                        <div class="text-sm text-white/70">最低版本：14.0</div>
                        <div class="text-sm text-white/70">推荐版本：16.0+</div>
                    </div>
                    <div class="bg-white/10 rounded-lg p-4">
                        <div class="text-lg font-medium mb-1">HarmonyOS</div>
                        <div class="text-sm text-white/70">最低版本：3.0</div>
                        <div class="text-sm text-white/70">推荐版本：4.0+</div>
                    </div>
                </div>
            </div>
        </div>
    </section>

    <!-- Changelog Section -->
    <section id="changelog" class="py-20 bg-gray-50">
        <div class="max-w-5xl mx-auto px-4">
            <div class="text-center mb-12">
                <h2 class="text-4xl font-bold gradient-text mb-4">📝 版本更新日志</h2>
                <p class="text-gray-600">查看完整的版本更新记录</p>
            </div>
            
            <div class="space-y-6">
                <?php foreach ($changelog as $entry): ?>
                <div class="bg-white rounded-2xl shadow-lg overflow-hidden">
                    <div class="bg-gradient-to-r from-indigo-500 to-purple-500 px-6 py-4">
                        <div class="flex flex-wrap items-center justify-between gap-4">
                            <div>
                                <span class="text-xl font-bold text-white"><?php echo $entry['version']; ?></span>
                                <span class="text-white/70 ml-2"><?php echo $entry['date']; ?></span>
                            </div>
                            <?php if ($entry['version'] === 'v4.4 (Build 44)'): ?>
                            <span class="bg-yellow-400 text-yellow-900 px-3 py-1 rounded-full text-sm font-medium">最新版本</span>
                            <?php endif; ?>
                        </div>
                    </div>
                    
                    <div class="p-6">
                        <?php if (!empty($entry['new'])): ?>
                        <div class="mb-6">
                            <h4 class="flex items-center gap-2 text-green-600 font-semibold mb-3">
                                <span>🆕</span>
                                <span>新增功能</span>
                            </h4>
                            <ul class="space-y-2">
                                <?php foreach ($entry['new'] as $item): ?>
                                <li class="flex items-start gap-2 text-gray-600">
                                    <span class="text-green-500 mt-1">+</span>
                                    <span><?php echo $item; ?></span>
                                </li>
                                <?php endforeach; ?>
                            </ul>
                        </div>
                        <?php endif; ?>
                        
                        <?php if (!empty($entry['improvements'])): ?>
                        <div class="mb-6">
                            <h4 class="flex items-center gap-2 text-blue-600 font-semibold mb-3">
                                <span>🔧</span>
                                <span>优化改进</span>
                            </h4>
                            <ul class="space-y-2">
                                <?php foreach ($entry['improvements'] as $item): ?>
                                <li class="flex items-start gap-2 text-gray-600">
                                    <span class="text-blue-500 mt-1">→</span>
                                    <span><?php echo $item; ?></span>
                                </li>
                                <?php endforeach; ?>
                            </ul>
                        </div>
                        <?php endif; ?>
                        
                        <?php if (!empty($entry['fixes'])): ?>
                        <div>
                            <h4 class="flex items-center gap-2 text-orange-600 font-semibold mb-3">
                                <span>🐛</span>
                                <span>问题修复</span>
                            </h4>
                            <ul class="space-y-2">
                                <?php foreach ($entry['fixes'] as $item): ?>
                                <li class="flex items-start gap-2 text-gray-600">
                                    <span class="text-orange-500 mt-1">✓</span>
                                    <span><?php echo $item; ?></span>
                                </li>
                                <?php endforeach; ?>
                            </ul>
                        </div>
                        <?php endif; ?>
                    </div>
                </div>
                <?php endforeach; ?>
            </div>
        </div>
    </section>

    <!-- Footer -->
    <footer class="bg-gradient-to-br from-indigo-600 via-purple-600 to-pink-600 text-white py-16">
        <div class="max-w-5xl mx-auto px-4 text-center">
            <h2 class="text-2xl font-bold mb-4">🙏 致谢</h2>
            <p class="text-white/80 mb-6 max-w-2xl mx-auto">
                感谢每一位选择我们的用户！v<?php echo $config['version']; ?> 带来的全新体验，让 AI 陪伴更加自然、智能、贴心。从情感深化到生活助手，从情景剧本到娱乐社交，我们致力于打造最温暖的 AI 陪伴体验。
            </p>
            <p class="text-white/60 mb-8">您的支持是我们不断前进的动力！</p>
            
            <div class="bg-white/10 backdrop-blur-sm rounded-lg inline-block px-8 py-4 mb-8">
                <div class="flex flex-wrap justify-center gap-6">
                    <div>
                        <span class="text-white/60 text-sm">版本</span>
                        <p class="font-semibold">v<?php echo $config['version']; ?> (Build <?php echo $config['build']; ?>)</p>
                    </div>
                    <div>
                        <span class="text-white/60 text-sm">发布日期</span>
                        <p class="font-semibold"><?php echo $config['releaseDate']; ?></p>
                    </div>
                    <div>
                        <span class="text-white/60 text-sm">下次更新</span>
                        <p class="font-semibold">v<?php echo number_format($config['version'] + 0.1, 1); ?></p>
                    </div>
                </div>
            </div>
            
            <p class="text-white/60 text-sm">
                下次更新预告：v<?php echo number_format($config['version'] + 0.1, 1); ?> 将带来更强的多模态能力和社交互动功能，敬请期待！
            </p>
        </div>
    </footer>

    <script>
        // Smooth scroll for navigation links
        document.querySelectorAll('a[href^="#"]').forEach(anchor => {
            anchor.addEventListener('click', function(e) {
                e.preventDefault();
                const target = document.querySelector(this.getAttribute('href'));
                if (target) {
                    target.scrollIntoView({ behavior: 'smooth' });
                }
            });
        });
        
        // Add shadow to sticky nav on scroll
        const nav = document.querySelector('nav');
        window.addEventListener('scroll', () => {
            if (window.scrollY > 20) {
                nav.classList.add('shadow-md');
            } else {
                nav.classList.remove('shadow-md');
            }
        });
        
        // Animate feature cards on scroll
        const observer = new IntersectionObserver((entries) => {
            entries.forEach(entry => {
                if (entry.isIntersecting) {
                    entry.target.style.opacity = '1';
                    entry.target.style.transform = 'translateY(0)';
                }
            });
        }, { threshold: 0.1 });
        
        document.querySelectorAll('.feature-card').forEach(card => {
            card.style.opacity = '0';
            card.style.transform = 'translateY(20px)';
            card.style.transition = 'opacity 0.5s, transform 0.5s';
            observer.observe(card);
        });
    </script>
</body>
</html>