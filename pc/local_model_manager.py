import os
import sys
import json
import time
import hashlib
import shutil
import subprocess
import threading
from typing import List, Dict, Any, Optional, Callable
from dataclasses import dataclass, field
from urllib.parse import urlparse


@dataclass
class ModelInfo:
    id: str
    name: str
    provider: str
    family: str  # "tts" / "asr" / "vad" / "emotion"
    size: int
    version: str
    description: str
    download_url: str
    mirrors: List[str] = field(default_factory=list)
    checksum: str = ""
    installed: bool = False
    install_path: str = ""
    status: str = "available"
    # 解压选项
    extract_type: str = "zip"  # zip / tar.bz2 / tar.gz / none
    extracted_executable: str = ""  # 解压后需要保留的子目录或可执行路径
    # 类别
    tag: str = ""  # 额外标记: "online" 表示无需下载


@dataclass
class DownloadProgress:
    model_id: str
    progress: int
    speed: float
    status: str
    downloaded_bytes: int = 0
    total_bytes: int = 0
    error: Optional[str] = None


class LocalModelManager:
    _instance = None
    _lock = threading.Lock()

    # ================================================================
    # 模型存放位置
    #   - Windows: %USERPROFILE%\.alin\models\
    #   - Linux/macOS: ~/.alin/models/
    # - 进程被沙箱限制时回退到项目下的 .alin/models
    # ================================================================
    @staticmethod
    def _resolve_model_base_path() -> str:
        candidates = [
            os.path.join(os.path.expanduser("~"), ".alin", "models"),
            os.path.join(os.getcwd(), ".alin", "models"),
            os.path.join(os.path.dirname(__file__), ".alin", "models"),
        ]
        for c in candidates:
            try:
                os.makedirs(c, exist_ok=True)
                # 探测是否可写
                test_file = os.path.join(c, ".write_test")
                with open(test_file, 'w') as f:
                    f.write("1")
                os.remove(test_file)
                return c
            except (OSError, PermissionError):
                continue
        # 最后回退
        return candidates[-1]

    MODEL_BASE_PATH = _resolve_model_base_path()
    STATE_FILE = os.path.join(os.path.dirname(MODEL_BASE_PATH), "model_state.json")

    # ================================================================
    # 内置模型目录 - 不依赖远程 index.json，确保离线可用
    # 数据源:
    #   - Vosk 模型来自 alphacephei.com (Apache-2.0)
    #   - Coqui 模型来自 GitHub releases
    #   - edge-tts 为在线服务，无需下载
    # ================================================================
    BUILTIN_MODELS: List[Dict[str, Any]] = [
        # ------------------------ ASR 模型 ------------------------
        {
            "id": "vosk-zh-cn-small",
            "name": "Vosk 中文小模型 (42MB)",
            "provider": "vosk",
            "family": "asr",
            "size": 42 * 1024 * 1024,
            "version": "0.1",
            "description": "Vosk 开源离线中文语音识别模型，~42MB，无需联网。\n"
                           "适合 PC 端语音通话的实时识别。",
            "tag": "",
            "download_url": "https://alphacephei.com/vosk/models/vosk-model-small-cn-0.22.zip",
            "mirrors": [
                "https://hf-mirror.com/alphacep/vosk-model-small-cn-0.22/resolve/main",
                "https://github.com/alphacep/vosk-api/releases",
            ],
            "extract_type": "zip",
            "extracted_executable": "vosk-model-small-cn-0.22",
        },
        {
            "id": "vosk-zh-cn-big",
            "name": "Vosk 中文大模型 (1.3GB)",
            "provider": "vosk",
            "family": "asr",
            "size": 1.3 * 1024 * 1024 * 1024,
            "version": "0.1",
            "description": "Vosk 高精度中文语音识别模型，~1.3GB，离线可用。\n"
                           "准确率比 small 模型高约 30%。",
            "tag": "",
            "download_url": "https://alphacephei.com/vosk/models/vosk-model-cn-0.22.zip",
            "mirrors": [
                "https://hf-mirror.com/alphacep/vosk-model-cn-0.22/resolve/main",
            ],
            "extract_type": "zip",
            "extracted_executable": "vosk-model-cn-0.22",
        },
        {
            "id": "vosk-en-small",
            "name": "Vosk 英文小模型 (40MB)",
            "provider": "vosk",
            "family": "asr",
            "size": 40 * 1024 * 1024,
            "version": "0.1",
            "description": "Vosk 开源离线英文语音识别模型，~40MB。",
            "tag": "",
            "download_url": "https://alphacephei.com/vosk/models/vosk-model-small-en-us-0.15.zip",
            "mirrors": [
                "https://hf-mirror.com/alphacep/vosk-model-small-en-us-0.15/resolve/main",
            ],
            "extract_type": "zip",
            "extracted_executable": "vosk-model-small-en-us-0.15",
        },
        # ------------------------ TTS 模型 ------------------------
        {
            "id": "edge-tts-online",
            "name": "Edge TTS (在线免费)",
            "provider": "edge-tts",
            "family": "tts",
            "size": 0,
            "version": "1.0",
            "description": "Microsoft Edge 浏览器的免费在线 TTS 服务。\n"
                           "支持 100+ 语言音色（zh-CN-XiaoxiaoNeural、en-US-AriaNeural 等）。\n"
                           "无需下载模型，安装 edge-tts Python 包即可。",
            "tag": "online",
            "download_url": "",
            "mirrors": [],
            "extract_type": "none",
        },
        {
            "id": "coqui-vits-zh",
            "name": "Coqui VITS 中文模型 (115MB)",
            "provider": "coqui",
            "family": "tts",
            "size": 115 * 1024 * 1024,
            "version": "1.0",
            "description": "Coqui VITS 中文 TTS 模型，~115MB。\n"
                           "完全离线推理，音质自然。",
            "tag": "",
            "download_url": "",
            "mirrors": [
                "https://github.com/coqui-ai/TTS/releases/download/v0.13.3/vits-zh.tar.bz2",
            ],
            "extract_type": "tar.bz2",
        },
        # ------------------------ VAD 模型 ------------------------
        {
            "id": "silero-vad-onnx",
            "name": "Silero VAD (1.6MB)",
            "provider": "silero-vad",
            "family": "vad",
            "size": 1.6 * 1024 * 1024,
            "version": "v5",
            "description": "Silero VAD v5 语音活动检测模型，~1.6MB。\n"
                           "用于检测人声片段，过滤静音。",
            "tag": "",
            "download_url": "https://github.com/snakers4/silero-vad/raw/master/files/silero_vad.onnx",
            "mirrors": [
                "https://gh-proxy.com/https://github.com/snakers4/silero-vad/raw/master/files/silero_vad.onnx",
                "https://hf-mirror.com/onnx-community/silero-vad/resolve/main/onnx/model.onnx",
            ],
            "extract_type": "none",
        },
    ]

    def __new__(cls, *args, **kwargs):
        if not cls._instance:
            with cls._lock:
                if not cls._instance:
                    cls._instance = super().__new__(cls)
        return cls._instance

    def __init__(self):
        if hasattr(self, '_initialized'):
            return
        self._initialized = True

        self._models: List[ModelInfo] = []
        self._local_service_proc = None
        self._service_port = 8080
        self._download_threads: Dict[str, threading.Thread] = {}
        self._download_callbacks: Dict[str, Callable] = {}
        self._download_cancel_flags: Dict[str, threading.Event] = {}

        self._ensure_paths()
        self._load_state()
        self._load_local_models()

    def _ensure_paths(self):
        os.makedirs(self.MODEL_BASE_PATH, exist_ok=True)
        for family in ("tts", "asr", "vad", "emotion"):
            os.makedirs(os.path.join(self.MODEL_BASE_PATH, family), exist_ok=True)

    # ============================================================
    # 状态持久化：记录已安装的本地模型，避免每次扫描全盘
    # ============================================================
    def _load_state(self):
        self._state: Dict[str, Dict[str, Any]] = {}
        if os.path.exists(self.STATE_FILE):
            try:
                with open(self.STATE_FILE, 'r', encoding='utf-8') as f:
                    self._state = json.load(f)
            except Exception:
                self._state = {}

    def _save_state(self):
        try:
            os.makedirs(os.path.dirname(self.STATE_FILE), exist_ok=True)
            with open(self.STATE_FILE, 'w', encoding='utf-8') as f:
                json.dump(self._state, f, ensure_ascii=False, indent=2)
        except Exception as e:
            print(f"[ModelManager] Failed to save state: {e}")

    def _load_local_models(self):
        """扫描本地磁盘，更新已安装状态。"""
        for spec in self.BUILTIN_MODELS:
            local_path = self._get_model_local_path(spec["id"])
            if os.path.exists(local_path):
                self._state[spec["id"]] = {
                    "install_path": local_path,
                    "installed_at": self._state.get(spec["id"], {}).get("installed_at", 0),
                }

    def get_builtin_specs(self) -> List[Dict[str, Any]]:
        """返回内置目录的原始 spec 数据。"""
        return list(self.BUILTIN_MODELS)

    def fetch_model_index(self) -> List[ModelInfo]:
        """返回内置模型目录。

        为保证离线可用，不再访问远程 index.json。"""
        self._models = []
        for spec in self.BUILTIN_MODELS:
            model_info = ModelInfo(
                id=spec["id"],
                name=spec["name"],
                provider=spec["provider"],
                family=spec.get("family", "tts"),
                size=spec.get("size", 0),
                version=spec.get("version", "1.0"),
                description=spec.get("description", ""),
                download_url=spec.get("download_url", ""),
                mirrors=spec.get("mirrors", []),
                checksum=spec.get("checksum", ""),
                extract_type=spec.get("extract_type", "none"),
                extracted_executable=spec.get("extracted_executable", ""),
                tag=spec.get("tag", ""),
                installed=False,
            )
            local_path = self._get_model_local_path(model_info.id)
            state = self._state.get(model_info.id)
            if state and os.path.exists(local_path):
                model_info.installed = True
                model_info.install_path = local_path
                model_info.status = "installed"
            elif model_info.tag == "online":
                # 在线服务默认标记为已就绪（无需安装）
                model_info.installed = True
                model_info.status = "installed"
            self._models.append(model_info)
        return self._models

    def _get_fallback_models(self) -> List[ModelInfo]:
        return self.fetch_model_index()

    def get_models(self, family: Optional[str] = None) -> List[ModelInfo]:
        if not self._models:
            self.fetch_model_index()
        if family:
            return [m for m in self._models if m.family == family]
        return list(self._models)

    def get_model_by_id(self, model_id: str) -> Optional[ModelInfo]:
        for m in self._models:
            if m.id == model_id:
                return m
        for spec in self.BUILTIN_MODELS:
            if spec["id"] == model_id:
                self.fetch_model_index()
                for m in self._models:
                    if m.id == model_id:
                        return m
                return None
        return None

    def _get_model_local_path(self, model_id: str) -> str:
        spec = next((s for s in self.BUILTIN_MODELS if s["id"] == model_id), None)
        family = spec.get("family", "tts") if spec else "tts"
        return os.path.join(self.MODEL_BASE_PATH, family, model_id)

    def get_installed_path(self, model_id: str) -> Optional[str]:
        """获取已安装模型的本地路径，未安装则返回 None。"""
        state = self._state.get(model_id)
        if not state:
            return None
        path = state.get("install_path", "")
        if path and os.path.exists(path):
            return path
        return None

    def is_installed(self, model_id: str) -> bool:
        return self.get_installed_path(model_id) is not None

    # ============================================================
    # 下载管理
    # ============================================================
    def download_model(
        self,
        model_id: str,
        progress_callback: Optional[Callable[[DownloadProgress], None]] = None
    ):
        model = self.get_model_by_id(model_id)
        if not model:
            if progress_callback:
                progress_callback(DownloadProgress(model_id, 0, 0, "模型不存在", error="NOT_FOUND"))
            return

        if model.installed:
            if progress_callback:
                progress_callback(DownloadProgress(model_id, 100, 0, "已安装"))
            return

        if model.tag == "online":
            if progress_callback:
                progress_callback(DownloadProgress(model_id, 100, 0, "在线服务，无需下载"))
            return

        if not model.download_url:
            if progress_callback:
                progress_callback(DownloadProgress(
                    model_id, 0, 0, "暂不支持下载",
                    error="NO_URL"))
            return

        if model_id in self._download_threads and self._download_threads[model_id].is_alive():
            if progress_callback:
                progress_callback(DownloadProgress(model_id, 0, 0, "正在下载中"))
            return

        self._download_callbacks[model_id] = progress_callback
        cancel_event = threading.Event()
        self._download_cancel_flags[model_id] = cancel_event

        thread = threading.Thread(
            target=self._download_model_thread,
            args=(model, cancel_event),
            daemon=True,
        )
        self._download_threads[model_id] = thread
        thread.start()

    def cancel_download(self, model_id: str):
        if model_id in self._download_cancel_flags:
            self._download_cancel_flags[model_id].set()

    def _download_model_thread(self, model: ModelInfo, cancel_event: threading.Event):
        import requests

        def report(status: str, progress: int = 0, speed: float = 0.0,
                   downloaded: int = 0, total: int = 0, error: Optional[str] = None):
            cb = self._download_callbacks.get(model.id)
            if cb:
                try:
                    cb(DownloadProgress(
                        model_id=model.id,
                        progress=progress,
                        speed=speed,
                        status=status,
                        downloaded_bytes=downloaded,
                        total_bytes=total,
                        error=error,
                    ))
                except Exception as e:
                    print(f"[ModelManager] callback error: {e}")

        try:
            local_path = self._get_model_local_path(model.id)
            os.makedirs(local_path, exist_ok=True)
            temp_path = os.path.join(local_path, model.id + ".part")

            # 候选 URL：主源 + 镜像，按顺序回退
            urls = [model.download_url] + list(model.mirrors)
            # 对每个 URL，去掉空字符串
            urls = [u for u in urls if u]
            # 对文件型 URL（zip / tar.bz2 / 单一 .onnx）才下载
            if model.extract_type == "none":
                # 单文件下载到 local_path/<model.id>
                file_name = os.path.basename(urlparse(model.download_url).path) or (model.id + ".bin")
                target_file = os.path.join(local_path, file_name)
            else:
                target_file = temp_path

            last_error: Optional[Exception] = None
            for idx, url in enumerate(urls):
                if cancel_event.is_set():
                    report("已取消", error="CANCELED")
                    return
                try:
                    report(f"尝试源 {idx + 1}/{len(urls)}: {self._url_host(url)}", 0)
                    response = requests.get(
                        url, stream=True, timeout=60,
                        allow_redirects=True,
                        headers={"User-Agent": "ALin/1.0"}
                    )
                    response.raise_for_status()
                    total_size = int(response.headers.get('content-length', model.size or 0))
                    downloaded_size = 0
                    start_time = time.time()
                    last_report_time = start_time

                    with open(target_file, 'wb') as f:
                        for chunk in response.iter_content(chunk_size=64 * 1024):
                            if cancel_event.is_set():
                                f.close()
                                if os.path.exists(target_file):
                                    os.remove(target_file)
                                report("已取消", error="CANCELED")
                                return
                            if chunk:
                                f.write(chunk)
                                downloaded_size += len(chunk)

                                now = time.time()
                                if now - last_report_time >= 0.2:
                                    elapsed = now - start_time
                                    speed = downloaded_size / elapsed if elapsed > 0 else 0
                                    progress = int(
                                        (downloaded_size / total_size) * 100
                                    ) if total_size > 0 else 0
                                    report(
                                        f"下载中 {progress}%",
                                        progress=progress,
                                        speed=speed,
                                        downloaded=downloaded_size,
                                        total=total_size,
                                    )
                                    last_report_time = now

                    # 当前 URL 成功下载完成
                    if model.extract_type != "none":
                        # 解压
                        report("解压中…", progress=95)
                        if not self._extract_archive(target_file, local_path, model.extract_type):
                            if os.path.exists(target_file):
                                os.remove(target_file)
                            raise RuntimeError("解压失败")
                        if os.path.exists(target_file):
                            os.remove(target_file)
                    else:
                        # 单文件：校验文件大小
                        if downloaded_size < 1024:
                            raise RuntimeError("下载文件过小，可能下载失败")

                    # v4.4 修复：checksum 校验应在解压完成后对解压产物进行校验
                    # 对于 extract_type == "none" 的情况，校验下载的单文件
                    # 对于 extract_type != "none" 的情况，校验解压后的目录结构
                    if model.checksum:
                        if model.extract_type == "none":
                            # 单文件直接校验
                            check_file = target_file
                        else:
                            # 压缩包已解压，校验解压后的关键文件
                            # 使用 extracted_executable 或第一个文件作为校验目标
                            check_path = os.path.join(local_path, model.extracted_executable) if model.extracted_executable else local_path
                            if os.path.isdir(check_path):
                                # 对目录中的第一个文件进行校验（简化处理）
                                files_in_dir = [f for f in os.listdir(check_path) if os.path.isfile(os.path.join(check_path, f))]
                                if files_in_dir:
                                    check_file = os.path.join(check_path, files_in_dir[0])
                                else:
                                    check_file = None
                            else:
                                check_file = check_path

                        if check_file and os.path.exists(check_file):
                            with open(check_file, 'rb') as f:
                                file_hash = hashlib.md5(f.read()).hexdigest()
                            if file_hash != model.checksum:
                                print(f"[ModelManager] Checksum mismatch for {model.id}: expected {model.checksum}, got {file_hash}")
                                # 校验失败时清理
                                if os.path.exists(local_path):
                                    shutil.rmtree(local_path, ignore_errors=True)
                                raise RuntimeError("校验失败")
                        else:
                            print(f"[ModelManager] Warning: Cannot verify checksum, file not found: {check_file}")

                    # 标记已安装
                    self._state[model.id] = {
                        "install_path": local_path,
                        "installed_at": time.time(),
                    }
                    self._save_state()
                    model.installed = True
                    model.install_path = local_path
                    model.status = "installed"

                    report("下载完成", progress=100, downloaded=downloaded_size, total=total_size)
                    return
                except Exception as e:
                    last_error = e
                    print(f"[ModelManager] URL {url} failed: {e}")
                    if os.path.exists(target_file):
                        try:
                            os.remove(target_file)
                        except OSError:
                            pass
                    continue

            # 所有 URL 都失败
            error_msg = str(last_error) if last_error else "未知错误"
            report(
                f"下载失败: {error_msg}",
                progress=0,
                error=error_msg[:200],
            )
        except Exception as e:
            print(f"[ModelManager] download exception: {e}")
            report(f"下载异常: {e}", error=str(e)[:200])
        finally:
            self._download_threads.pop(model.id, None)
            self._download_cancel_flags.pop(model.id, None)

    def _url_host(self, url: str) -> str:
        try:
            return urlparse(url).netloc
        except Exception:
            return url

    def _extract_archive(self, archive_path: str, dest_dir: str, extract_type: str) -> bool:
        """解压 zip / tar.bz2 / tar.gz 到目标目录。

        v4.4 修复：
         - 新增单层目录提升逻辑（与 Android 端一致）
         - 解压到临时目录再移动，避免残留半解压文件
        """
        import tempfile
        try:
            # 先解压到临时目录
            tmp_dir = tempfile.mkdtemp(prefix="alin_extract_", dir=os.path.dirname(dest_dir))
            try:
                if extract_type == "zip":
                    import zipfile
                    with zipfile.ZipFile(archive_path, 'r') as zf:
                        zf.extractall(tmp_dir)
                elif extract_type in ("tar.bz2", "tar.gz"):
                    import tarfile
                    mode = "r:bz2" if extract_type == "tar.bz2" else "r:gz"
                    with tarfile.open(archive_path, mode) as tf:
                        tf.extractall(tmp_dir)
                else:
                    return False

                # 检查是否只有一个顶层目录，如果是则提升一层
                entries = os.listdir(tmp_dir)
                if len(entries) == 1:
                    inner = os.path.join(tmp_dir, entries[0])
                    if os.path.isdir(inner):
                        # 单层目录提升：将子目录内容移到 dest_dir
                        os.makedirs(dest_dir, exist_ok=True)
                        for item in os.listdir(inner):
                            src = os.path.join(inner, item)
                            dst = os.path.join(dest_dir, item)
                            if os.path.exists(dst):
                                if os.path.isdir(dst):
                                    shutil.rmtree(dst)
                                else:
                                    os.remove(dst)
                            shutil.move(src, dst)
                        return True

                # 否则直接复制内容到 dest_dir
                os.makedirs(dest_dir, exist_ok=True)
                for item in os.listdir(tmp_dir):
                    src = os.path.join(tmp_dir, item)
                    dst = os.path.join(dest_dir, item)
                    if os.path.exists(dst):
                        if os.path.isdir(dst):
                            shutil.rmtree(dst)
                        else:
                            os.remove(dst)
                    shutil.move(src, dst)
                return True
            finally:
                # 清理临时目录
                shutil.rmtree(tmp_dir, ignore_errors=True)
        except Exception as e:
            print(f"[ModelManager] extract error: {e}")
            return False

    def delete_model(self, model_id: str) -> bool:
        model = self.get_model_by_id(model_id)
        if not model:
            return False
        try:
            local_path = self._get_model_local_path(model_id)
            if os.path.exists(local_path):
                shutil.rmtree(local_path)
            self._state.pop(model_id, None)
            self._save_state()
            model.installed = False
            model.install_path = ""
            model.status = "available"
            return True
        except Exception as e:
            print(f"[ModelManager] Failed to delete model: {e}")
            return False

    # ============================================================
    # 诊断信息（供设置页展示）
    # ============================================================
    def get_diagnostics(self) -> Dict[str, Any]:
        import platform
        import shutil as sh
        disk = sh.disk_usage(self.MODEL_BASE_PATH)
        return {
            "model_base_path": self.MODEL_BASE_PATH,
            "platform": platform.platform(),
            "python": sys.version.split()[0],
            "disk_free_gb": round(disk.free / 1024 / 1024 / 1024, 2),
            "disk_total_gb": round(disk.total / 1024 / 1024 / 1024, 2),
            "models_total": len(self._models) if self._models else len(self.BUILTIN_MODELS),
            "models_installed": sum(
                1 for s in self.BUILTIN_MODELS
                if self.is_installed(s["id"]) or s.get("tag") == "online"
            ),
        }

    def check_dependencies(self) -> Dict[str, bool]:
        """检测关键 Python 包是否安装，供 UI 提示用户。"""
        deps = {}
        for name in (
            "speech_recognition",
            "vosk",
            "edge_tts",
            "TTS",  # Coqui
            "pygame",
            "pyaudio",
            "whisper",
        ):
            try:
                __import__(name)
                deps[name] = True
            except ImportError:
                deps[name] = False
        return deps

    # ============================================================
    # 本地服务管理（保留旧 API 以兼容现有 UI）
    # ============================================================
    def start_local_service(self, model_id: str, port: int = 8080) -> bool:
        return False  # 暂未实现独立 HTTP 服务

    def stop_local_service(self):
        if self._local_service_proc and self._local_service_proc.poll() is None:
            try:
                self._local_service_proc.terminate()
                self._local_service_proc.wait(timeout=5)
            except Exception:
                pass
        self._local_service_proc = None

    def is_service_running(self) -> bool:
        return self._local_service_proc is not None and self._local_service_proc.poll() is None

    def get_service_status(self) -> Dict[str, Any]:
        return {
            "running": self.is_service_running(),
            "port": self._service_port,
            "pid": self._local_service_proc.pid if self._local_service_proc else None,
        }

    def check_for_updates(self, model_id: str) -> Optional[Dict[str, Any]]:
        return None  # 内置目录，无需检查远程更新
