"""
Emotion2Vec 模型下载 & 拆分工具（v4.3）

在电脑上运行此脚本，将模型拆分为多个小块，然后上传到 Android 设备。
脚本会输出 **与 [VoiceCallModelCatalog.EMOTION_2_VEC] 完全对齐** 的文件名，
即 `emotion2vec.onnx.meta` + `emotion2vec.onnx.part00` ~ `emotion2vec.onnx.partNN`，
可直接通过 `adb push` 推送到应用私有目录，下载中心会自动合并。

用法：
  1. pip install huggingface_hub
  2. python split_emotion2vec.py
  3. 将 output/ 目录下的文件上传到 Android 设备

拆分后的文件会放在 ./output/ 目录下：
  - emotion2vec.onnx.part00 ~ partNN  (50MB 一块)
  - emotion2vec.onnx.meta             (元数据：总大小、块数、MD5)
  - labels.txt

兼容模式：保留 model.onnx.partXX / model.onnx.meta 旧命名（已弃用，仍能识别）。
"""

import hashlib
import json
import os
import sys
from pathlib import Path

# 与 app/src/main/java/com/.../VoiceCallModelCatalog.kt 保持一致
REPO_ID = "ykevinc/emotion2vec-plus-base-onnx"
CHUNK_SIZE = 50 * 1024 * 1024  # 50MB per chunk
OUTPUT_DIR = Path(__file__).parent / "output"

# 输出文件统一使用 emotion2vec.onnx 前缀，与 TtsModelFile.fileName 对齐
OUTPUT_BASENAME = "emotion2vec.onnx"


def _download_via_hf_hub(filename: str, mirror: str | None = None) -> str:
    """下载单个文件，优先走 huggingface_hub（断点续传）"""
    from huggingface_hub import hf_hub_download

    kwargs = {
        "repo_id": REPO_ID,
        "filename": filename,
        "local_dir": str(OUTPUT_DIR / "raw"),
    }
    if mirror:
        # 走国内镜像：HF_ENDPOINT
        os.environ["HF_ENDPOINT"] = mirror
    return hf_hub_download(**kwargs)


def download_model():
    """从 HuggingFace 下载模型文件"""
    try:
        from huggingface_hub import hf_hub_download  # noqa: F401
    except ImportError:
        print("请先安装 huggingface_hub: pip install huggingface_hub")
        sys.exit(1)

    # 国内镜像优先
    mirrors = [
        None,                                  # huggingface.co
        "https://hf-mirror.com",               # 国内推荐
    ]

    last_err: Exception | None = None
    for mirror in mirrors:
        try:
            label = mirror or "huggingface.co"
            print(f"\n正在从 {label} 下载 {REPO_ID} ...")
            if mirror:
                print(f"  使用镜像: {mirror}")
            else:
                print("  （首次下载会缓存到本地，之后直接使用缓存）")

            model_path = _download_via_hf_hub("model.onnx", mirror=mirror)
            labels_path = _download_via_hf_hub("labels.txt", mirror=mirror)
            print(f"下载完成: {model_path}")
            return Path(model_path), Path(labels_path)
        except Exception as e:
            print(f"  ✗ 镜像 {label} 失败: {e}")
            last_err = e
            continue

    raise last_err or RuntimeError("所有下载源均失败")


def split_file(filepath: Path, output_basename: str = OUTPUT_BASENAME):
    """将大文件拆分为多个小块，使用指定的 output_basename 作为前缀"""
    total_size = filepath.stat().st_size
    num_chunks = (total_size + CHUNK_SIZE - 1) // CHUNK_SIZE

    print(f"\n拆分 {filepath.name} ({total_size / 1024 / 1024:.1f} MB) 为 {num_chunks} 块...")
    print(f"  输出前缀: {output_basename}")

    md5_hash = hashlib.md5()
    chunks = []

    with open(filepath, "rb") as f:
        for i in range(num_chunks):
            chunk_name = f"{output_basename}.part{i:02d}"
            chunk_path = OUTPUT_DIR / chunk_name
            remaining = min(CHUNK_SIZE, total_size - i * CHUNK_SIZE)

            data = f.read(remaining)
            md5_hash.update(data)

            with open(chunk_path, "wb") as cf:
                cf.write(data)

            chunk_size_mb = len(data) / 1024 / 1024
            chunks.append({"name": chunk_name, "size": len(data)})
            print(f"  [{i+1}/{num_chunks}] {chunk_name} ({chunk_size_mb:.1f} MB)")

    meta = {
        "original_name": filepath.name,
        "output_basename": output_basename,
        "total_size": total_size,
        "md5": md5_hash.hexdigest(),
        "chunk_size": CHUNK_SIZE,
        "chunks": chunks,
    }

    meta_path = OUTPUT_DIR / f"{output_basename}.meta"
    with open(meta_path, "w") as f:
        json.dump(meta, f, indent=2)

    print(f"\n元数据已保存: {meta_path}")
    print(f"MD5: {meta['md5']}")
    return meta


def main():
    OUTPUT_DIR.mkdir(parents=True, exist_ok=True)

    # 检查是否已有拆分结果
    meta_path = OUTPUT_DIR / f"{OUTPUT_BASENAME}.meta"
    if meta_path.exists():
        print(f"检测到已有的拆分结果: {meta_path}")
        print("如需重新下载/拆分，请删除 output/ 目录。")
        with open(meta_path) as f:
            meta = json.load(f)
        print(f"  输出前缀: {meta.get('output_basename', OUTPUT_BASENAME)}")
        print(f"  原始文件: {meta['original_name']}")
        print(f"  大小: {meta['total_size'] / 1024 / 1024:.1f} MB")
        print(f"  块数: {len(meta['chunks'])}")
        print(f"  MD5:  {meta['md5']}")
    else:
        model_path, labels_path = download_model()
        split_file(model_path, output_basename=OUTPUT_BASENAME)
        # 复制 labels.txt 到 output 目录
        import shutil
        shutil.copy2(labels_path, OUTPUT_DIR / "labels.txt")
        print(f"labels.txt 已复制到 {OUTPUT_DIR / 'labels.txt'}")

    print("\n" + "=" * 60)
    print("下一步：将 output/ 目录下的所有文件推送到 Android 设备")
    print()
    # 关键修正：路径与 VoiceCallModelCatalog.EMOTION_2_VEC.id 对齐
    target_dir = "/data/data/com.example.ALin/files/models/tts/vc-emotion-2vec/"
    print(f"  目标目录（应用私有目录）: {target_dir}")
    print()
    print("  方法1 (ADB, 推荐)：")
    print(f"    adb shell run-as com.example.ALin mkdir -p files/models/tts/vc-emotion-2vec")
    print(f"    adb push output/{OUTPUT_BASENAME}.meta {target_dir}")
    for i in range(0, 8):  # 默认 8 块
        print(f"    adb push output/{OUTPUT_BASENAME}.part{i:02d} {target_dir}")
    print(f"    adb push output/labels.txt {target_dir}")
    print()
    print("  方法2 (手动)：将文件通过 USB 复制到设备")
    print("=" * 60)


if __name__ == "__main__":
    main()
