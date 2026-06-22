import base64
import hashlib
import os
import secrets


class StringCrypto:

    _DEFAULT_KEY = hashlib.sha256(b"ALin_PC_String_Crypto_Key_2024").digest()

    def __init__(self, key: bytes = None):
        self._key = key or self._DEFAULT_KEY

    def encrypt(self, plaintext: str) -> str:
        data = plaintext.encode("utf-8")
        key_stream = self._generate_key_stream(len(data))
        encrypted = bytes(a ^ b for a, b in zip(data, key_stream))
        return base64.urlsafe_b64encode(encrypted).decode("ascii")

    def decrypt(self, ciphertext: str) -> str:
        encrypted = base64.urlsafe_b64decode(ciphertext.encode("ascii"))
        key_stream = self._generate_key_stream(len(encrypted))
        decrypted = bytes(a ^ b for a, b in zip(encrypted, key_stream))
        return decrypted.decode("utf-8")

    def _generate_key_stream(self, length: int) -> bytes:
        stream = bytearray()
        counter = 0
        while len(stream) < length:
            block = hashlib.sha256(self._key + counter.to_bytes(4, "big")).digest()
            stream.extend(block)
            counter += 1
        return bytes(stream[:length])

    @staticmethod
    def obfuscate_string(s: str) -> list:
        return [ord(c) ^ 0x5A for c in s]

    @staticmethod
    def deobfuscate_string(encoded: list) -> str:
        return "".join(chr(b ^ 0x5A) for b in encoded)

    @staticmethod
    def encode_rot13(s: str) -> str:
        result = []
        for c in s:
            if "a" <= c <= "z":
                result.append(chr((ord(c) - ord("a") + 13) % 26 + ord("a")))
            elif "A" <= c <= "Z":
                result.append(chr((ord(c) - ord("A") + 13) % 26 + ord("A")))
            else:
                result.append(c)
        return "".join(result)

    @staticmethod
    def split_and_scatter(s: str, parts: int = 4) -> list:
        chunk_size = max(1, len(s) // parts)
        chunks = []
        for i in range(0, len(s), chunk_size):
            chunks.append(s[i:i + chunk_size])
        return chunks
