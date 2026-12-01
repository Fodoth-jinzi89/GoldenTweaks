"""把模型 up 面的 uv 从 [0,16,16,0] 改成 [0,0,16,16]。

根因：up 面被单独写成 V 轴反向，而其余五个面都是正向。Create 的连接纹理
直接改写顶点 uv，起始方向反了，采样出来的格子就是镜像的 —— 而镜像后的
格子内部底纹也镜像，和相邻格差 1px，接缝就断了。

改成和其余面一致后，镜像从源头消失，不再需要任何补偿。
"""
import glob
import io
import json
import os
import sys

ROOTS = ["src/main/resources/assets/goldentweaks/models/block"]

changed_files = 0
changed_faces = 0

for root in ROOTS:
    for path in sorted(glob.glob(os.path.join(root, "**", "*.json"), recursive=True)):
        try:
            with io.open(path, encoding="utf-8-sig") as fh:
                data = json.load(fh)
        except Exception:
            continue

        touched = 0
        for element in data.get("elements", []):
            faces = element.get("faces", {})
            up = faces.get("up")
            if isinstance(up, dict) and list(up.get("uv", [])) == [0, 16, 16, 0]:
                up["uv"] = [0, 0, 16, 16]
                touched += 1

        if touched:
            with io.open(path, "w", encoding="utf-8", newline="\n") as fh:
                json.dump(data, fh, ensure_ascii=False, indent=2)
                fh.write("\n")
            changed_files += 1
            changed_faces += touched

print(f"files changed: {changed_files}, up-faces changed: {changed_faces}")
