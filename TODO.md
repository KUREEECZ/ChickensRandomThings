# Feature TODO

Feature backlog and implementation status. Each feature should have its own server config toggle, following the existing feature configuration.

## Simple Lights

- [x] Add generic light blocks in all 16 vanilla dye colors.

Use the supplied white `textures/LightBlock.png` with vanilla block/item texture tinting for all 16 colors. These are solid, always-on level-15 light sources with bright surfaces. Craft four with glass in the corners, glowstone dust on the edges, and dye in the center. Surround a dye with eight lights of any mixture of colors to produce eight lights of that dye color. Lights drop themselves in their original color. The feature config toggle is `features.simple_lights`; disabled saved lights stop emitting and their lighting is rechecked when chunks load.

## Dimensions of Color

- [x] Add normal and inverted window blocks showing a sky that fades into the selected color.

Craft four using five wool of any colors in the corners and center, with four redstone in the other slots. Convert normal and inverted variants one for one by crafting either alone. The placed block starts white, regardless of the wool used. The active view is a procedural colored sky and fog, without a floor. Floating cubes with subtle color variation and shaded faces slowly rotate around their own centers and fade into the fog with distance. They use a bounded, shared capture rather than adding entities or tracing cubes per pixel. Dye changes only the active view; the supplied casing textures remain unchanged.

Click with any dye to set its color without consuming the dye. A quick double-click with a dye also recolors the immediately adjacent blocks of this type. A quick triple-click recolors all connected blocks of this type. Breaking the block discards its selected color; placing it again starts white.

Repeated clicks use the same dye, hand and target, with at most ten ticks (half a second) between clicks. Adjacency means shared faces. Connected recoloring includes both variants and processes loaded, editable blocks in small server batches. The selected color survives saving and redstone changes. The feature config toggle is `features.color_blocks`.

## Scraping Table

- [x] Add a workstation for extracting one enchantment at a time into a book.

Inputs are an enchanted item and an ordinary book. Enchanted books must contain at least two enchantments so scraping splits them rather than paying to copy a single enchantment. Completing the operation produces an enchanted book containing the item's first enchantment and returns the original item with that enchantment removed. Keep its other enchantments and item data. Scraping costs experience levels, similar to an anvil.

The table uses the supplied `models/ScrapingTable.json` model and `models/ScrapingTable.png` texture for both its placed and item appearances, with a full-width hitbox at enchanting-table height (12/16 of a block). Its anvil-style screen uses `textures/UIChisel.png`, has plus signs on both sides of the arrow, and has no rename field. The first enchantment follows vanilla tooltip order, with registry-ID order for modded enchantments outside that tag. Cost is the vanilla anvil book multiplier times enchantment level, minimum one level, without a 40-level cap. Either output can be collected first; payment and input consumption happen once, and closing returns unused inputs and paid outputs. Craft it with three iron ingots across the top, a crafting table in the centre, and four logs of any types down the remaining side-column slots; bottom centre is empty. The feature toggle is `features.scraping_table`.

## Metal Signs

- [x] Add metal signs supported by two widely spaced legs.

Metal Signs use the vanilla editor and independent text on both sides, with native dyes, glowing text, waxing, rotation, waterlogging, and wall placement. The standing model has two widely spaced legs; wall placement hides them. Craft six from six iron ingots in the top two rows and two iron nuggets in the bottom corners. The feature toggle is `features.metal_signs`.

- [x] Replace the temporary texture with the user's painted version.

The board is three model pixels thick, with text positioned just outside both faces. Its original UV layout is preserved. Paint `textures/MetalSign.png` (64 × 32), using `textures/MetalSign-UV.svg` as the layout guide. The same texture is used for the placed model, vanilla editor preview, and inventory item. Other material variants are still to be decided.

## Futuristic Signs

- [x] Add futuristic signs with a tall box replacing the legs and an animated blue line moving downward.

Uses standard texture-sheet animation with static geometry, native front/back sign editing, and the same interactions as other signs. Six iron ingots across the first two rows, lapis in the bottom corners, and redstone at bottom center produce six signs. The toggle is `features.futuristic_signs`.

- [x] Replace the temporary futuristic art with the user's line-only animation.

The authored `textures/FuturisticSign.png` strip has fourteen 64 × 64 frames; the support is transparent outside the moving line. The authored `src/main/resources/assets/chickensrandomthings/models/item/futuristic_sign.json` supplies geometry and per-face UVs for the item, world, and editor, reloaded with resources. `python scripts/build-sign-textures.py futuristic` installs the PNG unchanged, preserving the artist's animation.

## Hologram Signs

- [x] Add a translucent floating sign above a small projector box.

The authored projector and rotated projection use the artist's static 128 × 128 atlas, with a separate animated line sweeping over the sign plate. The same JSON model and per-face UVs render in the world, editor, and item, with back-face culling disabled. The hologram starts with glowing light-blue text and supports native dyes, ink, waxing, and independent text on each side. Only camera-facing text is drawn, keeping opposite-side writing from overlapping through the panel. Six glass across the first two rows, amethyst shards in the bottom corners, and an iron ingot at bottom center produce six signs. The toggle is `features.hologram_signs`.

- [x] Replace the temporary model and art with the user's hologram model and texture.

The authored model is `src/main/resources/assets/chickensrandomthings/models/item/hologram_sign.json`; art is `textures/HologramSign.png`. The independent plate sweep is `textures/HologramSign-Scan.png` (sixteen 32 × 16 frames). Run `python scripts/build-sign-textures.py hologram` to install the art without repainting it or rebuilding old placeholders.

## Modular Gates

- [x] Add an initial iron gate assembled from connected sections, allowing different widths, heights, and irregular outlines.

Sections connect through shared edges within one vertical plane and orientation, including mixed iron and wood. Clicking any section opens or closes the entire connected gate together. Iron uses individual cuboid bars and wood a solid panel, reusing the 16 x 24 front/back artwork with opaque edge UVs. Framed iron is retired; saved sections use the plain iron model. Closed filler fronts use rows 0-15, bottom fronts rows 8-23, and upward open-top fronts rows 16-23. Only the globally highest sections become open-top, including irregular shapes. Invisible sections remain targetable for closing. Editing an open gate repairs its top caps.

Eight iron bars surrounding a redstone torch produce eight iron sections. Eight planks around a redstone torch produce eight wooden sections. The feature toggle is `features.modular_gates`; `gate_limits.max_blocks` defaults to 4096. Operations check the whole connected component before changing it and refuse oversized gates or unloaded boundaries without loading chunks. Gate sections use passive settings entities with no ticker; open hinged panels additionally save their geometry and restoration data.

- [x] Add 16 x 24 paint-over sheets for plain and framed iron gates, with bottom/filler/open-top UV regions and mixed-style operation.
- [x] Replace the iron gate placeholder sheets with the user's painted versions.
- [x] Add the supplied Modular Wooden Gate style, using the same UV layout and mixed-style operation. Craft eight with eight planks around a redstone torch; mine with an axe. It shares the gate feature toggle and all three opening modes.
- [x] Add a Gate Tool to configure upward, single-door, and double-door opening for a whole gate.
- [x] Replace textured sheets with solid wood and individual iron cuboids, with proper opaque edge UVs in closed, hinged and retracted states.
- [x] Retire decorated iron from new crafting/creative. Preserve saved sections as plain iron and keep a one-for-one recovery recipe for old items.
- [x] Add an upward visual-height setting to the Gate Tool: blank/0 is full height, otherwise upper rows retain their closed look while the entire gate is passable.
- [x] Add whole-gate redstone control using rising/falling edges, with vanilla-style manual overrides while a signal stays unchanged. Hinged gates remember the last manually pushed direction; controls use the original opening.

The single door selects West/East or North/South hinges based on orientation. Double doors use both outside hinges, splitting an odd middle column into two equal pieces. Hinged gates turn 90 degrees away from the opening player, keep collision on their turned panels, and close when either a panel or an original invisible section is clicked. Saving settings closes the gate. Clear destination space is required; close before mining. Settings, style textures, UV crops, and open gate data persist. The shapeless tool recipe is an iron ingot, redstone and a stick; its art is the supplied `textures/GateTool.png`. The tool shares `features.modular_gates`. Run `python scripts/build-gate-textures.py` after editing gate or tool art.

- [ ] Add further gate materials, models, and opening styles using the shared gate controller.

## Toybox Guide

- [x] Add an interactive toybox guide explaining the mod's assorted items, blocks, and features.

The cardboard-box screen has eight groups: Dimensions, Gates, Signs, Simple Lights, Scraping Table, Particles, Enchantments and Blood. The six supplied Chibi sprites represent the categories, while Enchantments keeps the native book. Native game item/block renders remain on the recipe and guide pages. Toys fall into the box, can be dragged onto matching black silhouettes, snap into place and reveal their names. Clicking a sorted toy opens its paged guide, including crafting examples drawn from the world's recipes. An Arrange toys shortcut skips sorting. Progress is saved per player in the world, independent of the held item, and survives reopening, death and logout. `/toybox shuffle` resets only the caller for testing and replays the falling toys when held. Craft one from a chest and a book. Its toggle is `features.toybox`.

- [x] Replace six category toys with the supplied Chibi sprites, keeping the native enchanted book.
- [x] Add circular collisions, bouncing, spinning and mouse-flick throws for loose toys inside the box.
- [x] Use the supplied box background, remapping the interior, controls and circle collisions to its walls.
- [x] Replace the barrel item placeholder with the supplied ToyBox sprite. Keep the existing guide paper as the finished background.

## Bucket of Blood

- [x] Add a harmless thick fluid and bucket, with temporary looping noise textures.

Craft shapelessly with a bucket and three raw meats; mixed meats are accepted through `chickensrandomthings:raw_meat`, based on `c:foods/raw_meat`. Flows every 30 ticks, spreads five horizontal blocks on flat ground, slows swimming like lava, extinguishes fire and causes no contact damage. Normal drowning applies. No infinite-source conversion or Nether evaporation. Sources support buckets and dispensers. Toggle: `features.blood`.

## Bucket of Golden Blood

- [x] Add golden blood with Holy Regeneration, Holy Addiction and an amber edge overlay.

Craft a blood bucket surrounded by eight gold ingots, without returning an extra bucket. Same flow/swimming settings; drowning is prevented. Five seconds each of Holy Regeneration I, II and III track exposure while healing at the same fixed Regeneration I rate. Leaving preserves only the current stage's remaining timer. Expiration inside advances a stage; the third becomes thirty seconds of Holy Addiction. While immersed, addiction refreshes, continues slow healing and suppresses penalties. Outside, it gives Slowness I/Weakness I equivalents until cured with milk or expired. Penalties use owned modifiers and preserve independent potions. Effects save/sync normally. Toggle: `features.golden_blood`.

Both fluids are described in the Blood toybox group. `textures/Blood/` contains editable still/flowing sheets, previews, bucket/effect sprites and the overlay; `scripts/build-blood-textures.py` installs them without replacing painted source files.

- [x] Match vanilla fluid pixel density (16-pixel tiles), and coagulate either blood into its matching solid block when touching lava on any side. Lava remains; water causes no reaction. Temporary 16 × 16 coagulated-block textures are included in `textures/Blood/`.
