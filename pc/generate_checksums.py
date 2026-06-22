import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from security.integrity import IntegrityChecker


def main():
    print("[*] Generating integrity checksums for development mode...")
    checker = IntegrityChecker()
    checksums = checker.generate_checksums()

    print(f"[*] Found {len(checksums)} protected files:")
    for path, hash_val in checksums.items():
        print(f"  [+] {path}: {hash_val[:16]}...")

    checker.save_checksums(checksums)
    print("[+] Checksums saved to security_checksums.dat")
    print("[*] Run this script whenever you modify protected files to update checksums.")


if __name__ == "__main__":
    main()
