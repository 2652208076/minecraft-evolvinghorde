"""跑酷塔几何校验：直接读 ParkourCourse.java，检查每一跳的高度、空档和净空。

这不是游戏内手感测试，而是把"跳不跳得到"的硬条件先算死：
- 每跳垂直上升 <= 1 格（原版跳跃最大高度约 1.25 格）；
- 水平空档 <= 3 格（1 格上升时的保守上限）；
- 落点不在塔框原木里，且上方 3 格没有别的平台压头。
"""
from pathlib import Path
import re

SRC = Path(__file__).resolve().parents[1] / "src/main/java/com/evolvinghorde/hub/ParkourCourse.java"
text = SRC.read_text(encoding="utf-8")


def const(name: str, default: int) -> int:
    m = re.search(rf"public static final int {name} = (-?\d+)", text)
    return int(m.group(1)) if m else default


start = dict(x1=const("START_CX", 0) - const("START_HALF", 2),
             z1=const("START_CZ", -47) - const("START_HALF", 2),
             x2=const("START_CX", 0) + const("START_HALF", 2),
             z2=const("START_CZ", -47) + const("START_HALF", 2),
             y=const("START_Y", 1), stage="START", checkpoint=0)
finish = dict(x1=const("FINISH_CX", 5) - const("FINISH_HALF", 2),
              z1=const("FINISH_CZ", -57) - const("FINISH_HALF", 2),
              x2=const("FINISH_CX", 5) + const("FINISH_HALF", 2),
              z2=const("FINISH_CZ", -57) + const("FINISH_HALF", 2),
              y=const("FINISH_Y", 15), stage="FINISH", checkpoint=0)

steps = []
for m in re.finditer(
        r"new Step\((\d+),\s*(-?\d+),\s*(-?\d+),\s*(-?\d+),\s*(-?\d+),\s*(\d+),\s*Stage\.(\w+),\s*(\d+)\)",
        text):
    idx, x1, z1, x2, z2, y, stage, cp = m.groups()
    steps.append(dict(index=int(idx), x1=int(x1), z1=int(z1), x2=int(x2), z2=int(z2),
                      y=int(y), stage=stage, checkpoint=int(cp)))


def gap(a, b):
    gx = 0 if not (a["x2"] < b["x1"] or b["x2"] < a["x1"]) else max(0, max(a["x1"], b["x1"]) - min(a["x2"], b["x2"]) - 1)
    gz = 0 if not (a["z2"] < b["z1"] or b["z2"] < a["z1"]) else max(0, max(a["z1"], b["z1"]) - min(a["z2"], b["z2"]) - 1)
    return gx, gz


def size(p):
    return f"{p['x2'] - p['x1'] + 1}x{p['z2'] - p['z1'] + 1}"


def fmt(p):
    return f"x[{p['x1']:>2},{p['x2']:>2}] z[{p['z1']:>3},{p['z2']:>3}] y={p['y']:>2} {size(p)}"


seq = [start] + steps + [finish]
print(f"路线：{len(steps)} 块平台，{len(steps) + 1} 跳（含起点到第一块、最后一块到金台）")
print("序号  阶段      平台边界 / 高度                   上升  空档(x,z)")
ok = True
max_gap = 0
for i in range(len(seq) - 1):
    a, b = seq[i], seq[i + 1]
    rise = b["y"] - a["y"]
    gx, gz = gap(a, b)
    max_gap = max(max_gap, gx, gz)
    marker = ""
    if rise > 1:
        marker += " [上升>1]"
        ok = False
    if gx > 3 or gz > 3:
        marker += " [空档>3]"
        ok = False
    print(f"{i:>2}  {b['stage']:<9} {fmt(b):<40} {rise:>4}   ({gx},{gz}){marker}")

# 净空：只检查真正"跳上去会撞头"的情况；相邻 1 格高差是台阶，不算压头。
for i, a in enumerate(seq):
    for j, b in enumerate(seq):
        if i == j or b["y"] <= a["y"] + 1:
            continue
        overlap = not (a["x2"] < b["x1"] or b["x2"] < a["x1"] or a["z2"] < b["z1"] or b["z2"] < a["z1"])
        if overlap and b["y"] - a["y"] <= 3:
            print(f"净空警告：{fmt(a)} 上方 {b['y'] - a['y']} 格有 {fmt(b)}")
            ok = False

# 塔框和边界：四角云杉原木在 x=±9,z=-65/-47，平台不能压进去。
for p in seq:
    for lx in (-9, 9):
        for lz in (-65, -47):
            if p["x1"] <= lx <= p["x2"] and p["z1"] <= lz <= p["z2"]:
                print(f"塔框冲突：{fmt(p)} 覆盖角柱 ({lx},{lz})")
                ok = False
    if p["x1"] < -10 or p["x2"] > 10 or p["z1"] < -66 or p["z2"] > -44:
        print(f"越界：{fmt(p)}")
        ok = False

for stage in ("ONE", "TWO", "THREE"):
    group = [p for p in steps if p["stage"] == stage]
    gaps = [max(gap(group[i], group[i + 1])) for i in range(len(group) - 1)]
    sizes = sorted({size(p) for p in group})
    print(f"{stage}: {len(group)} 块平台，尺寸 {sizes}，段内空档 {gaps}")

print("结论：" + ("通过几何硬条件" if ok else "存在不可行/冲突点"))
print(f"最大水平空档：{max_gap} 格；最大上升：{max(b['y'] - a['y'] for a, b in zip(seq, seq[1:]))} 格")

# ------------------------------------------------------------------
# 精准线：1×1 窄台、无检查点，单独校验
# ------------------------------------------------------------------
PREC_SRC = Path(__file__).resolve().parents[1] / "src/main/java/com/evolvinghorde/hub/ParkourPrecision.java"
ptext = PREC_SRC.read_text(encoding="utf-8")


def pconst(name: str, default: int) -> int:
    m = re.search(rf"public static final int {name} = (-?\d+)", ptext)
    return int(m.group(1)) if m else default


pstart = dict(x1=pconst("START_CX", -11) - pconst("START_HALF", 1),
              z1=pconst("START_CZ", -47) - pconst("START_HALF", 1),
              x2=pconst("START_CX", -11) + pconst("START_HALF", 1),
              z2=pconst("START_CZ", -47) + pconst("START_HALF", 1),
              y=pconst("START_Y", 1), stage="START", checkpoint=0)
pfinish = dict(x1=pconst("FINISH_CX", -11) - pconst("FINISH_HALF", 1),
               z1=pconst("FINISH_CZ", -67) - pconst("FINISH_HALF", 1),
               x2=pconst("FINISH_CX", -11) + pconst("FINISH_HALF", 1),
               z2=pconst("FINISH_CZ", -67) + pconst("FINISH_HALF", 1),
               y=pconst("FINISH_Y", 8), stage="FINISH", checkpoint=0)
psteps = []
for m in re.finditer(r"new Step\((\d+),\s*(-?\d+),\s*(-?\d+),\s*(-?\d+)\)", ptext):
    idx, x, z, y = m.groups()
    psteps.append(dict(index=int(idx), x1=int(x), z1=int(z), x2=int(x), z2=int(z),
                       y=int(y), stage="PRECISION", checkpoint=0))

pseq = [pstart] + psteps + [pfinish]
print()
print(f"精准线：{len(psteps)} 块 1×1 平台，{len(psteps) + 1} 跳（含起点到第一块、最后一块到金台）")
print("序号  平台边界 / 高度                   上升  空档(x,z)")
pok = True
pmax_gap = 0
for i in range(len(pseq) - 1):
    a, b = pseq[i], pseq[i + 1]
    rise = b["y"] - a["y"]
    gx, gz = gap(a, b)
    pmax_gap = max(pmax_gap, gx, gz)
    marker = ""
    if rise > 1:
        marker += " [上升>1]"
        pok = False
    if gx > 3 or gz > 3:
        marker += " [空档>3]"
        pok = False
    print(f"{i:>2}  {fmt(b):<40} {rise:>4}   ({gx},{gz}){marker}")

for i, a in enumerate(pseq):
    for j, b in enumerate(pseq):
        if i == j or b["y"] <= a["y"] + 1:
            continue
        overlap = not (a["x2"] < b["x1"] or b["x2"] < a["x1"] or a["z2"] < b["z1"] or b["z2"] < a["z1"])
        if overlap and b["y"] - a["y"] <= 3:
            print(f"精准线净空警告：{fmt(a)} 上方 {b['y'] - a['y']} 格有 {fmt(b)}")
            pok = False

for p in pseq:
    for lx in (-9, 9):
        for lz in (-65, -47):
            if p["x1"] <= lx <= p["x2"] and p["z1"] <= lz <= p["z2"]:
                print(f"精准线塔框冲突：{fmt(p)} 覆盖角柱 ({lx},{lz})")
                pok = False
    if p["x1"] < -12 or p["x2"] > 12 or p["z1"] < -68 or p["z2"] > -44:
        print(f"精准线越界：{fmt(p)}")
        pok = False

print("精准线结论：" + ("通过几何硬条件" if pok else "存在不可行/冲突点"))
print(f"精准线最大水平空档：{pmax_gap} 格；最大上升：{max(b['y'] - a['y'] for a, b in zip(pseq, pseq[1:]))} 格")
if not (ok and pok):
    raise SystemExit(1)

