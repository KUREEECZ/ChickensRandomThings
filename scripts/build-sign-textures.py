"""Install authored sign textures and normalize the hologram's Java model export.

Run: python scripts/build-sign-textures.py [futuristic|hologram] [--generate-scan]
Requires Pillow. Authored PNGs are copied unchanged; old placeholder frames are never used.
The optional flag rebuilds only the separate generated plate-scan strip.
"""
import argparse
import json
from pathlib import Path
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[1]
TEXTURES = ROOT / "textures"
ASSETS = ROOT / "src/main/resources/assets/chickensrandomthings"
STYLE_NAMES = {"futuristic": "FuturisticSign", "hologram": "HologramSign"}


def write_json(path, data):
    text = json.dumps(data, indent=2) + "\n"
    if not path.exists() or path.read_text() != text:
        path.write_text(text)


def generate_scan():
    sheet = Image.new("RGBA", (32, 16 * 16))
    for index in range(16):
        frame = Image.new("RGBA", (32, 16))
        draw = ImageDraw.Draw(frame)
        for offset, alpha in [(-1, 30), (1, 30), (0, 160)]:
            y = (index + offset) % 16
            draw.line((0, y, 31, y), fill=(64, 213, 255, alpha))
        sheet.paste(frame, (0, index * 16))
    path = TEXTURES / "HologramSign-Scan.png"
    sheet.save(path)
    write_json(Path(str(path) + ".mcmeta"), {"animation": {"width": 32, "height": 16, "frametime": 2, "interpolate": False}})


def prepare_hologram_model(size):
    path = ASSETS / "models/item/hologram_sign.json"
    model = json.loads(path.read_text())
    elements = [element for element in model["elements"] if element.get("name") != "hologram_scan"]
    if not elements:
        raise ValueError("The hologram model must contain the sign plate as its first element")
    for element in elements:
        rotation = element.get("rotation")
        if rotation and "axis" not in rotation:
            axes = [(axis, rotation.get(axis, 0)) for axis in ("x", "y", "z") if rotation.get(axis, 0)]
            if len(axes) > 1:
                raise ValueError("Minecraft 1.21.1 Java model elements support one rotation axis; split multi-axis elements before exporting")
            axis, angle = axes[0] if axes else ("y", 0)
            element["rotation"] = {"angle": angle, "axis": axis, "origin": rotation.get("origin", [8, 8, 8]), "rescale": rotation.get("rescale", False)}
    model["texture_size"] = list(size)
    model["parent"] = "minecraft:block/block"
    model["render_type"] = "chickensrandomthings:sign_translucent"
    textures = model.setdefault("textures", {})
    for key in list(textures):
        if key not in ("particle", "scan"):
            textures[key] = "chickensrandomthings:entity/signs/hologram"
    textures["particle"] = "minecraft:block/iron_block"
    textures["scan"] = "chickensrandomthings:entity/signs/hologram_scan"
    plate = elements[0]
    overlay = {"name": "hologram_scan", "from": plate["from"].copy(), "to": plate["to"].copy(),
               "faces": {face: {"uv": [0, 0, 16, 16], "texture": "#scan"} for face in ("north", "south")}}
    if "rotation" in plate:
        overlay["rotation"] = plate["rotation"].copy()
    overlay["from"][2] -= .01
    overlay["to"][2] += .01
    model["elements"] = elements + [overlay]
    write_json(path, model)


def install(style, regenerate_scan=False):
    source = TEXTURES / (STYLE_NAMES[style] + ".png")
    with Image.open(source) as image:
        size = image.size
    destination = ASSETS / "textures/entity/signs" / (style + ".png")
    destination.parent.mkdir(parents=True, exist_ok=True)
    destination.write_bytes(source.read_bytes())
    if style == "hologram":
        metadata = {"animation": {"width": size[0], "height": size[1], "frametime": 2, "interpolate": False}}
        write_json(Path(str(source) + ".mcmeta"), metadata)
        prepare_hologram_model(size)
        if regenerate_scan or not (TEXTURES / "HologramSign-Scan.png").exists():
            generate_scan()
        for suffix in (".png", ".png.mcmeta"):
            (ASSETS / "textures/entity/signs" / ("hologram_scan" + suffix)).write_bytes((TEXTURES / ("HologramSign-Scan" + suffix)).read_bytes())
    Path(str(destination) + ".mcmeta").write_bytes(Path(str(source) + ".mcmeta").read_bytes())
    if style == "futuristic":
        path = ASSETS / "models/item/futuristic_sign.json"
        model = json.loads(path.read_text())
        model["render_type"] = "chickensrandomthings:sign_translucent"
        write_json(path, model)
    print(f"{STYLE_NAMES[style]}: installed authored {size[0]}x{size[1]} PNG unchanged")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("style", choices=list(STYLE_NAMES), nargs="?")
    parser.add_argument("--generate-scan", action="store_true", help="Regenerate the separate hologram plate-scan strip")
    args = parser.parse_args()
    for style in [args.style] if args.style else STYLE_NAMES:
        install(style, args.generate_scan)
