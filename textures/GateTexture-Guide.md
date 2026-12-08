# Gate texture layout

Paint `IronGate.png` and `WoodenGate.png`, both 16 pixels wide and 24 pixels high. Keep those dimensions; scaled versions such as 32 x 48 also work. The separate `GateTool.png` is copied unchanged. Current textures are the user's artwork. `FramedIronGate.png` is retained as an unused reference; that style is retired from new crafting and creative, and saved sections use the plain iron model.

| In-game section | Source rows, counting from zero | Size |
| --- | --- | --- |
| Closed, aligned gate directly below | 0-15 | 16 x 16 |
| Closed, no aligned gate directly below | 8-23 | 16 x 16 |
| Upward open-top | 16-23 | 16 x 8 |

Rows 8-15 are shared by the filler and bottom crops. Rows 16-23 are shared by the bottom crop and retracted cap. Design those overlaps to join naturally. The closed bottom crop moves down the sheet; it is not stretched. The open-top crop appears in the upper half of its block. On irregular gates, each local lower edge uses the bottom crop, while only the globally highest sections remain visible when opened upward.

`GateTexture-UV.svg` shows all three front/back crops. Both faces use the same art. Wood is a solid two-pixel-thick cuboid. Iron has three separate two-pixel-square bars at source columns 2-3, 7-8, and 12-13. Their bottom portions end with a one-pixel step at columns 3, 8 and 13, source row 21. Geometry now defines the gaps; painting outside those columns does not add geometry. Collision and selection remain continuous two-pixel-thick planes for reliable interaction.

Wood's side faces sample columns 0-1 and rows 0-15; horizontal edges sample rows 0-1 across the source width. Iron's edges sample the opaque steel patch at columns 2-3, rows 0-1. Keep these patches opaque. No edge face samples the unused padded part of the runtime image. Native JSON models and the opened cuboid mesh use the same bar coordinates; update both `model()` in the installer and `GateGeometry.java` if changing the shape.

The generated models mark boundary end faces for culling against aligned gate sections, including mixed materials. Open-top undersides remain visible where there is an actual gap. Hinged panels remove shared surfaces and solid terrain contacts, render only outward-facing surfaces, and preserve the original UV scale when partial contacts are clipped. These changes do not modify the source PNGs or collision.

The Gate Tool's visual-height limit adds an `open_panel` state using the same full cuboid model and bottom/filler UVs as closed sections, with empty collision. Upper rows can therefore keep their closed appearance while the entire gate remains passable. The installer generates those variants automatically.

After painting, run:

```powershell
python scripts/build-gate-textures.py
```

The installer pads the runtime sheet to 16 x 32 with eight unused transparent rows, keeping Minecraft's normal mipmaps. Do not add padding to the artist file yourself. It regenerates block models and copies the tool icon without repainting any source artwork. Restart the dev client, or rebuild resources and reload them, to see changes.

Iron and Wooden sections can mix in one gate. Configuring, opening and closing affect the whole connected gate; each section keeps its material and correct crop, including hinged panels and the half-column split in odd-width double doors. Legacy decorated sections remain functional and can be crafted alone into regular iron, one for one. Wooden sections use eight planks around a redstone torch to produce eight, with no free conversion between wood and iron.

# Placeholder generation

The initial sheets were generated with the built-in imagegen tool using the prompts below, then mechanically reduced with nearest-neighbor sampling to the requested 16 x 24 grid. They are temporary paint-over references; running the installer never regenerates them. The Gate Tool artwork is the user's unchanged source.

Iron prompt:

> Create a tiny editable Minecraft pixel-art texture template of an iron portcullis gate segment. Exact intended logical pixel grid 16 columns by 24 rows, portrait 2:3 aspect. Flat front-view unlit sprite texture, no perspective, no text, no labels, no border, no scene. Entire canvas is this repeating texture; transparent between bars. Hard pixel edges on a strict 16 by 24 logical pixel grid, no antialiasing. Two narrow shaded steel grey vertical bars at logical x=3..4 and x=11..12 run continuously from top through row19 then taper to simple pointed tips at row23. Horizontal steel crossbars fill rows3..4 and rows11..12. The bottom eight rows 16..23 form the distinct hanging lower bar tips, transparent around the tips, and will also be used alone as the retracted half-height gate. Top sixteen rows 0..15 tile vertically as filler. Bottom sixteen rows8..23 form the bottommost segment with its pointed feet. Small restrained dark grey and silver pixel palette, simple clean temporary Minecraft vanilla-like pixel art for the user to paint over. Output a true transparent PNG sprite, with the logical cells aligned exactly to the canvas edges. This is a technical game texture, do not draw checkerboard transparency, shadows, background, margins, or decorative frame.

Framed prompt:

> Create one tiny Minecraft texture paint-over template, flat unlit front-view sprite for a FRAMED IRON GATE. Intended exact logical pixel dimensions 16 wide by 24 high, using a strict 16 by 24 grid, portrait canvas 2:3 aspect, logical pixels fill whole canvas, no margin, no text. Different from ordinary vertical iron bars: a dark graphite wrought-iron portcullis with side uprights at columns0..1 and14..15, steel crossbars across rows0..1 and8..9, and diagonal steel bracing across the inner 12 pixels with transparent diamond openings, all restrained neutral grey. Lowest 8 logical rows16..23 extend the two side bars into squared or pointed hanging feet with open transparent space between, and have a bottom crossbar at rows17..18. All metal simple two or three flat shades, crisp pixel edges, transparent openings. Technical UV layout: rows0..15 tile vertically as filler, rows8..23 are the bottom segment, rows16..23 alone are half-height hanging tip used when open upward. Keep matching steel structure at 8-row spacing so shared portions join. A basic editable placeholder sprite, no lighting bloom, no gloss, no backdrop, no scene, no perspective, no ground, no checkerboard. Actual transparent PNG.
