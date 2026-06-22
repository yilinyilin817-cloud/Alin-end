import os
import sys
import time
import hashlib
import threading
from typing import Callable, Optional

from security.anti_debug import AntiDebugger
from security.integrity import IntegrityChecker
from security.env_detect import EnvironmentDetector
from security.str_crypto import StringCrypto


class Protector:

    _instance = None
    _initialized = False

    def __new__(cls):
        if cls._instance is None:
            cls._instance = super().__new__(cls)
        return cls._instance

    def __init__(self):
        if self._initialized:
            return
        self._initialized = True

        self._anti_debug = AntiDebugger()
        self._integrity = IntegrityChecker()
        self._env_detect = EnvironmentDetector()
        self._str_crypto = StringCrypto()

        self._enabled = True
        self._strict_mode = False
        self._on_violation: Optional[Callable] = None
        self._monitor_interval = 3.0
        self._monitor_thread: Optional[threading.Thread] = None
        self._monitoring = False

    @property
    def anti_debug(self) -> AntiDebugger:
        return self._anti_debug

    @property
    def integrity(self) -> IntegrityChecker:
        return self._integrity

    @property
    def env_detect(self) -> EnvironmentDetector:
        return self._env_detect

    @property
    def str_crypto(self) -> StringCrypto:
        return self._str_crypto

    def configure(
        self,
        enabled: bool = True,
        strict_mode: bool = False,
        monitor_interval: float = 3.0,
        on_violation: Optional[Callable] = None,
    ):
        self._enabled = enabled
        self._strict_mode = strict_mode
        self._monitor_interval = monitor_interval
        self._on_violation = on_violation

    def startup_check(self) -> bool:
        if not self._enabled:
            return True

        if self._anti_debug.check_all():
            self._handle_violation("debugger_detected")
            return False

        passed, corrupted = self._integrity.verify_integrity()
        if not passed:
            self._handle_violation(f"integrity_violation:{','.join(corrupted)}")
            return False

        env_result = self._env_detect.check_all()
        if env_result["is_analysis_env"]:
            self._handle_violation("analysis_environment_detected")
            return False

        if self._strict_mode and env_result["is_vm"]:
            self._handle_violation("virtual_machine_detected")
            return False

        return True

    def start_background_monitoring(self):
        if self._monitoring or not self._enabled:
            return

        self._monitoring = True

        def _monitor_loop():
            while self._monitoring:
                if self._anti_debug.check_all():
                    self._handle_violation("runtime_debugger_detected")
                    break

                env_result = self._env_detect.check_all()
                if env_result["is_analysis_env"]:
                    self._handle_violation("runtime_analysis_tool_detected")
                    break

                time.sleep(self._monitor_interval)

        self._monitor_thread = threading.Thread(target=_monitor_loop, daemon=True)
        self._monitor_thread.start()

    def stop_background_monitoring(self):
        self._monitoring = False

    def generate_integrity_checksums(self):
        self._integrity.save_checksums()

    def encrypt_string(self, plaintext: str) -> str:
        return self._str_crypto.encrypt(plaintext)

    def decrypt_string(self, ciphertext: str) -> str:
        return self._str_crypto.decrypt(ciphertext)

    def _handle_violation(self, reason: str):
        if self._on_violation:
            try:
                self._on_violation(reason)
            except Exception:
                pass

        if self._strict_mode:
            self._self_destruct()
        else:
            os._exit(1)

    @staticmethod
    def _self_destruct():
        try:
            if getattr(sys, "frozen", False):
                exe_path = sys.executable
            else:
                exe_path = os.path.abspath(sys.argv[0])

            time.sleep(0.5)
            os._exit(1)
        except Exception:
            os._exit(1)
