package com.example.ALin.ui.screens

import android.media.MediaPlayer
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.ALin.data.tts.LocalTtsEngineFactory
import com.example.ALin.data.tts.TtsDiagnosticInfo
import com.example.ALin.data.tts.TtsDownloadCenter
import com.example.ALin.data.tts.TtsEngineRegistry
import com.example.ALin.data.tts.TtsModelFile
import com.example.ALin.data.tts.TtsModelSpec
import com.example.ALin.data.tts.TtsModelTier
import com.example.ALin.data.tts.engines.LocalOnnxTtsEngine
import com.example.ALin.ui.components.GlassCard
import com.example.ALin.ui.components.GlassmorphicSurface
import kotlinx.coroutines.launch
import java.io.File

/**
 * 本地 TTS 模型详情页（v3.1 增强版）
 * 增加：发言人选择、语言选择、手动下载引导、体积校验优化
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocalTtsSettingsScreen(
    spec: TtsModelSpec,
    appContext: android.content.Context,
    onBack: () -> Unit,
    onOpenVoiceClone: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val clipboardManager = LocalClipboardManager.current
    val mediaPlayer = remember { MediaPlayer() }

    DisposableEffect(Unit) {
        onDispose {
            mediaPlayer.release()
        }
    }
    
    var engine by remember(spec.id) {
        mutableStateOf(
            TtsEngineRegistry.all().firstOrNull { it.info.id == "local-onnx:${spec.id}" } as? LocalOnnxTtsEngine
        )
    }
    var loadStatus by remember { mutableStateOf<String?>(null) }
    // v4.4 修复：从注册表获取引擎时，检查其是否已加载，避免每次进入页面都要重新加载
    var isEngineLoaded by remember(spec.id) {
        mutableStateOf(engine?.isLoaded == true)
    }
    var showManualDownloadDialog by remember { mutableStateOf<TtsModelFile?>(null) }
    var showDiagnostic by remember { mutableStateOf(false) }
    var diagnosticInfo by remember { mutableStateOf<TtsDiagnosticInfo?>(null) }

    // 推理设置状态
    var selectedVoiceId by remember(spec.id) { mutableStateOf<String?>(spec.referenceVoices.firstOrNull()) }
    var selectedLanguage by remember(spec.id) { mutableStateOf<String?>(spec.languages.firstOrNull()) }
    var customTestText by remember { mutableStateOf("") }

    val downloadCenter = remember(appContext) {
        (appContext.applicationContext as? com.example.ALin.AlinApplication)?.ttsDownloadCenter
            ?: TtsDownloadCenter(appContext.applicationContext)
    }
    val modelState by downloadCenter.observeModel(spec.id).collectAsState()

    val allFilesReady = remember(spec.id, modelState) {
        LocalTtsEngineFactory.isSpecFullyDownloaded(appContext, spec)
    }
    val fileStates = remember(spec.id, modelState, allFilesReady) {
        spec.files.associate { f ->
            val f2 = File(LocalTtsEngineFactory.modelDir(appContext, spec), f.fileName)
            f.fileName to (f2.exists() && f2.length() > 0 || (modelState.fileStates[f.fileName]?.isCompleted == true))
        }
    }
    val allDownloaded = allFilesReady && fileStates.isNotEmpty() && fileStates.values.all { it }
    val (tierColor, tierLabel) = tierStyle(spec.tier)
    val (familyAccent, familyIcon) = familyStyle(spec.family)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(spec.displayName, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "返回") } },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { ModelHeaderCard(spec, familyAccent, familyIcon, tierColor, tierLabel, allDownloaded, isEngineLoaded) }
            item { DescriptionCard(spec.description) }
            item { SpecsCard(spec) }
            
            // 发言人与语言选择区
            if (isEngineLoaded) {
                item {
                    SelectionCard(
                        spec = spec,
                        selectedVoiceId = selectedVoiceId,
                        selectedLanguage = selectedLanguage,
                        customTestText = customTestText,
                        onVoiceSelect = { selectedVoiceId = it },
                        onLanguageSelect = { selectedLanguage = it },
                        onCustomTextChange = { customTestText = it }
                    )
                }
            }

            item {
                SectionTitle(
                    title = "文件清单",
                    subtitle = "${fileStates.values.count { it }}/${fileStates.size} 已就绪"
                )
            }
            items(spec.files.size) { idx ->
                val f = spec.files[idx]
                FileRow(
                    fileName = f.fileName,
                    sizeBytes = f.approxSizeBytes,
                    isPresent = fileStates[f.fileName] == true,
                    accent = familyAccent,
                    isActive = modelState.fileStates[f.fileName]?.isActive == true,
                    progress = modelState.fileStates[f.fileName]?.progress ?: 0f,
                    errorMessage = modelState.fileStates[f.fileName]?.errorMessage,
                    enabled = spec.isAvailable,
                    onDownload = { downloadCenter.downloadFile(coroutineScope, spec, f) },
                    onManual = { showManualDownloadDialog = f }
                )
            }
            item { Spacer(modifier = Modifier.height(4.dp)) }
            if (!allDownloaded && spec.isAvailable) {
                item {
                    DownloadAllCta(
                        accent = familyAccent,
                        isActive = modelState.isActive,
                        progress = modelState.progress,
                        statusText = modelState.statusText,
                        displaySize = spec.displaySize,
                        onDownloadAll = { downloadCenter.downloadModel(coroutineScope, spec) },
                        onCancel = { downloadCenter.cancelModel(spec.id) }
                    )
                }
            } else if (!spec.isAvailable) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "该模型暂无可用的 ONNX 下载源，即将推出。",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            item {
                ActionBar(
                    isEngineLoaded = isEngineLoaded,
                    allDownloaded = allDownloaded,
                    onLoad = {
                        coroutineScope.launch {
                            var active = engine ?: TtsEngineRegistry.all().firstOrNull { it.info.id == "local-onnx:${spec.id}" } as? LocalOnnxTtsEngine
                            if (active == null && allDownloaded) {
                                val dao = com.example.ALin.data.db.AppDatabase.getDatabase(appContext).voiceProfileDao()
                                active = LocalTtsEngineFactory.registerSpec(appContext, spec, dao)
                                if (active != null) engine = active
                            }
                            if (active == null) {
                                loadStatus = if (allDownloaded) "❌ 引擎注册失败" else "❌ 请先下载全部文件"
                                return@launch
                            }
                            // v4.3：把 progress 回调接到 loadStatus，UI 能看到「正在创建 TTS session…」等实时进度
                            active.setProgressCallback { msg -> loadStatus = msg }
                            loadStatus = "加载中…"
                            val ok = active.load()
                            isEngineLoaded = ok
                            loadStatus = if (ok) {
                                "✅ 加载成功"
                            } else {
                                // v4.3 修复：显示 ONNX 实际报错（不再遮蔽为「检查 ONNX 文件」）
                                val detail = active.getLoadError()
                                if (detail.isNullOrBlank()) {
                                    "❌ 加载失败（未知原因，请查看 logcat 中 LocalChatterboxService/SherpaOnnxTtsService）"
                                } else {
                                    "❌ 加载失败：$detail"
                                }
                            }
                            // 加载结束后清空回调，避免影响后续动作
                            active.setProgressCallback {}
                        }
                    },
                    onUnload = { engine?.release(); isEngineLoaded = false; loadStatus = "已卸载" },
                    onTest = {
                        val activeEngine = engine ?: return@ActionBar
                        coroutineScope.launch {
                            loadStatus = "试音中…"
                            // v4.3：把 synthesize 进度也接进 loadStatus，
                            // 这样「TTS 主模型推理中…」和「声码器解码中…」能实时看到
                            activeEngine.setProgressCallback { msg -> loadStatus = msg }
                            
                            // 优先使用自定义文本，否则根据语言选择默认试音文本
                            val testText = if (customTestText.isNotBlank()) {
                                customTestText
                            } else {
                                when {
                                    selectedLanguage?.lowercase() == "zh" ->
                                        "你好，这是 ${spec.shortName} 的本地试音。"
                                    selectedLanguage?.lowercase() == "ja" ->
                                        "こんにちは、これはローカル音声テストです。"
                                    else ->
                                        "Hello! This is a local voice test for ${spec.shortName}."
                                }
                            }

                            val r = activeEngine.synthesize(
                                text = testText,
                                voice = selectedVoiceId?.let { com.example.ALin.data.api.TtsVoiceItem(voice_id = "preset:$it", name = it) },
                                params = com.example.ALin.data.tts.TtsParams(language = selectedLanguage),
                                characterId = null
                            )
                            loadStatus = when (r) {
                                is com.example.ALin.data.tts.TtsResult.Success -> {
                                    // 更新诊断信息
                                    diagnosticInfo = activeEngine.getDiagnosticInfo()
                                    try {
                                        mediaPlayer.reset()
                                        mediaPlayer.setDataSource(r.audio.absolutePath)
                                        mediaPlayer.prepare()
                                        mediaPlayer.start()
                                        val diag = diagnosticInfo
                                        if (diag != null && diag.lastInferenceTimeMs > 0) {
                                            "✅ 试音成功 (${diag.lastInferenceTimeMs}ms, RTF ${"%.2f".format(diag.lastRtf)})"
                                        } else {
                                            "✅ 试音成功，正在播放"
                                        }
                                    } catch (e: Exception) {
                                        "❌ 播放失败：${e.message}"
                                    }
                                }
                                is com.example.ALin.data.tts.TtsResult.Failure -> "❌ 试音失败：${r.reason}"
                            }
                            // v4.3：试音完成/失败后清空回调
                            activeEngine.setProgressCallback {}
                        }
                    },
                    onVerify = {
                        coroutineScope.launch {
                            loadStatus = "正在校验完整性..."
                            val dir = LocalTtsEngineFactory.modelDir(appContext, spec)
                            val results = spec.files.map { f ->
                                val file = File(dir, f.fileName)
                                when {
                                    !file.exists() -> "${f.fileName}: ❌ 缺失"
                                    file.length() <= 0L -> "${f.fileName}: ❌ 空文件"
                                    !file.canRead() -> "${f.fileName}: ❌ 无读取权限"
                                    f.approxSizeBytes > 0L && (file.length() < f.approxSizeBytes / 2 || file.length() > f.approxSizeBytes * 2) ->
                                        "${f.fileName}: ⚠️ 体积 ${file.length() / 1024}KB 与估算差异较大"
                                    else -> "${f.fileName}: ✅ OK (${file.length() / 1024}KB)"
                                }
                            }
                            // v4.3 增强：额外校验 ONNX 外部数据文件是否能从 .onnx 同目录访问
                            val externalDataCheck = spec.files
                                .filter { it.fileName.endsWith(".onnx") }
                                .map { onnxFile ->
                                    val dataName = onnxFile.fileName + "_data"
                                    val dataFile = File(dir, dataName)
                                    when {
                                        !dataFile.exists() -> "$dataName: ❌ 缺失（外部权重未下载）"
                                        !dataFile.canRead() -> "$dataName: ❌ 无读取权限"
                                        dataFile.length() <= 0L -> "$dataName: ❌ 空文件"
                                        else -> "$dataName: ✅ OK (${dataFile.length() / 1024}KB)"
                                    }
                                }
                            loadStatus = "校验结果：\n" + (results + externalDataCheck).joinToString("\n")
                        }
                    },
                    onDelete = {
                        coroutineScope.launch {
                            engine?.release()
                            engine = null
                            isEngineLoaded = false
                            val dir = LocalTtsEngineFactory.modelDir(appContext, spec)
                            dir.deleteRecursively()
                            loadStatus = "✅ 模型文件已彻底删除"
                        }
                    }
                )
            }
            loadStatus?.let { item { StatusMessage(text = it) } }
            // v4.0: 诊断面板
            if (isEngineLoaded) {
                item {
                    DiagnosticPanel(
                        spec = spec,
                        engine = engine,
                        diagnosticInfo = diagnosticInfo,
                        showDiagnostic = showDiagnostic,
                        onToggle = { showDiagnostic = !showDiagnostic },
                        onRefresh = { diagnosticInfo = engine?.getDiagnosticInfo() },
                        appContext = appContext,
                        clipboardManager = clipboardManager
                    )
                }
            }
            if (spec.supportsVoiceClone) {
                item { VoiceCloneCta(onClick = onOpenVoiceClone, enabled = isEngineLoaded, accent = familyAccent) }
            }
            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }

    if (showManualDownloadDialog != null) {
        ManualDownloadDialog(
            file = showManualDownloadDialog!!,
            specId = spec.id,
            onDismiss = { showManualDownloadDialog = null },
            onCopy = { url -> clipboardManager.setText(AnnotatedString(url)) }
        )
    }
}

@Composable
private fun ModelHeaderCard(spec: TtsModelSpec, accent: Color, familyIcon: ImageVector, tierColor: Color, tierLabel: String, allDownloaded: Boolean, isEngineLoaded: Boolean) {
    val (statusLabel, statusColor, statusIcon) = when {
        isEngineLoaded -> Triple("已加载 · 可用", Color(0xFF66BB6A), Icons.Default.CloudDone)
        allDownloaded -> Triple("已下载 · 待加载", accent, Icons.Default.PendingActions)
        else -> Triple("未下载", Color(0xFFBDBDBD), Icons.Default.Download)
    }
    GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), elevation = 2.dp) {
        Box(modifier = Modifier.fillMaxWidth().background(Brush.horizontalGradient(listOf(accent.copy(alpha = 0.2f), accent.copy(alpha = 0.04f))))) {
            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(56.dp).clip(RoundedCornerShape(16.dp)).background(accent.copy(alpha = 0.22f)), contentAlignment = Alignment.Center) {
                    Icon(familyIcon, null, tint = accent, modifier = Modifier.size(28.dp))
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(spec.shortName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TierPill(tierLabel, tierColor)
                        Spacer(Modifier.width(6.dp))
                        Text("${spec.parameterSize} · ${spec.displaySize}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(statusIcon, null, tint = statusColor, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(statusLabel, style = MaterialTheme.typography.labelSmall, color = statusColor, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectionCard(
    spec: TtsModelSpec,
    selectedVoiceId: String?,
    selectedLanguage: String?,
    customTestText: String,
    onVoiceSelect: (String) -> Unit,
    onLanguageSelect: (String) -> Unit,
    onCustomTextChange: (String) -> Unit
) {
    GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("推理设置", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(12.dp))
            
            Text("目标语言", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                spec.languages.forEach { lang ->
                    FilterChip(
                        selected = selectedLanguage == lang,
                        onClick = { onLanguageSelect(lang) },
                        label = { Text(lang.uppercase()) }
                    )
                }
            }
            
            Spacer(Modifier.height(12.dp))
            
            Text("内置音色", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                spec.referenceVoices.forEach { vId ->
                    val name = vId.replace("preset_", "")
                        .replace("zf_", "中女-").replace("zm_", "中男-")
                        .replace("af_", "英女-").replace("am_", "英男-")
                        .replace("bf_", "英式女-").replace("bm_", "英式男-")
                    FilterChip(
                        selected = selectedVoiceId == vId,
                        onClick = { onVoiceSelect(vId) },
                        label = { Text(name) }
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Text("自定义试音文本（留空使用默认）", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
            Spacer(Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                BasicTextField(
                    value = customTestText,
                    onValueChange = onCustomTextChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    maxLines = 3,
                    decorationBox = @Composable { innerTextField: @Composable () -> Unit ->
                        if (customTestText.isEmpty()) {
                            Text(
                                "输入试音文本…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            )
                        }
                        innerTextField()
                    }
                )
            }
        }
    }
}

@Composable
private fun DescriptionCard(description: String) {
    GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), elevation = 1.dp) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("模型简介", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            Text(description, style = MaterialTheme.typography.bodyMedium, lineHeight = 20.sp)
        }
    }
}

@Composable
private fun SpecsCard(spec: TtsModelSpec) {
    GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), elevation = 1.dp) {
        Column(modifier = Modifier.padding(vertical = 8.dp)) {
            SectionTitleInline("规格参数")
            HorizontalDivider()
            SpecRow("参数量", spec.parameterSize)
            SpecRow("体积", spec.displaySize)
            SpecRow("支持克隆", if (spec.supportsVoiceClone) "✅ 支持" else "❌ 不支持")
            SpecRow("语言", spec.languages.joinToString(", "))
            SpecRow("许可", spec.source.license)
        }
    }
}

@Composable
private fun SpecRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun FileRow(
    fileName: String,
    sizeBytes: Long,
    isPresent: Boolean,
    accent: Color,
    isActive: Boolean,
    progress: Float,
    errorMessage: String?,
    enabled: Boolean = true,
    onDownload: () -> Unit,
    onManual: () -> Unit
) {
    GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), elevation = 0.dp) {
        Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (isPresent) Icons.Default.CheckCircle else if (isActive) Icons.Default.CloudSync else Icons.Default.Description,
                contentDescription = null,
                tint = if (isPresent || isActive) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(fileName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(if (isActive) "下载中 ${(progress.coerceIn(0f, 1f) * 100).toInt()}%" else "%.1f MB".format(sizeBytes / 1024.0 / 1024.0), style = MaterialTheme.typography.bodySmall, color = if (isActive) accent else MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onManual, modifier = Modifier.size(32.dp)) { Icon(Icons.Default.Info, "手动", tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(0.4f), modifier = Modifier.size(18.dp)) }
                if (!isPresent && !isActive) {
                    TextButton(onClick = onDownload, enabled = enabled) {
                        Text(if (enabled) "下载" else "暂不可用")
                    }
                } else if (isPresent) {
                    Text("就绪", style = MaterialTheme.typography.labelSmall, color = accent, fontWeight = FontWeight.Bold)
                }
            }
        }
        if (isActive) LinearProgressIndicator(progress = { progress.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth().height(2.dp), color = accent)
    }
}

@Composable
private fun DownloadAllCta(accent: Color, isActive: Boolean, progress: Float, statusText: String, displaySize: String, onDownloadAll: () -> Unit, onCancel: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = if (isActive) accent.copy(0.1f) else MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(if (isActive) Icons.Default.CloudSync else Icons.Default.Download, null, tint = accent)
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(if (isActive) "正在下载" else "一键下载全部", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(if (isActive) statusText else "约 $displaySize", style = MaterialTheme.typography.bodySmall)
                }
            }
            if (isActive) {
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth(), color = accent)
                TextButton(onClick = onCancel, modifier = Modifier.align(Alignment.End)) { Text("取消") }
            } else {
                Button(onClick = onDownloadAll, modifier = Modifier.fillMaxWidth().padding(top = 8.dp), colors = ButtonDefaults.buttonColors(containerColor = accent)) { Text("开始下载") }
            }
        }
    }
}

@Composable
private fun ActionBar(isEngineLoaded: Boolean, allDownloaded: Boolean, onLoad: () -> Unit, onUnload: () -> Unit, onTest: () -> Unit, onVerify: () -> Unit, onDelete: () -> Unit) {
    GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("操作", style = MaterialTheme.typography.labelLarge)
                TextButton(onClick = onVerify) { Icon(Icons.Default.VerifiedUser, null, Modifier.size(14.dp)); Spacer(Modifier.width(4.dp)); Text("完整性校验", fontSize = 12.sp) }
            }
            Button(onClick = onLoad, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) { Text(if (isEngineLoaded) "重新加载" else "加载引擎") }
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onTest, modifier = Modifier.weight(1f), enabled = isEngineLoaded) { Icon(Icons.Default.PlayArrow, null); Text("试音") }
                OutlinedButton(onClick = onUnload, modifier = Modifier.weight(1f), enabled = isEngineLoaded) { Icon(Icons.Default.PowerSettingsNew, null); Text("释放内存") }
                OutlinedButton(onClick = onDelete, modifier = Modifier.weight(1f), enabled = allDownloaded) { Icon(Icons.Default.Delete, null); Text("删除文件") }
            }
        }
    }
}

@Composable
private fun ManualDownloadDialog(file: TtsModelFile, specId: String, onDismiss: () -> Unit, onCopy: (String) -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        GlassCard(modifier = Modifier.fillMaxWidth().padding(16.dp), shape = RoundedCornerShape(24.dp)) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text("手动下载指引", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text("若下载缓慢，可复制链接至浏览器下载。下载后请将文件存放在：", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("/Android/data/com.example.ALin/files/models/tts/$specId/", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(vertical = 4.dp))
                Spacer(Modifier.height(12.dp))
                Text("文件名: ${file.fileName}", fontWeight = FontWeight.Bold)
                Button(onClick = { onCopy(file.url) }, modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) { Icon(Icons.Default.ContentCopy, null); Spacer(Modifier.width(8.dp)); Text("复制链接") }
                TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) { Text("确定") }
            }
        }
    }
}

@Composable
private fun StatusMessage(text: String) {
    val color = if (text.startsWith("✅")) Color(0xFF66BB6A) else if (text.startsWith("❌")) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
    Surface(modifier = Modifier.fillMaxWidth(), color = color.copy(0.1f), shape = RoundedCornerShape(12.dp)) {
        Text(text, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodySmall, color = color)
    }
}

@Composable
private fun VoiceCloneCta(onClick: () -> Unit, enabled: Boolean, accent: Color) {
    Button(onClick = onClick, enabled = enabled, modifier = Modifier.fillMaxWidth().height(50.dp), shape = RoundedCornerShape(14.dp), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8E24AA))) {
        Icon(Icons.Default.Mic, null); Spacer(Modifier.width(8.dp)); Text(if (enabled) "声音克隆" else "请先加载引擎")
    }
}

@Composable private fun TierPill(l: String, c: Color) = Box(Modifier.clip(RoundedCornerShape(8.dp)).background(c.copy(0.15f)).padding(horizontal = 6.dp, vertical = 2.dp)) { Text(l, style = MaterialTheme.typography.labelSmall, color = c, fontWeight = FontWeight.Bold) }
@Composable private fun SectionTitle(title: String, subtitle: String) = Column(Modifier.padding(vertical = 4.dp)) { Text(title, fontWeight = FontWeight.Bold); Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
@Composable private fun SectionTitleInline(t: String) = Text(t, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
@Composable private fun HorizontalDivider() = androidx.compose.material3.HorizontalDivider(Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

private fun tierStyle(tier: TtsModelTier): Pair<Color, String> = when (tier) {
    TtsModelTier.ULTRA_LIGHT -> Color(0xFF42A5F5) to "极速"
    TtsModelTier.LIGHT -> Color(0xFF66BB6A) to "轻量"
    TtsModelTier.BALANCED -> Color(0xFFFFA726) to "均衡"
    TtsModelTier.QUALITY -> Color(0xFFEF5350) to "高质量"
}

private fun familyStyle(f: String): Pair<Color, ImageVector> = when (f.lowercase()) {
    "kokoro" -> Color(0xFF42A5F5) to Icons.Default.GraphicEq
    "chatterbox" -> Color(0xFF66BB6A) to Icons.Default.Mic
    else -> Color(0xFF90A4AE) to Icons.Default.Memory
}

/**
 * v4.0 诊断面板：显示推理引擎状态、性能指标、模型文件详情
 */
@Composable
private fun DiagnosticPanel(
    spec: TtsModelSpec,
    engine: LocalOnnxTtsEngine?,
    diagnosticInfo: TtsDiagnosticInfo?,
    showDiagnostic: Boolean,
    onToggle: () -> Unit,
    onRefresh: () -> Unit,
    appContext: android.content.Context,
    clipboardManager: androidx.compose.ui.platform.ClipboardManager
) {
    GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.BugReport,
                        null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("调试诊断", style = MaterialTheme.typography.labelLarge)
                }
                Row {
                    if (showDiagnostic) {
                        TextButton(onClick = onRefresh) {
                            Icon(Icons.Default.Refresh, null, Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("刷新", fontSize = 12.sp)
                        }
                    }
                    TextButton(onClick = onToggle) {
                        Text(if (showDiagnostic) "收起" else "展开", fontSize = 12.sp)
                    }
                }
            }

            if (showDiagnostic) {
                Spacer(Modifier.height(8.dp))
                HorizontalDivider()
                Spacer(Modifier.height(8.dp))

                // 引擎基本信息
                DiagRow("引擎类型", diagnosticInfo?.engineType ?: "onnxruntime")
                DiagRow("模型族", spec.family)
                DiagRow("模型目录", LocalTtsEngineFactory.modelDir(appContext, spec).absolutePath)

                // 采样率与说话人数
                diagnosticInfo?.sampleRate?.let {
                    if (it > 0) DiagRow("模型采样率", "${it}Hz")
                }
                diagnosticInfo?.numSpeakers?.let {
                    if (it > 0) DiagRow("说话人数", "$it")
                }

                // 加载耗时
                diagnosticInfo?.loadTimeMs?.let {
                    if (it > 0) DiagRow("加载耗时", "${it}ms")
                }

                // 推理性能
                val diag = diagnosticInfo
                if (diag != null && diag.lastInferenceTimeMs > 0) {
                    Spacer(Modifier.height(8.dp))
                    Text("推理性能", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(4.dp))
                    DiagRow("推理耗时", "${diag.lastInferenceTimeMs}ms")
                    DiagRow("音频时长", "${diag.lastAudioDurationMs}ms")
                    DiagRow("RTF", "%.3f".format(diag.lastRtf))
                    DiagRow("采样数", "${diag.lastSampleCount}")
                    DiagRow("文本长度", "${diag.lastTextLength} 字符")
                    DiagRow("说话人ID", "${diag.lastSid}")
                    DiagRow("语速", "${diag.lastSpeed}x")
                    if (diag.lastSampleRate > 0) {
                        DiagRow("推理采样率", "${diag.lastSampleRate}Hz")
                    }
                }

                // 错误信息
                val error = diagnosticInfo?.lastError ?: diagnosticInfo?.errorMessage
                if (error != null) {
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.error.copy(0.1f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            "错误: $error",
                            modifier = Modifier.padding(8.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }

                // 模型文件详情
                Spacer(Modifier.height(8.dp))
                Text("模型文件", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(4.dp))
                val dir = LocalTtsEngineFactory.modelDir(appContext, spec)
                spec.files.forEach { f ->
                    val file = File(dir, f.fileName)
                    val status = when {
                        !file.exists() -> "❌ 缺失"
                        file.length() <= 0L -> "❌ 空文件"
                        else -> "✅ ${file.length() / 1024}KB"
                    }
                    DiagRow(f.fileName, status)
                }

                // 引擎可用音色数
                if (engine != null) {
                    Spacer(Modifier.height(8.dp))
                    Text("引擎信息", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(4.dp))
                    DiagRow("引擎ID", engine.info.id)
                    DiagRow("可用性", engine.info.availability.hint)
                    DiagRow("采样率", "${engine.getSampleRate()}Hz")
                    DiagRow("说话人数", "${engine.getNumSpeakers()}")
                }

                // 复制诊断信息按钮
                Spacer(Modifier.height(12.dp))
                val diagSummary = diagnosticInfo?.summary()
                if (diagSummary != null) {
                    TextButton(
                        onClick = { clipboardManager.setText(AnnotatedString(diagSummary)) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.ContentCopy, null, Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("复制诊断信息", fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun DiagRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
    }
}
