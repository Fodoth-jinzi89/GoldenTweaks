"""Verify every mixin listed in goldentweaks.mixins.json has a matching source file.

Mixin aborts startup with InvalidMixinException when a listed entry has no class, so a stale entry
after deleting a mixin is fatal rather than a warning.
"""
from __future__ import annotations

import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SRC = ROOT / "src/main/java"
CFG = ROOT / "src/main/resources/goldentweaks.mixins.json"

data = json.loads(CFG.read_text(encoding="utf-8"))
package = data["package"]

missing = []
for section in ("mixins", "client", "server"):
    for entry in data.get(section, []):
        fqcn = f"{package}.{entry}"
        path = SRC / fqcn.replace(".", "/")
        if not path.with_suffix(".java").exists():
            missing.append((section, entry, fqcn))

if missing:
    print("MISSING mixin classes:")
    for section, entry, fqcn in missing:
        print(f"  [{section}] {entry}")
else:
    print(f"all {sum(len(data.get(s, [])) for s in ('mixins','client','server'))} entries resolved")

sys.exit(1 if missing else 0)
