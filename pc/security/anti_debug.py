import sys
import os
import ctypes
import ctypes.wintypes
import threading
import time
import atexit


class AntiDebugger:

    _instance = None
    _monitor_thread = None
    _running = False
    _on_detect_callback = None

    def __new__(cls):
        if cls._instance is None:
            cls._instance = super().__new__(cls)
        return cls._instance

    @staticmethod
    def is_debugger_present() -> bool:
        try:
            if sys.gettrace() is not None:
                return True
        except Exception:
            pass

        try:
            if sys.getprofile() is not None:
                return True
        except Exception:
            pass

        if os.name == "nt":
            try:
                kernel32 = ctypes.windll.kernel32
                if kernel32.IsDebuggerPresent():
                    return True

                is_remote = ctypes.c_bool(False)
                kernel32.CheckRemoteDebuggerPresent(
                    kernel32.GetCurrentProcess(), ctypes.byref(is_remote)
                )
                if is_remote.value:
                    return True
            except Exception:
                pass

        return False

    @staticmethod
    def is_debugger_process_running() -> bool:
        if os.name != "nt":
            return False

        debug_tools = {
            "x64dbg.exe", "x32dbg.exe", "ollydbg.exe", "ida.exe", "ida64.exe",
            "idag.exe", "idag64.exe", "idaw.exe", "idaw64.exe",
            "windbg.exe", "cdb.exe", "ntsd.exe", "kd.exe",
            "cheatengine.exe", "ce.exe", "processhacker.exe",
            "charles.exe", "fiddler.exe", "wireshark.exe",
            "httpanalyzer.exe", "httpdebugger.exe",
            "procmon.exe", "procexp.exe", "dumpcap.exe",
            "immunitydebugger.exe", "radare2.exe", "ghidra.exe",
            "dnspy.exe", "ilspy.exe", "reflector.exe",
            "de4dot.exe", "dotpeek.exe",
            "scylla.exe", "scyllahide.exe",
            "frida-server.exe", "frida.exe",
        }

        try:
            TH32CS_SNAPPROCESS = 0x00000002

            class PROCESSENTRY32(ctypes.Structure):
                _fields_ = [
                    ("dwSize", ctypes.wintypes.DWORD),
                    ("cntUsage", ctypes.wintypes.DWORD),
                    ("th32ProcessID", ctypes.wintypes.DWORD),
                    ("th32DefaultHeapID", ctypes.POINTER(ctypes.c_ulong)),
                    ("th32ModuleID", ctypes.wintypes.DWORD),
                    ("cntThreads", ctypes.wintypes.DWORD),
                    ("th32ParentProcessID", ctypes.wintypes.DWORD),
                    ("pcPriClassBase", ctypes.c_long),
                    ("dwFlags", ctypes.wintypes.DWORD),
                    ("szExeFile", ctypes.c_char * 260),
                ]

            kernel32 = ctypes.windll.kernel32
            snapshot = kernel32.CreateToolhelp32Snapshot(TH32CS_SNAPPROCESS, 0)
            if snapshot == ctypes.wintypes.HANDLE(-1).value:
                return False

            entry = PROCESSENTRY32()
            entry.dwSize = ctypes.sizeof(PROCESSENTRY32)

            found = False
            if kernel32.Process32First(snapshot, ctypes.byref(entry)):
                while True:
                    proc_name = entry.szExeFile.decode("utf-8", errors="ignore").lower()
                    if proc_name in debug_tools:
                        found = True
                        break
                    if not kernel32.Process32Next(snapshot, ctypes.byref(entry)):
                        break

            kernel32.CloseHandle(snapshot)
            return found

        except Exception:
            return False

    @staticmethod
    def is_parent_process_suspicious() -> bool:
        if os.name != "nt":
            return False

        suspicious_parents = {
            "ollydbg.exe", "x64dbg.exe", "x32dbg.exe", "ida.exe", "ida64.exe",
            "windbg.exe", "immunitydebugger.exe",
        }

        try:
            import psutil
            current = psutil.Process(os.getpid())
            parent = current.parent()
            if parent and parent.name().lower() in suspicious_parents:
                return True
        except Exception:
            pass

        return False

    @staticmethod
    def is_timing_anomaly() -> bool:
        threshold = 0.5
        iterations = 5

        times = []
        for _ in range(iterations):
            start = time.perf_counter()
            total = 0
            for i in range(10000):
                total += i * i
            elapsed = time.perf_counter() - start
            times.append(elapsed)

        if not times:
            return False

        avg = sum(times) / len(times)
        return avg > threshold

    def check_all(self) -> bool:
        if self.is_debugger_present():
            return True
        if self.is_debugger_process_running():
            return True
        if self.is_timing_anomaly():
            return True
        return False

    def start_monitoring(self, interval: float = 2.0, callback=None):
        if self._running:
            return

        self._running = True
        self._on_detect_callback = callback

        def _monitor():
            while self._running:
                if self.check_all():
                    if self._on_detect_callback:
                        self._on_detect_callback()
                    else:
                        self._default_response()
                    break
                time.sleep(interval)

        self._monitor_thread = threading.Thread(target=_monitor, daemon=True)
        self._monitor_thread.start()

        atexit.register(self.stop_monitoring)

    def stop_monitoring(self):
        self._running = False

    @staticmethod
    def _default_response():
        os._exit(1)
