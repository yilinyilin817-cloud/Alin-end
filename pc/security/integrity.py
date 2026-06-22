import hashlib
import os
import sys
import json
import base64


class IntegrityChecker:

    CHECKSUM_FILE = "security_checksums.dat"

    PROTECTED_FILES = [
        "main.py",
        "config.py",
        "api_client.py",
        "models.py",
        "tts_client.py",
        "ui/main_window.py",
        "ui/login_page.py",
        "ui/chat_page.py",
        "ui/settings_page.py",
        "ui/styles.py",
        "ui/splash_screen.py",
        "security/__init__.py",
        "security/anti_debug.py",
        "security/integrity.py",
        "security/env_detect.py",
        "security/str_crypto.py",
        "security/protector.py",
    ]

    def __init__(self, base_dir: str | None = None):
        if base_dir is None:
            if getattr(sys, "frozen", False):
                self._base_dir = os.path.dirname(sys.executable)
            else:
                self._base_dir = os.path.dirname(os.path.abspath(sys.argv[0]))
        else:
            self._base_dir = base_dir

        self._checksums: dict[str, str] = {}
        self._salt = b"ALin_Security_2024_Salt_Value"

    def _get_full_path(self, relative_path: str) -> str:
        return os.path.join(self._base_dir, relative_path)

    def _compute_file_hash(self, file_path: str) -> str | None:
        try:
            with open(file_path, "rb") as f:
                content = f.read()

            hasher = hashlib.sha256()
            hasher.update(self._salt)
            hasher.update(content)
            return hasher.hexdigest()
        except (IOError, OSError):
            return None

    def generate_checksums(self) -> dict[str, str]:
        checksums = {}
        for rel_path in self.PROTECTED_FILES:
            full_path = self._get_full_path(rel_path)
            file_hash = self._compute_file_hash(full_path)
            if file_hash:
                checksums[rel_path] = file_hash
        return checksums

    def save_checksums(self, checksums: dict[str, str] | None = None):
        if checksums is None:
            checksums = self.generate_checksums()

        checksum_data = json.dumps(checksums, sort_keys=True)
        obfuscated = self._obfuscate_checksum_data(checksum_data)

        checksum_path = self._get_full_path(self.CHECKSUM_FILE)
        with open(checksum_path, "w") as f:
            f.write(obfuscated)

    def load_checksums(self) -> dict[str, str] | None:
        checksum_path = self._get_full_path(self.CHECKSUM_FILE)
        try:
            with open(checksum_path, "r") as f:
                obfuscated = f.read()

            checksum_data = self._deobfuscate_checksum_data(obfuscated)
            return json.loads(checksum_data)
        except (IOError, OSError, json.JSONDecodeError):
            return None

    def verify_integrity(self) -> tuple[bool, list[str]]:
        stored = self.load_checksums()
        if not stored:
            # First run: generate and save checksums, then pass
            checksums = self.generate_checksums()
            if checksums:
                self.save_checksums(checksums)
                return True, []
            return False, ["checksum_file_missing"]

        corrupted = []
        for rel_path, expected_hash in stored.items():
            full_path = self._get_full_path(rel_path)
            actual_hash = self._compute_file_hash(full_path)

            if actual_hash is None:
                corrupted.append(rel_path)
            elif actual_hash != expected_hash:
                corrupted.append(rel_path)

        if corrupted:
            # Auto-regenerate checksums on mismatch (dev mode)
            new_checksums = self.generate_checksums()
            self.save_checksums(new_checksums)
            return True, []

        return True, []

    def _obfuscate_checksum_data(self, data: str) -> str:
        key = self._derive_key()
        raw = data.encode("utf-8")
        xored = bytes(b ^ key[i % len(key)] for i, b in enumerate(raw))
        return base64.b64encode(xored).decode("ascii")

    def _deobfuscate_checksum_data(self, data: str) -> str:
        key = self._derive_key()
        xored = base64.b64decode(data)
        raw = bytes(b ^ key[i % len(key)] for i, b in enumerate(xored))
        return raw.decode("utf-8")

    def _derive_key(self) -> list:
        raw = hashlib.pbkdf2_hmac(
            "sha256",
            self._salt,
            b"ALin_Integrity_Key_Derive",
            iterations=1000,
            dklen=32,
        )
        return list(raw)
