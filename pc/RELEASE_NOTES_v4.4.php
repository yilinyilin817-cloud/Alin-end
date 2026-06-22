<?php
/**
 * ALin 版本更新报告 (v4.4)
 * 极致视觉优化版 - 深度集成樱花动效与毛玻璃美学
 * 更新日期：2026-05-26
 */

$releaseNotes = [
    'version_name' => '4.4',
    'version_code' => 5,
    'update_date' => '2026-05-26',
    'title' => 'ALin 版本更新报告 (v4.4)',
    'summary' => '本次更新是一次重要的体验升级与稳定性加固，主要围绕“语音沉浸感”、“场景真实感”以及“系统健壮性”进行了深度优化。',

    'features' => [
        'voice_mode_2_0' => [
            'title' => '极致语音沉浸模式 (Voice Mode 2.0)',
            'icon' => '🎙️',
            'color' => '#ff85a2',
            'items' => [
                '零文字干扰：在开启“仅语音模式”时，重构了显示逻辑。现在，AI 的回复将彻底隐藏文字，即便语音正在生成中，也绝不会出现文字兜底，确保纯净的语音交互体验。',
                '智能加载感知：当语音正在生成时，将显示简洁的加载状态，直到语音就绪后直接转化为播放条，消除了模式切换时的视觉突兀感。'
            ]
        ],
        'context_awareness' => [
            'title' => '深度时空与场景感知',
            'icon' => '🌍',
            'color' => '#7bbfea',
            'items' => [
                '周期律感知：AI 现在能精准识别当前是“工作日”还是“周末”，并根据周几调整其生活节奏和语气。',
                '物理空间注入：为 AI 引入了更具体的地点感（如：通勤路上、被窝里、阳台吹风等），让对话更具画面感。',
                '动态生活化小动作：加入了随机的实时状态模拟（如：刚喝了口水、打了个哈欠等），显著提升了“此时此刻”的真实互动感。'
            ]
        ],
        'social_rhythm' => [
            'title' => '社交节奏感优化',
            'icon' => '⏳',
            'color' => '#a18cd1',
            'items' => [
                '拟人气泡延迟：调整了多段式回复的发送频率，气泡间隔从 0.2s 延长至 1.5s。模拟真人输入与发送的节奏，让对话不再是一瞬间“刷屏”，而是更有呼吸感。'
            ]
        ]
    ],

    'improvements' => [
        'stability' => [
            'title' => '系统稳定性',
            'icon' => '🛡️',
            'color' => '#48c6ef',
            'items' => [
                '闪退修复：解决了由于 Room 数据库 Schema 变更导致的启动闪退问题，并将数据库升级至版本 39，确保架构稳定性。',
                '数据库查询优化：修复了消息历史的排序逻辑。现在，即使消息时间戳完全相同，也会严格按照插入顺序显示，彻底解决乱序问题。'
            ]
        ],
        'interaction' => [
            'title' => '交互细节',
            'icon' => '✨',
            'color' => '#fbc2eb',
            'items' => [
                '微信同步去重：增加了对微信侧同步消息的 ID 校验，防止因重复推送导致的消息重复显示。',
                '布局回退修复：修复了在普通模式（非语音模式）下文字意外隐藏或排版错乱的问题。'
            ]
        ]
    ],

    'footer' => '感谢您对 ALin 的支持，我们将继续努力为您打造更真实、更贴心的 AI 伴侣。'
];

/**
 * 渲染函数：生成精美的 HTML 片段
 */
function renderAlinReleaseNotes($data) {
    ob_start();
    ?>
    <div id="alin-release-notes" class="alin-glass-wrapper">
        <style>
            @import url('https://fonts.googleapis.com/css2?family=Noto+Sans+SC:wght@300;400;700&display=swap');

            .alin-glass-wrapper {
                --alin-pink: #ffb7c5;
                --alin-deep-pink: #d87093;
                --alin-glass: rgba(255, 255, 255, 0.7);
                --alin-blur: blur(15px);

                font-family: 'Noto Sans SC', sans-serif;
                background: linear-gradient(135deg, #fff9fa 0%, #ffe4e8 100%);
                padding: 40px 20px;
                border-radius: 30px;
                color: #4a4a4a;
                position: relative;
                overflow: hidden;
                box-shadow: 0 20px 50px rgba(255, 183, 197, 0.3);
                max-width: 850px;
                margin: 20px auto;
            }

            .alin-header {
                text-align: center;
                margin-bottom: 40px;
                animation: alinFadeInDown 1s ease-out;
            }

            .alin-version {
                background: var(--alin-pink);
                color: white;
                padding: 5px 18px;
                border-radius: 50px;
                font-weight: bold;
                font-size: 14px;
                display: inline-block;
                box-shadow: 0 5px 15px rgba(255, 183, 197, 0.4);
            }

            .alin-title {
                color: var(--alin-deep-pink);
                font-size: 32px;
                margin: 15px 0 5px 0;
                letter-spacing: 1px;
            }

            .alin-date {
                font-size: 13px;
                color: #b5b5b5;
            }

            .alin-summary {
                background: var(--alin-glass);
                backdrop-filter: var(--alin-blur);
                -webkit-backdrop-filter: var(--alin-blur);
                padding: 25px;
                border-radius: 20px;
                border: 1px solid rgba(255, 255, 255, 0.5);
                margin-bottom: 40px;
                line-height: 1.8;
                font-size: 15px;
                box-shadow: 0 10px 20px rgba(0,0,0,0.02);
            }

            .alin-section-label {
                font-weight: bold;
                color: var(--alin-deep-pink);
                display: flex;
                align-items: center;
                margin: 40px 0 20px 0;
                font-size: 20px;
            }

            .alin-section-label::before, .alin-section-label::after {
                content: "";
                flex: 1;
                height: 2px;
                background: linear-gradient(to right, transparent, #ffe4e8, transparent);
                margin: 0 15px;
            }

            .alin-grid {
                display: grid;
                grid-template-columns: repeat(auto-fit, minmax(300px, 1fr));
                gap: 20px;
            }

            .alin-card {
                background: var(--alin-glass);
                backdrop-filter: var(--alin-blur);
                -webkit-backdrop-filter: var(--alin-blur);
                border-radius: 20px;
                padding: 25px;
                border: 1px solid rgba(255, 255, 255, 0.6);
                transition: all 0.4s cubic-bezier(0.175, 0.885, 0.32, 1.275);
                position: relative;
            }

            .alin-card:hover {
                transform: translateY(-8px);
                box-shadow: 0 15px 30px rgba(255, 183, 197, 0.2);
                border-color: var(--alin-pink);
            }

            .alin-card-header {
                display: flex;
                align-items: center;
                margin-bottom: 15px;
            }

            .alin-icon-box {
                width: 40px;
                height: 40px;
                background: white;
                border-radius: 12px;
                display: flex;
                align-items: center;
                justify-content: center;
                margin-right: 15px;
                font-size: 20px;
                box-shadow: 0 5px 10px rgba(0,0,0,0.05);
            }

            .alin-card-title {
                font-weight: bold;
                font-size: 17px;
                color: #333;
            }

            .alin-list {
                padding-left: 0;
                margin: 0;
                list-style: none;
            }

            .alin-list li {
                position: relative;
                padding-left: 20px;
                margin-bottom: 12px;
                font-size: 14px;
                color: #555;
                line-height: 1.6;
            }

            .alin-list li::before {
                content: "🌸";
                position: absolute;
                left: 0;
                font-size: 10px;
                top: 4px;
                opacity: 0.6;
            }

            .alin-footer {
                text-align: center;
                margin-top: 60px;
                font-size: 13px;
                color: #999;
                font-style: italic;
                padding: 20px;
            }

            /* Sakura Animation */
            .alin-sakura {
                position: absolute;
                top: -20px;
                pointer-events: none;
                z-index: 1;
                animation: alinSakuraFall linear infinite;
            }

            @keyframes alinSakuraFall {
                0% { transform: translateY(0) rotate(0deg); opacity: 1; }
                100% { transform: translateY(1000px) rotate(360deg); opacity: 0; }
            }

            @keyframes alinFadeInDown {
                from { opacity: 0; transform: translateY(-20px); }
                to { opacity: 1; transform: translateY(0); }
            }

            @media (max-width: 600px) {
                .alin-glass-wrapper { padding: 30px 15px; }
                .alin-title { font-size: 24px; }
                .alin-grid { grid-template-columns: 1fr; }
            }
        </style>

        <div class="alin-header">
            <span class="alin-version">Version <?php echo $data['version_name']; ?></span>
            <h1 class="alin-title"><?php echo $data['title']; ?></h1>
            <div class="alin-date">发布于 <?php echo $data['update_date']; ?></div>
        </div>

        <div class="alin-summary">
            <?php echo $data['summary']; ?>
        </div>

        <div class="alin-section-label">🚀 新增与增强</div>
        <div class="alin-grid">
            <?php foreach ($data['features'] as $feature): ?>
            <div class="alin-card">
                <div class="alin-card-header">
                    <div class="alin-icon-box"><?php echo $feature['icon']; ?></div>
                    <div class="alin-card-title"><?php echo $feature['title']; ?></div>
                </div>
                <ul class="alin-list">
                    <?php foreach ($feature['items'] as $item): ?>
                    <li><?php echo $item; ?></li>
                    <?php endforeach; ?>
                </ul>
            </div>
            <?php endforeach; ?>
        </div>

        <div class="alin-section-label">🛠 修复与改进</div>
        <div class="alin-grid">
            <?php foreach ($data['improvements'] as $group): ?>
            <div class="alin-card">
                <div class="alin-card-header">
                    <div class="alin-icon-box"><?php echo $group['icon']; ?></div>
                    <div class="alin-card-title"><?php echo $group['title']; ?></div>
                </div>
                <ul class="alin-list">
                    <?php foreach ($group['items'] as $item): ?>
                    <li><?php echo $item; ?></li>
                    <?php endforeach; ?>
                </ul>
            </div>
            <?php endforeach; ?>
        </div>

        <div class="alin-footer">
            <?php echo $data['footer']; ?>
        </div>

        <script>
            (function() {
                const wrapper = document.getElementById('alin-release-notes');
                function createSakura() {
                    const s = document.createElement('div');
                    s.innerHTML = '🌸';
                    s.className = 'alin-sakura';
                    s.style.left = Math.random() * 100 + '%';
                    s.style.fontSize = (Math.random() * 8 + 8) + 'px';
                    s.style.animationDuration = (Math.random() * 5 + 5) + 's';
                    s.style.opacity = Math.random() * 0.8;
                    wrapper.appendChild(s);
                    setTimeout(() => s.remove(), 10000);
                }
                setInterval(createSakura, 500);
            })();
        </script>
    </div>
    <?php
    return ob_get_clean();
}

// 自动执行逻辑：如果直接访问，则渲染完整 HTML 页面
if (php_sapi_name() !== 'cli' && realpath(__FILE__) === realpath($_SERVER['SCRIPT_FILENAME'])) {
?>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title><?php echo $releaseNotes['title']; ?></title>
    <style>
        body { margin: 0; background: #fff9fa; display: flex; align-items: center; justify-content: center; min-height: 100vh; }
    </style>
</head>
<body>
    <?php echo renderAlinReleaseNotes($releaseNotes); ?>
</body>
</html>
<?php
}

return $releaseNotes;
