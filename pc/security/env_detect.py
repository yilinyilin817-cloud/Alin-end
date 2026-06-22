import os
import sys
import ctypes
import ctypes.wintypes
import subprocess
import re
from typing import Optional


class EnvironmentDetector:

    VM_INDICATORS = {
        "processes": [
            "vmtoolsd.exe", "vmwaretray.exe", "vmwareuser.exe",
            "vboxservice.exe", "vboxtray.exe",
            "vmware.exe", "vmplayer.exe",
            "virtualbox.exe",
        ],
        "mac_prefixes": [
            "00:05:69", "00:0C:29", "00:1C:14", "00:50:56",
            "08:00:27", "0A:00:27",
        ],
        "registry_keys_vm": [
            (r"HARDWARE\DEVICEMAP\Scsi\Scsi Port 0\Scsi Bus 0\Target Id 0\Logical Unit Id 0",
             "Identifier", ["VMware", "VBOX", "VIRTUAL"]),
            (r"SOFTWARE\VMware, Inc.\VMware Tools", None, None),
            (r"SOFTWARE\Oracle\VirtualBox Guest Additions", None, None),
            (r"SYSTEM\CurrentControlSet\Services\Disk\Enum", "0", ["VMware", "VBOX", "Virtual"]),
        ],
    }

    ANALYSIS_TOOLS = [
        "wireshark.exe", "fiddler.exe", "charles.exe",
        "httpanalyzer.exe", "httpdebugger.exe",
        "burpsuite.exe", "burp.exe",
        "mitmproxy.exe", "mitmdump.exe",
        "tcpdump.exe", "dumpcap.exe",
        "processhacker.exe", "procexp.exe", "procmon.exe",
        "apimonitor.exe", "rohitab.exe",
        "regshot.exe",
        "pestudio.exe",
        "detectiteasy.exe", "die.exe",
        "exeinfope.exe",
        "protection_id.exe",
        "resource_hacker.exe",
        "cff_explorer.exe",
        "hiew.exe",
        "frida.exe", "frida-server.exe",
        "x64dbg.exe", "x32dbg.exe", "ollydbg.exe",
        "ida.exe", "ida64.exe",
        "ghidra.exe", "ghidraRun.bat",
        "radare2.exe", "r2.exe",
        "dnspy.exe", "ilspy.exe",
        "cheatengine.exe",
    ]

    def __init__(self):
        self._is_windows = os.name == "nt"

    def is_virtual_machine(self) -> bool:
        if not self._is_windows:
            return False

        if self._check_vm_processes():
            return True
        if self._check_vm_registry():
            return True
        if self._check_vm_mac_address():
            return True
        if self._check_vm_wmi():
            return True

        return False

    def is_analysis_environment(self) -> bool:
        if self._check_analysis_processes():
            return True
        if self._check_network_proxy():
            return True
        return False

    def check_all(self) -> dict:
        return {
            "is_vm": self.is_virtual_machine(),
            "is_analysis_env": self.is_analysis_environment(),
        }

    def _check_vm_processes(self) -> bool:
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

            vm_procs = set(p.lower() for p in self.VM_INDICATORS["processes"])
            found = False

            if kernel32.Process32First(snapshot, ctypes.byref(entry)):
                while True:
                    proc_name = entry.szExeFile.decode("utf-8", errors="ignore").lower()
                    if proc_name in vm_procs:
                        found = True
                        break
                    if not kernel32.Process32Next(snapshot, ctypes.byref(entry)):
                        break

            kernel32.CloseHandle(snapshot)
            return found
        except Exception:
            return False

    def _check_vm_registry(self) -> bool:
        try:
            advapi32 = ctypes.windll.advapi32
            HKEY_LOCAL_MACHINE = 0x80000002
            KEY_READ = 0x20019
            ERROR_SUCCESS = 0

            for key_path, value_name, indicators in self.VM_INDICATORS["registry_keys_vm"]:
                hkey = ctypes.wintypes.HKEY()
                result = advapi32.RegOpenKeyExW(
                    HKEY_LOCAL_MACHINE, key_path, 0, KEY_READ, ctypes.byref(hkey)
                )

                if result == ERROR_SUCCESS:
                    if value_name and indicators:
                        buf = ctypes.create_unicode_buffer(512)
                        buf_size = ctypes.wintypes.DWORD(512)
                        result = advapi32.RegQueryValueExW(
                            hkey, value_name, None, None, buf, ctypes.byref(buf_size)
                        )
                        if result == ERROR_SUCCESS:
                            val = buf.value.upper()
                            if any(ind.upper() in val for ind in indicators):
                                advapi32.RegCloseKey(hkey)
                                return True
                    else:
                        advapi32.RegCloseKey(hkey)
                        return True

                    advapi32.RegCloseKey(hkey)

            return False
        except Exception:
            return False

    def _check_vm_mac_address(self) -> bool:
        try:
            if not self._is_windows:
                return False

            output = subprocess.check_output(
                ["getmac", "/fo", "csv", "/v"],
                creationflags=0x08000000,
                timeout=5,
                stderr=subprocess.DEVNULL,
            ).decode("utf-8", errors="ignore")

            vm_prefixes = [p.lower() for p in self.VM_INDICATORS["mac_prefixes"]]
            for line in output.split("\n"):
                match = re.search(r"([0-9A-Fa-f]{2}[:-][0-9A-Fa-f]{2}[:-][0-9A-Fa-f]{2})", line)
                if match:
                    mac_prefix = match.group(1).lower().replace("-", ":")
                    if mac_prefix in vm_prefixes:
                        return True

            return False
        except Exception:
            return False

    def _check_vm_wmi(self) -> bool:
        try:
            output = subprocess.check_output(
                ["wmic", "computersystem", "get", "model"],
                creationflags=0x08000000,
                timeout=5,
                stderr=subprocess.DEVNULL,
            ).decode("utf-8", errors="ignore").upper()

            vm_keywords = ["VMWARE", "VIRTUAL", "VBOX", "KVM", "QEMU", "XEN", "HYPER-V"]
            for keyword in vm_keywords:
                if keyword in output:
                    return True

            return False
        except Exception:
            return False

    def _check_analysis_processes(self) -> bool:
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

            analysis_procs = set(p.lower() for p in self.ANALYSIS_TOOLS)
            found = False

            if kernel32.Process32First(snapshot, ctypes.byref(entry)):
                while True:
                    proc_name = entry.szExeFile.decode("utf-8", errors="ignore").lower()
                    if proc_name in analysis_procs:
                        found = True
                        break
                    if not kernel32.Process32Next(snapshot, ctypes.byref(entry)):
                        break

            kernel32.CloseHandle(snapshot)
            return found
        except Exception:
            return False

    def _check_network_proxy(self) -> bool:
        try:
            import winreg

            internet_settings = r"Software\Microsoft\Windows\CurrentVersion\Internet Settings"
            with winreg.OpenKey(winreg.HKEY_CURRENT_USER, internet_settings) as key:
                proxy_enable, _ = winreg.QueryValueEx(key, "ProxyEnable")
                if proxy_enable == 1:
                    proxy_server, _ = winreg.QueryValueEx(key, "ProxyServer")
                    if proxy_server:
                        return True
        except Exception:
            pass

        return False
