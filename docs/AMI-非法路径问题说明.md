# avaritia_more_items 资源日志报错说明

## 概要

`avaritia_more_items-beta-1.0.9-neoforge-1.21.1`（以下称 AMI）的 jar 内混入了 **4 个 Windows「复制文件」产生的副本文件**（文件名带 ` - 副本`）。这些文件名含空格与非 ASCII 字符，会被 Minecraft 的 `ResourceLocation` 校验拒绝，导致**每次资源重载都刷出 ERROR 日志**，且对应贴图不会加载。

功能影响很小（这 4 个都是重复的副本，原件都在），但日志噪声较大，且会误导玩家以为是整合包/其他模组的问题。

---

## 环境

| 项 | 值 |
|---|---|
| Minecraft | 1.21.1 |
| NeoForge | 21.1.250 |
| AMI | `avaritia_more_items-beta-1.0.9-neoforge-1.21.1`（5.21 MB） |
| Java | 21 |
| 语言 | 简中 |

---

## 涉及的文件（jar 内路径）

```
assets/avaritia_more_items/textures/block/photolithography_machine/aaa - 副本.png            (8,797 B)
assets/avaritia_more_items/textures/block/photolithography_machine/aaa - 副本 (2).png        (8,072 B)
assets/avaritia_more_items/textures/gui/sprites/banner/machines - 副本.png                   (1,737 B)
assets/avaritia_more_items/textures/wand/blaze/blaze_double_plate.png - 副本.mcmeta          (142 B)
```

对照的原件（正常存在，无需改动）：

```
assets/avaritia_more_items/textures/block/photolithography_machine/aaa.png
assets/avaritia_more_items/textures/gui/sprites/banner/machines.png
assets/avaritia_more_items/textures/wand/blaze/blaze_double_plate.png
assets/avaritia_more_items/textures/wand/blaze/blaze_double_plate.png.mcmeta
```

---

## 日志输出

`logs/latest.log`，一次启动内重复 4 轮（对应 4 个重载阶段）：

```
[Render thread/ERROR] [net.minecraft.Util/]: Invalid path in pack:
  avaritia_more_items:textures/gui/sprites/banner/machines - 副本.png, ignoring

[Render thread/ERROR] [net.minecraft.Util/]: Invalid path in pack:
  avaritia_more_items:textures/block/photolithography_machine/aaa - 副本.png, ignoring

[Render thread/ERROR] [net.minecraft.Util/]: Invalid path in pack:
  avaritia_more_items:textures/block/photolithography_machine/aaa - 副本 (2).png, ignoring

[Render thread/ERROR] [net.minecraft.Util/]: Invalid path in pack:
  avaritia_more_items:textures/wand/blaze/blaze_double_plate.png - 副本.mcmeta, ignoring
```

---

## 原因

Minecraft 的 `ResourceLocation` 只接受 `[a-z0-9_.-]` 作为路径段字符。` - 副本`（空格 + 中文 + 括号）不合法，因此 `net.minecraft.Util` 在建立资源索引时直接跳过并打印 ERROR。

这 4 个文件显然是开发时在 Windows 资源管理器里复制粘贴产生的中间产物，打包时被一并收进了 jar。

---

## 建议修复

### 1. 删除这 4 个文件（推荐）

从 `src/main/resources/assets/avaritia_more_items/textures/...` 下删除：

```
block/photolithography_machine/aaa - 副本.png
block/photolithography_machine/aaa - 副本 (2).png
gui/sprites/banner/machines - 副本.png
wand/blaze/blaze_double_plate.png - 副本.mcmeta
```

### 2. 加一条打包排除规则（防止再次发生）

`build.gradle`：

```gradle
processResources {
    // 排除 Windows 复制副本与临时文件
    exclude '**/* - 副本*'
    exclude '**/*副本*'
    exclude '**/Thumbs.db'
    exclude '**/desktop.ini'
}
```

若用 `sourceSets` 收集资源，也可以：

```gradle
sourceSets.main.resources {
    exclude '**/* - 副本*'
    exclude '**/Thumbs.db'
    exclude '**/desktop.ini'
}
```

### 3.（可选）CI 加一道检查

在发布流程里加一个校验，扫描 jar 内所有条目名是否符合 `[a-z0-9_./-]`，不合规就 fail，避免同类问题再漏出去。

---

## 补充说明

同一个日志里还有几个**其他模组**的同类问题（供参考，不属 AMI）：

| 模组 | 问题 |
|---|---|
| `flavor_immersed_daily` | `textures/block/` 下有 2 个纯中文文件名贴图 |
| `yes_steve_model` | `builtin/wine_fox/...` 下大量中文命名的 `avatar/`、`animations/`、`functions/` 文件（约 30+ 条，含 `.avif`、`.molang`、`.ogg`） |
| `inventoryprofilesnext` | `mod icon.png`（含空格） |

如果 AMI 作者们有共同的打包模板，这几条可以一起修。

---

## 附：快速自检命令

只检查 `assets/` 下的资源条目（`.class` 文件名允许 `$` 等字符，不能一起查）：

**PowerShell**
```powershell
Add-Type -AssemblyName System.IO.Compression.FileSystem
$z = [System.IO.Compression.ZipFile]::OpenRead("build/libs/avaritia_more_items-xxx.jar")
$z.Entries |
    Where-Object { $_.FullName.StartsWith('assets/') -and $_.FullName -notmatch '^[a-z0-9_./-]+$' } |
    ForEach-Object { $_.FullName }
$z.Dispose()
```

**Python**
```python
import re, sys, zipfile

# ResourceLocation 允许的字符（路径段）
bad = re.compile(r'[^a-z0-9_./-]')

with zipfile.ZipFile(sys.argv[1]) as z:
    for n in z.namelist():
        if n.startswith('assets/') and bad.search(n):
            print(n)
```

**期望输出**：本模组应只剩下面 4 行（修复后为 0 行）

```
assets/avaritia_more_items/textures/block/photolithography_machine/aaa - 副本 (2).png
assets/avaritia_more_items/textures/block/photolithography_machine/aaa - 副本.png
assets/avaritia_more_items/textures/gui/sprites/banner/machines - 副本.png
assets/avaritia_more_items/textures/wand/blaze/blaze_double_plate.png - 副本.mcmeta
```

---

## 另附：`.mcmeta` 副本的额外风险

第 4 个文件 `blaze_double_plate.png - 副本.mcmeta` 值得单独提一句：`.mcmeta` 是**动画/闪烁元数据**，按 MC 规则必须与贴图同名（`xxx.png` + `xxx.png.mcmeta`）。带 ` - 副本` 的它既不对应任何贴图，名字也不合法，属于纯垃圾条目，可确认删除而不影响 `blaze_double_plate.png` 的动画。
