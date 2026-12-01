"""给所有带 x/y 旋转的 blockstate 变体加 uvlock: true。

旋转是为了让方块朝向正确，但 vanilla 默认会把贴图 UV 一起转过去。
我们的机壳/端口是「一个朝北模型 + blockstate 旋转」，转完后每个面的
纹理方向都跟着歪了 —— 顶面尤其明显。

uvlock 让 UV 保持世界朝向，不跟随模型旋转，正是需要的效果。
"""
import glob
import io
import json
import os
import sys

ROOT = "src/main/resources/assets/goldentweaks/blockstates"

changed_files = 0
changed_variants = 0

for path in sorted(glob.glob(os.path.join(ROOT, "*.json"))):
    try:
        with io.open(path, encoding="utf-8-sig") as fh:
            data = json.load(fh)
    except Exception as exc:
        print(f"skip {path}: {exc}", file=sys.stderr)
        continue

    variants = data.get("variants")
    if not isinstance(variants, dict):
        continue

    touched = 0
    for value in variants.values():
        if not isinstance(value, dict):
            continue
        if ("x" in value or "y" in value) and not value.get("uvlock"):
            value["uvlock"] = True
            touched += 1

    if touched:
        with io.open(path, "w", encoding="utf-8", newline="\n") as fh:
            json.dump(data, fh, ensure_ascii=False, indent=2)
            fh.write("\n")
        changed_files += 1
        changed_variants += touched

print(f"files changed: {changed_files}, variants changed: {changed_variants}")
