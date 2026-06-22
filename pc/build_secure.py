import os
import sys
import subprocess
import hashlib
import secrets
import shutil


BUILD_KEY = "ALin_SecureBuild_2024"


def run_build():
    print("[*] ALin Secure Build System")
    print("=" * 50)

    key = BUILD_KEY
    print(f"[*] Using encryption key: {key[:8]}...")

    print("[*] Installing PyInstaller...")
    subprocess.check_call([
        sys.executable, "-m", "pip", "install",
        "pyinstaller>=6.0", "tinyaes>=1.0.3", "--quiet"
    ])

    print("[*] Building with bytecode encryption...")
    cmd = [
        sys.executable, "-m", "PyInstaller",
        "--clean",
        "--key", key,
        "--strip",
        "--noconfirm",
        "ALin.spec",
    ]

    result = subprocess.run(cmd, capture_output=True, text=True)
    if result.returncode != 0:
        print(f"[!] Build failed:\n{result.stderr}")
        return False

    print("[+] Build completed successfully")

    dist_dir = os.path.join("dist", "ALin")
    if os.path.isdir(dist_dir):
        print("[*] Generating integrity checksums...")
        generate_checksums(dist_dir)
        print("[+] Integrity checksums generated")

    print("[*] Build artifacts are in dist/ALin/")
    return True


def generate_checksums(dist_dir):
    protected_files = [
        "ALin.exe",
        "_internal/security/__init__.pyc",
        "_internal/security/anti_debug.pyc",
        "_internal/security/integrity.pyc",
        "_internal/security/env_detect.pyc",
        "_internal/security/str_crypto.pyc",
        "_internal/security/protector.pyc",
    ]

    salt = b"ALin_Security_2024_Salt_Value"
    checksums = {}

    for rel_path in protected_files:
        full_path = os.path.join(dist_dir, rel_path)
        if os.path.isfile(full_path):
            with open(full_path, "rb") as f:
                content = f.read()
            hasher = hashlib.sha256()
            hasher.update(salt)
            hasher.update(content)
            checksums[rel_path] = hasher.hexdigest()
            print(f"  [+] {rel_path}: {hasher.hexdigest()[:16]}...")

    import json
    key = hashlib.pbkdf2_hmac("sha256", salt, b"ALin_Integrity_Key_Derive", 1000, 32)
    data = json.dumps(checksums, sort_keys=True)
    obfuscated = "".join(chr(ord(c) ^ key[i % len(key)]) for i, c in enumerate(data))

    checksum_path = os.path.join(dist_dir, "security_checksums.dat")
    with open(checksum_path, "w") as f:
        f.write(obfuscated)

    print(f"  [+] Checksums saved to {checksum_path}")


if __name__ == "__main__":
    os.chdir(os.path.dirname(os.path.abspath(__file__)))
    success = run_build()
    sys.exit(0 if success else 1)
