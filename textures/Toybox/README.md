# Toybox paint-over references

The category toys use the artist's six Chibi PNGs below. Their transparency also defines the empty-slot silhouettes. Enchantments keeps Minecraft's native enchanted-book render. The box uses the authored `box-background.png`; the Toybox item uses `ToyBox.png`. The existing code-drawn guide paper is the finished background.

| Source PNG | Category |
| --- | --- |
| `ChibiDimensionBlock.png` | Dimensions |
| `ChibiGate.png` | Gates |
| `ChibiSign.png` | Signs |
| `ChibiSimpleLight.png` | Simple Lights |
| `ChibiScrapingTable.png` | Scraping Table |
| `ChibiParticleEmitter.png` | Particles |
| `ToyBox.png` | Toybox item sprite |

These are 16 x 16 RGBA sprites. Run `python scripts/install-toybox-textures.py` after painting to install unchanged copies of the six category sprites and `box-background.png` under `assets/chickensrandomthings/textures/gui/toybox/`, plus `ToyBox.png` under `assets/chickensrandomthings/textures/item/toybox.png`. Reload resources in game. Categories use their sprites while falling, dragging and placed; the Toybox item sprite appears in inventories, hands and as a dropped item. Recipe and guide examples continue to display actual items.

The original native-render paint-over references are retained below.

| PNG | Canvas | Purpose |
| --- | --- | --- |
| `dimensions.png` | 128 × 128, transparent | Toy for all four window families |
| `gates.png` | 128 × 128, transparent | Toy for both gate materials and the Gate Tool |
| `signs.png` | 128 × 128, transparent | Toy for all three sign styles |
| `lights.png` | 128 × 128, transparent | Toy for all sixteen lights |
| `scraping.png` | 128 × 128, transparent | Scraping Table toy |
| `particles.png` | 128 × 128, transparent | Particle Emitter toy |
| `enchantments.png` | 128 × 128, transparent | Toy for Soulbound and Unusing |
| `toybox-item.png` | 128 × 128, transparent | Original barrel placeholder reference, superseded by `ToyBox.png` |
| `box-background.png` | 700 × 430 | Authored cardboard box currently used in game |
| `guide-background.png` | 700 × 430 | Reference for the finished guide paper, without text, recipes or buttons |
| `toy-reference-sheet.png` | 512 × 256 | Labeled overview of the seven toys |

Keep the toys centred and leave transparent padding for their falling rotation. Their final on-screen size is approximately 24–43 GUI pixels, so large shapes will read best. The slot outline can follow each finished toy's silhouette. No UV layout is required for these flat toy illustrations.

The authored box floor spans x=160–539 and y=122–307. The UI stretches that middle region and draws the surrounding flaps/walls as a 48-GUI-pixel frame so toys and labels still fit at different scales. Collision, dragging, slots and clipping use this same inner rectangle. The title/instructions sit on the top flap; controls sit on the bottom flap. Slot outlines preserve the painted floor and seams beneath them. If the floor moves in a future repaint, update the source bounds in `ToyboxArt.java`.

The guide canvas reserves its top area for headings and example items and its bottom area for page controls. Its exported paper image remains a reference.

The development run `./gradlew.bat runClient -PtoyboxSmoke` exports missing original toy/guide references. It preserves any PNG already in this folder, including your painted files, and never generates over the authored box image. Move an old reference aside before regenerating it.
