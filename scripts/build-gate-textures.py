"""Install artist gate sheets, preserving the 16x24 layout and Minecraft mipmaps.

Run after painting textures/IronGate.png, WoodenGate.png or GateTool.png.
Source images are never repainted. Only runtime sheets receive transparent padding.
"""
import json
from pathlib import Path
import shutil
from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "src/main/resources/assets/chickensrandomthings"
DATA = ROOT / "src/main/resources/data/chickensrandomthings"
STYLES = {"iron_gate": "IronGate", "wooden_gate": "WoodenGate"}


def write_json(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    text = json.dumps(value, indent=2) + "\n"
    if not path.exists() or path.read_text(encoding="utf-8") != text:
        path.write_text(text, encoding="utf-8")


SIDES = {"west": (0, False), "east": (0, True), "down": (1, False), "up": (1, True), "north": (2, False), "south": (2, True)}


def model(texture, start, half=False):
    """Real cuboids; keep bar coordinates consistent with GateGeometry.java."""
    height = 8 if half else 16
    wood = texture.endswith("wooden_gate")
    boxes = []
    if wood:
        boxes.append([0, 16-height, 7, 16, 16, 9])
    else:
        for column in (2, 7, 12):
            for u0, u1, v0, v1 in ((column, column+2, 8 if start else 0, 21 if start else 16), (column+1, column+2, 21, 22)):
                if not start and v0 == 21:
                    continue
                lo, hi = max(start, v0), min(start+height, v1)
                if hi > lo:
                    boxes.append([u0, 16+start-hi, 7, u1, 16+start-lo, 9])
    elements = []
    for box in boxes:
        faces = {}
        for side, (axis, positive) in SIDES.items():
            plane = box[axis+3 if positive else axis]
            axes = [i for i in range(3) if i != axis]
            a, b = axes
            original = (box[a], box[b], box[a+3], box[b+3])
            visible = [original]
            for other in boxes:
                if other is box or other[axis if positive else axis+3] != plane:
                    continue
                cut = (other[a], other[b], other[a+3], other[b+3])
                remains = []
                for left, top, right, bottom in visible:
                    x0, y0, x1, y1 = max(left, cut[0]), max(top, cut[1]), min(right, cut[2]), min(bottom, cut[3])
                    if x0 >= x1 or y0 >= y1:
                        remains.append((left, top, right, bottom)); continue
                    for rect in ((left,top,x0,bottom),(x1,top,right,bottom),(x0,top,x1,y0),(x0,y1,x1,bottom)):
                        if rect[2] > rect[0] and rect[3] > rect[1]:
                            remains.append(rect)
                visible = remains
            for rect in visible:
                patch = box.copy(); patch[axis] = patch[axis+3] = plane
                patch[a], patch[b], patch[a+3], patch[b+3] = rect
                if axis == 2:
                    uv = [patch[0], (start+16-patch[4])/2, patch[3], (start+16-patch[1])/2]
                elif axis == 0:
                    uv = [0,0,2,8] if wood else [2,0,4,1]
                else:
                    uv = [patch[0],0,patch[3],1] if wood else [2,0,4,1]
                face = {"texture": "#bars", "uv": uv}
                if plane == (16 if positive else 0):
                    face["cullface"] = side
                if rect == original:
                    faces[side] = face
                else:
                    elements.append({"from": patch[:3], "to": patch[3:], "faces": {side: face}})
        if faces:
            elements.append({"from": box[:3], "to": box[3:], "faces": faces})
    return {"parent": "minecraft:block/block", "render_type": "minecraft:cutout", "textures": {"bars": texture, "particle": texture}, "elements": elements}


def install():
    tool = ROOT / "textures/GateTool.png"
    target = ASSETS / "textures/item/gate_tool.png"
    target.parent.mkdir(parents=True, exist_ok=True)
    shutil.copyfile(tool, target)
    write_json(ASSETS / "models/item/gate_tool.json",
               {"parent": "minecraft:item/handheld", "textures": {"layer0": "chickensrandomthings:item/gate_tool"}})
    for block, artist in {**STYLES, "framed_iron_gate": None}.items():
        source = ROOT / "textures" / f"{artist}.png" if artist else None
        if source:
            with Image.open(source) as image:
                w, h = image.size
                if w < 16 or w % 16 or h * 2 != w * 3 or w & (w - 1):
                    raise ValueError(f"{source.name}: expected 16x24 or a power-of-two scaled equivalent")
                packed = Image.new("RGBA", (w, 2 * w))
                packed.paste(image.convert("RGBA"), (0, 0))
                runtime = ASSETS / "textures/block" / f"{block}.png"
                runtime.parent.mkdir(parents=True, exist_ok=True)
                packed.save(runtime)
        active = block if artist else "iron_gate"
        texture = f"chickensrandomthings:block/{active}"
        for suffix, start, half in (("closed", 0, False), ("bottom", 8, False), ("open_top", 16, True)):
            write_json(ASSETS / "models/block" / f"{block}_{suffix}.json", model(texture, start, half) if artist else {"parent": f"chickensrandomthings:block/{active}_{suffix}"})
        write_json(ASSETS / "models/block" / f"{block}_open.json", {"textures": {"particle": texture}, "elements": []})
        variants = {}
        for axis in ("x", "z"):
            for phase in ("closed", "open", "open_top", "open_panel"):
                for bottom in (False, True):
                    suffix = ("bottom" if bottom else "closed") if phase in ("closed", "open_panel") else phase
                    value = {"model": f"chickensrandomthings:block/{block}_{suffix}"}
                    if axis == "z":
                        value["y"] = 90
                    variants[f"axis={axis},gate_state={phase},bottom={str(bottom).lower()}"] = value
        write_json(ASSETS / "blockstates" / f"{block}.json", {"variants": variants})
        write_json(ASSETS / "models/item" / f"{block}.json", {"parent": f"chickensrandomthings:block/{block}_bottom"})
        write_json(DATA / "loot_table/blocks" / f"{block}.json", {
            "type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"chickensrandomthings:{block}"}],
            "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
        if source:
            print(f"Installed {source.name}: solid cuboid wood or individual iron bars")
    # Iron styles swap freely; wooden sections have their own material recipe.
    write_json(DATA / "recipe/wooden_gate.json", {"type": "minecraft:crafting_shaped", "category": "redstone",
               "pattern": ["PPP", "PRP", "PPP"], "key": {"P": {"tag": "minecraft:planks"}, "R": {"item": "minecraft:redstone_torch"}},
               "result": {"id": "chickensrandomthings:wooden_gate", "count": 8}})
    write_json(DATA / "advancement/recipes/redstone/wooden_gate.json", {
        "parent": "minecraft:recipes/root", "criteria": {
            "has_planks": {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": "#minecraft:planks"}]}},
            "has_recipe": {"trigger": "minecraft:recipe_unlocked", "conditions": {"recipe": "chickensrandomthings:wooden_gate"}}},
        "requirements": [["has_planks", "has_recipe"]], "rewards": {"recipes": ["chickensrandomthings:wooden_gate"]}})
    for source, target in (("framed_iron_gate", "iron_gate"),):
        recipe = f"{target}_from_{source}"
        write_json(DATA / "recipe" / f"{recipe}.json", {"type": "minecraft:crafting_shapeless", "category": "redstone",
                   "ingredients": [{"item": f"chickensrandomthings:{source}"}], "result": {"id": f"chickensrandomthings:{target}", "count": 1}})
        write_json(DATA / "advancement/recipes/redstone" / f"{recipe}.json", {
            "parent": "minecraft:recipes/root", "criteria": {
                "has_gate": {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": f"chickensrandomthings:{source}"}]}},
                "has_recipe": {"trigger": "minecraft:recipe_unlocked", "conditions": {"recipe": f"chickensrandomthings:{recipe}"}}},
            "requirements": [["has_gate", "has_recipe"]], "rewards": {"recipes": [f"chickensrandomthings:{recipe}"]}})


if __name__ == "__main__":
    install()
