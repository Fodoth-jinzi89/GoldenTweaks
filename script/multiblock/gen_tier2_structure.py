"""从 NBT 生成二级化学反应釜的结构 JSON（data + assets 两份）。

核心 3x3x3 沿用一级的符号（x = 机壳标签、b = 铜线圈、a = 主机、o = 空位），
外面的 204 个铜装饰逐格精确校验，并且**记录方块状态**，这样一键建造放出来的是
朝向正确的完整结构。

符号按「方块 id + 状态」分配，不是按方块种类：同一个楼梯在不同格子朝不同方向，
共用一个符号就写不下各自的朝向。

**坐标映射不是直译。** schematic 里主机的 blockstate 是 facing=west，而结构文件的
行/列是相对机器正面定义的（行沿 -forwards 增长，列沿 right = forwards x up 增长）。
把一级结构（游戏内已验证）与它的 NBT 逐格对照后得到：

    layer  = y
    row    = sizeX - 1 - x
    column = z

    python script/multiblock/gen_tier2_structure.py
"""
import io
import json
import os

import nbtlib

NBT = r"E:\机械动力魔法大冒险\.minecraft\versions\hkx\schematics\basic_chemical_reactor_2.nbt"
OUTS = [
    "src/main/resources/data/goldentweaks/multiblock/structures/chemical_reactor_t2.json",
    "src/main/resources/assets/goldentweaks/multiblock/structures/chemical_reactor_t2.json",
]

# 核心区域（含边界）对应一级结构的局部坐标
CORE_X = (3, 5)
CORE_Y = (1, 3)
CORE_Z = (3, 5)

WILDCARD = "o"

# 核心符号固定，其余按需分配
CORE_SYMBOLS = "abx"

# 分配符号时优先用小写字母，用完再用数字和大写；'?' 是 AMI 保留，'o' 是通配
PREFERRED = ("cfghijklmnprstuvwyz0123456789"
             "ABCDEFGHIJKLMNPQRSTUVWXYZ")

# schematic 里的方块朝向要换算到文件坐标。文件的行沿 -forwards 走、列沿 right 走，
# 而一级结构（已按 cell() 验证过）在 facing=WEST 时与 schematic 逐格重合，由此得到：
#
#     schematic EAST -> file SOUTH     schematic NORTH -> file WEST
#     schematic WEST -> file NORTH     schematic SOUTH -> file EAST
#     上下不变
#
# 少了这一步，一键建造出来的楼梯会整体转错 90 度。
SCHEMATIC_FACING_TO_FILE = {
    "east": "south",
    "west": "north",
    "south": "east",
    "north": "west",
    "up": "up",
    "down": "down",
}

# 由邻居推导、不能写死的属性。
#
# 栏杆的 north/south/east/west 不在此列：它们随结构一起旋转，必须写进文件，否则投影和
# 一键建造都要靠邻块推导才能连上，而推导在某些环境下并不可靠（投影用的是假世界）。
# 这四个方向键按 SCHEMATIC_FACING_TO_FILE 换算，和一个方块的 facing 一样。
#
# waterlogged 仍然跳过：值为 false 时就是默认值，而写上它会走 IronBarsBlock.updateShape 的
# 计划刻分支，在假世界里没有意义。
DERIVED_PROPERTIES = {
    "create:copper_bars": {"waterlogged"},
}

# 栏杆的四面连接位，键是方向，需要跟着结构一起旋转
BAR_CONNECTION_KEYS = ("north", "south", "east", "west")


def file_state(name, props):
    """把 schematic 的 blockstate 换算成结构文件的 state 文本。

    保存全部属性而不是挑几个：楼梯有 half/shape、栏杆有四面连接、灯笼有 hanging、
    铜格栅有 axis、半砖有 type，任何一种漏掉，一键建造出来的结构都和投影不一样。
    """
    skip = DERIVED_PROPERTIES.get(name, set())

    kept = []
    for key in sorted(props):
        if key in skip:
            continue
        value = props[key]
        if key == "facing":
            value = SCHEMATIC_FACING_TO_FILE.get(value, value)
        elif key in BAR_CONNECTION_KEYS:
            # 键是方向，值只是 true/false：换算的是键，不是值
            kept.append(f"{SCHEMATIC_FACING_TO_FILE.get(key, key)}={value}")
            continue
        kept.append(f"{key}={value}")
    return "[" + ",".join(kept) + "]" if kept else None


def main():
    nbt = nbtlib.load(NBT)
    sx, sy, sz = [int(v) for v in nbt["size"]]

    palette = []
    for entry in nbt["palette"]:
        name = str(entry["Name"])
        props = {str(k): str(v) for k, v in entry.get("Properties", {}).items()}
        palette.append((name, props))

    grid = {}
    for block in nbt["blocks"]:
        px, py, pz = [int(v) for v in block["pos"]]
        grid[(px, py, pz)] = int(block["state"])

    keys = {
        "a": "goldentweaks:chemical_plant_controller",
        "b": "goldentweaks:coil_copper",
        "x": "#goldentweaks:multiblock/casing",
    }

    # (block id, state text) -> symbol
    assigned = {}
    pool = [ch for ch in PREFERRED if ch not in CORE_SYMBOLS]

    def symbol_for(name, state_text):
        signature = (name, state_text)
        if signature in assigned:
            return assigned[signature]

        if not pool:
            raise SystemExit(f"符号不够用，无法为 {name} {state_text} 分配")

        symbol = pool.pop(0)
        assigned[signature] = symbol
        if state_text:
            keys[symbol] = {"block": name, "state": f"{name}{state_text}"}
        else:
            keys[symbol] = name
        return symbol

    layers = []
    master_at = None
    for y in range(sy):
        layer = []
        # 行沿 -forwards，即 schematic 的 x 递减
        for row_index in range(sx):
            x = sx - 1 - row_index
            row = ""
            # 列沿 right，即 schematic 的 +z
            for z in range(sz):
                idx = grid.get((x, y, z))
                if idx is None:
                    row += WILDCARD
                    continue

                name, props = palette[idx]
                in_core = (CORE_X[0] <= x <= CORE_X[1]
                           and CORE_Y[0] <= y <= CORE_Y[1]
                           and CORE_Z[0] <= z <= CORE_Z[1])

                if in_core:
                    if name == "goldentweaks:chemical_plant_controller":
                        row += "a"
                        master_at = (x, y, z)
                    elif name == "goldentweaks:coil_copper":
                        row += "b"
                    elif name == "goldentweaks:shell_pe":
                        row += "x"
                    else:
                        raise SystemExit(f"核心内出现未预期的方块 {name} at ({x},{y},{z})")
                else:
                    row += symbol_for(name, file_state(name, props))
            layer.append(row)
        layers.append(layer)

    if master_at is None:
        raise SystemExit("未找到主机")

    document = {
        "layers": layers,
        "keys": keys,
        "master": "a",
        "any": WILDCARD,
    }

    for path in OUTS:
        os.makedirs(os.path.dirname(path), exist_ok=True)
        with io.open(path, "w", encoding="utf-8", newline="\n") as handle:
            json.dump(document, handle, ensure_ascii=False, indent=2)
            handle.write("\n")
        print(f"  wrote {path}")

    print(f"  size {sx}x{sz}x{sy} (w x d x h), master a at column {master_at[0]}, "
          f"layer {master_at[1]}, row {master_at[2]}")
    print(f"  symbols: {len(keys)}  ({len(assigned)} 种装饰变体)")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
