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

The table uses the supplied `models/ScrapingTable.json` model and `models/ScrapingTable.png` texture for both its placed and item appearances, with a full-width hitbox at enchanting-table height (12/16 of a block). Its anvil-style screen uses `textures/UIChisel.png`, has plus signs on both sides of the arrow, and has no rename field. The first enchantment follows vanilla tooltip order, with registry-ID order for modded enchantments outside that tag. Cost is the vanilla anvil book multiplier times enchantment level, minimum one level, without a 40-level cap. Either output can be collected first; payment and input consumption happen once, and closing returns unused inputs and paid outputs. Craft it from one iron ingot above a crafting table, with three stone blocks below. The feature toggle is `features.scraping_table`.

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

The authored projector and rotated projection use the artist's static 128 × 128 atlas, with a separate animated line sweeping over the sign plate. The same JSON model and per-face UVs render in the world, editor, and item, with back-face culling disabled. The hologram starts with glowing light-blue text and supports native dyes, ink, waxing, and independent text on each side. Only camera-facing text is drawn, keeping opposite-side writing from overlapping through the panel. Six iron ingots across the first two rows, amethyst shards in the bottom corners, and glass at bottom center produce six signs. The toggle is `features.hologram_signs`.

- [x] Replace the temporary model and art with the user's hologram model and texture.

The authored model is `src/main/resources/assets/chickensrandomthings/models/item/hologram_sign.json`; art is `textures/HologramSign.png`. The independent plate sweep is `textures/HologramSign-Scan.png` (sixteen 32 × 16 frames). Run `python scripts/build-sign-textures.py hologram` to install the art without repainting it or rebuilding old placeholders.

## Info Book

- [ ] Add an in-game guide book explaining the mod's assorted items, blocks, and features.

Use the book for detailed instructions and usage information, keeping individual feature screens uncluttered.

## Bucket of Blood

- [ ] Add a harmless, thick fluid and its bucket.

Craft a bucket of blood from one bucket and three pieces of any raw meat in a crafting table. It flows slowly like lava, but spreads farther than lava and less far than water. Swimming in it is slow, like swimming in lava, without damage or burning.

Before implementation, settle the eligible raw meats, recipe layout, and exact flow distance and timing.

## Bucket of Golden Blood

- [ ] Add golden blood with regeneration while immersed.

Craft it by surrounding a **bucket of blood** with eight gold ingots.

Use the same flow speed, spread distance, and swimming slowdown as ordinary blood. It does not damage or burn entities and grants regeneration while swimming in it. Regeneration strength and refresh duration are still to be decided.
