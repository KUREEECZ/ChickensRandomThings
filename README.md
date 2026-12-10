# Chickens Random Things

A collection of small Minecraft additions as ideas come up. Built for **Minecraft 1.21.1**, **NeoForge 21.1.265**, and **Java 21**. Install the mod on both the client and server.

Upcoming feature ideas and their requirements are tracked in [TODO.md](TODO.md).

Licensed under the [GNU General Public License v2.0 only](LICENSE) (`GPL-2.0-only`). Third-party components retain their respective licenses; their notices are included under `META-INF/licenses/` in the mod jar.

## Code organization and style

The common entry point is `ChickensRandomThings`; it connects configuration, registries and network handlers to the mod event bus. Registration follows NeoForge's [DeferredRegister guidance for 1.21.1](https://docs.neoforged.net/docs/1.21.1/concepts/registries/). The `registry/` package owns blocks, items, block entities, menus, creative tabs, fluids and effects in separate `Mod*` classes. Feature behavior stays in `block/`, `blood/`, `effect/`, `emitter/`, `enchantment/`, `gate/`, `scraping/` and `sign/`; the Toybox has its own `toybox/` package.

`client/ChickensRandomThingsClient` wires client-only handlers. Models, screens, renderers and shaders are grouped under `client/blood/`, `client/emitter/`, `client/gate/`, `client/light/`, `client/scraping/`, `client/sign/`, `client/toybox/` and `client/window/`. Keep client imports out of common feature classes, following NeoForge's [physical-side guidance](https://docs.neoforged.net/docs/1.21.1/concepts/sides/). Mixins remain under `mixin/` and `mixin/client/`.

Gameplay resources stay under `src/main/resources/assets/chickensrandomthings/` and `data/chickensrandomthings/`. The release jar excludes `src/gameTest/`; that source set contains the existing server tests, client checks and benchmarks. `gradle/development.gradle` owns their run configurations and fixtures; `gradle/vscode.gradle` maintains local editor launches. `build.gradle` keeps the shared build, metadata and publishing configuration.

Java uses four spaces, explicit imports, one statement per line, and opening braces on their own lines. Always brace control-flow bodies, including early returns; `else if` chains remain a single chain. Put registry declarations before constructors and helper methods. The Eclipse formatter profile is [config/java-formatter.xml](config/java-formatter.xml), named **Chickens Random Things**; `.editorconfig` records whitespace settings. In VS Code, select that profile with `java.format.settings.url` pointing to `${workspaceFolder}/config/java-formatter.xml` and `java.format.settings.profile` set to `Chickens Random Things`.

Refactors must retain registry IDs, translation keys, resource paths, saved NBT keys, item components and packet field order. Run `.\gradlew.bat build` and `.\gradlew.bat runGameTestServer` between structural changes; use the relevant client checks below after changing client wiring or registration.

## Feature configuration

Start a world/server once to generate `config/chickensrandomthings-server.toml`. Pack authors can also copy the [example config](config-examples/chickensrandomthings-server.toml) into their pack's `config/` directory. Every feature defaults to enabled:

```toml
[features]
toybox = true
blood = true
golden_blood = true
sky_blocks = true
void_blocks = true
ocean_blocks = true
color_blocks = true
simple_lights = true
scraping_table = true
metal_signs = true
futuristic_signs = true
hologram_signs = true
modular_gates = true
soulbound = true
unusing = true
particle_emitter = true
```

Set a value to `false` and restart the world/server. Window settings cover both normal and inverted variants; `simple_lights` covers all 16 light colors. Server settings automatically synchronize to clients. A file with the same name inside a world's `serverconfig/` directory overrides the global file, allowing different worlds to use different feature sets. For VS Code development runs, the global file is under `run/config/`.

Disabled features are hidden from creative menus/search and removed from normal crafting and enchantment acquisition, including librarian trades, fishing treasure and eligible loot. Disabled enchantments cannot be applied through an anvil; existing merchant offers for disabled content are removed when trading opens. The filtering also survives datapack reloads.

Registered IDs and saved item data are preserved. Existing disabled window blocks render as their ordinary textured casings and cannot be newly placed; disabled enchantments keep their saved data but have no effect. Re-enabling a feature restores its behavior. Soulbound items already retained in a dead player's save still finish that respawn safely if the feature is disabled before they return.

## Toybox guide

Craft a **Toybox** from a chest and a book, in any arrangement. Right-click it to look into a cardboard box. Eight falling toys represent the feature groups: **Dimensions, Gates, Signs, Simple Lights, Scraping Table, Particles, Enchantments and Blood**. Six category toys use the supplied 16 x 16 Chibi textures; Enchantments keeps the native enchanted-book render. Their empty slots follow the same artwork silhouettes. The item uses the supplied `textures/Toybox/ToyBox.png` sprite in inventories, hands and as a dropped item.

Drag each toy onto its matching black outline, or click a toy and then its outline. It snaps into place and gains a name; click it again to read the group's guide. Flick a loose toy away from its slot to throw it: circular colliders let toys bounce off each other and the box edges, spin and settle. Holding a toy still before releasing gently drops it. Right-click or Escape releases a held toy without throwing. Sorted toys stay fixed; `/toybox shuffle` frees them for another round. **Arrange toys** completes the sorting immediately. Each group contains several cards with instructions and live crafting recipes. Use the arrow buttons or arrow keys to change cards, scroll longer text, and press Escape to return to the box.

Sorting progress is saved per player in the world, so it survives closing the screen, replacing the item, death and logging out. Another player has their own arrangement. The toybox has no inventory and sorting never consumes or produces items. Pack authors can disable it with `features.toybox`; disabled feature cards remain readable and identify their unavailable content. Recipe examples use the world's current recipes.

Use `/toybox shuffle` to reset your own sorting progress for testing. If held, the toybox immediately reopens with falling toys; their loose positions and falling order are shuffled each time. This command works without operator permission and cannot target other players. The authored textures are in [textures/Toybox](textures/Toybox). Run `python scripts/install-toybox-textures.py` after painting to install them unchanged. Development reference renders go to `build/references/toybox/`, outside the texture folder. The authored box background is installed with the category sprites; its centre floor stretches with the UI while the surrounding flaps frame the play area. Slots, dragging and collision share those inner bounds, and slot outlines preserve the artwork beneath them.

For a connected-client check, run `.\gradlew.bat runClient -PtoyboxSmoke`. It verifies item opening, correct and incorrect drops, saved progress on reopening, the sorting shortcut, guide pages and recipes, scrolling, resource reloads and resizing. Screenshots are saved to `run/client-smoke/screenshots/toybox-*.png`. Server GameTests cover saved-data reloads, player isolation, stale sessions, held-item checks and the crafting recipe.

## Blood and Golden Blood

Craft a Bucket of Blood from an empty bucket and three raw meats, shapeless. The ingredients can be a mixture of beef, pork, chicken, rabbit and mutton, plus modded meats in `c:foods/raw_meat` or the mod's `raw_meat` tag. Surround that bucket with eight gold ingots for a Bucket of Golden Blood. The golden craft carries the original bucket into its result and does not return an extra empty bucket.

Both fluids take 30 ticks between flow updates, spread up to five horizontal blocks from a source/falling column on flat ground, and use lava-like swimming drag. Neither burns, damages by contact, hydrates farmland, evaporates in the Nether or forms infinite sources. Buckets and dispensers place/collect sources normally. Ordinary blood allows drowning; Golden Blood prevents it and replenishes air while submerged.

Contact with lava on any of the six sides solidifies the touching blood into **Coagulated Blood** or **Coagulated Golden Blood**, for both sources and flowing streams. The lava remains. These are ordinary full building blocks, mined with a pickaxe and dropping themselves; the golden block has no healing effects. Water causes no solidification, and vanilla water/lava reactions remain unchanged. Coagulation and creative availability of the matching block follow each blood feature's toggle.

Golden Blood grants **Holy Regen I â†’ II â†’ III**, with five seconds per stage. The levels track exposure; **every stage heals one health point (half a heart) per 50 ticks**, including any remaining stage time after leaving. Re-entering does not refresh an active stage. Only a stage expiring while immersed advances to the next. After the third stage, **Holy Addiction** replaces it.

Addiction refreshes while in Golden Blood, keeps healing at the same rate and has no penalties there. Leaving begins thirty seconds of withdrawal: movement is reduced by 15%, melee attack damage by four, and an amber screen-edge overlay appears. Re-entering suppresses those penalties and softens the overlay. Milk removes addiction and its owned modifiers immediately. Expiration, death and feature disabling also clean up the modifiers; unrelated potion effects are never removed to suppress withdrawal. Active effects/timers use vanilla saving and client synchronization.

The feature switches are `features.blood` and `features.golden_blood`. Disabled buckets/recipes disappear from ordinary acquisition and cannot place fluid; saved fluids remain registered and stop spreading. Disabled Golden Blood stops granting effects and removes its active effects/withdrawal. Both variants are documented in the **Blood** toybox group, currently represented by the temporary golden bucket.

Temporary noise animation sheets, coagulated-block textures, bucket sprites, effect icons and the addiction overlay are in [textures/Blood](textures/Blood). Fluids have 16-pixel detail per block: still frames are 16 Ã— 16, flow frames 32 Ã— 32 for Minecraft's directional UVs. Run `python scripts/build-blood-textures.py` after painting to install them. It generates only missing placeholders and preserves existing source PNGs/metadata; `--regenerate-fluids` explicitly replaces just the four fluid animations and their metadata. Animation uses Minecraft's shared atlas ticker; there are no per-fluid-block entities, custom fluid shaders or physical water simulation.

Run `.\gradlew.bat runClient -PbloodSmoke` for the connected-client check: real bucket placement/pickup, all three stages, withdrawal inside/outside, milk drinking, drowning, fluid sprites and screen overlays. Screenshots go to `run/client-smoke/screenshots/blood-*.png` and `golden-blood-*.png`. Server GameTests additionally cover mixed-meat recipes, bucket conservation, healing parity, stage persistence, re-entry, independent effects, modifier cleanup and flat-ground spread.

## Window blocks

With an active Iris shader pack, the four window effects render after Iris finishes its world pipeline, retaining the world's depth buffer. This avoids Iris suppressing custom shaders; window previews use their own rendering rather than the pack's lighting. The sky capture reads the active framebuffer before terrain, and color cubes render in a separate late capture. Shadow passes skip these preview surfaces. Disabling Iris shaders restores the ordinary rendering path. Iris is optional and is queried only through its public API.

Sky/cloud effects added by a shader pack in later composite passes are not part of the sky-only capture, so the sky window can differ from the pack's finished sky. Matching those effects would need additional rendering or support for the particular pack; copying the final screen would also copy terrain.

All eight blocks are in the **Chickens Random Things** creative tab.

| Block | Without redstone power | With redstone power |
| --- | --- | --- |
| Sky Block | Sky block texture | Live sky window |
| Inverted Sky Block | Live sky window | Inverted sky block texture |
| Void Block | Void block texture | End portal effect |
| Inverted Void Block | End portal effect | Inverted void block texture |
| Ocean Block | Ocean block texture | Procedural ocean window |
| Inverted Ocean Block | Procedural ocean window | Inverted ocean block texture |
| Color Block | Color block texture | Colored sky and fog |
| Inverted Color Block | Colored sky and fog | Inverted color block texture |

The effect covers every exposed face. Matching active windows join seamlessly, including normal/inverted pairs. They retain full block collision and can be mined with a pickaxe, preserving their variant. The void effect is decorative and does not teleport entities.

Sky windows display the current dimension's rendered sky, including its sun, moon, stars, time/weather tint, and clouds when enabled. Clouds follow the client's Off/Fast/Fancy setting and work with Fabulous graphics. The windows hide terrain behind them: the sky is captured before terrain and entities, then Minecraft's cloud renderer draws into the capture. They do not contain a separate world or a custom skybox. One shared sky image and cloud pass are used per frame while sky windows are visible. The first visible frame warms up the capture. Each variant uses its supplied texture on all six faces when inactive and on its inventory item. The original artwork is in `textures/`; Minecraft-ready copies are in `src/main/resources/assets/chickensrandomthings/textures/block/`.

Ocean windows show their own cloudless daylight environment: an infinite ocean viewed from about 1.15 metres above the surface, irregular animated waves, an enlarged sun with soft glare, sunlight reflecting on the water, and haze at the horizon. Nearby waves have procedural surface height and movement parallax, with crest colour and facet lighting that keep the surface readable when looking down. The wave pattern stays anchored as the camera moves. This is a bounded shader height-field effect, with no water physics simulation; distant detail is filtered and displacement fades before the horizon. Adjacent windows share the same horizon and animation. View rays come from the current camera projection, including head bob and FOV, so individual block faces do not warp the view at an angle. It needs no HDRI or ocean image asset; `OceanReference.jpg` is a visual reference and is not included in the jar. The ocean blocks use their supplied textures on all six faces when inactive and on their inventory items.

Ocean quality follows Minecraft's **Graphics** setting: **Fast** uses the original value noise, while **Fancy** and **Fabulous** use 2D simplex noise to reduce square-shaped wave highlights. Changes take effect immediately without restarting or reloading resources. Both shaders share the same lighting, camera and animation code; each compiles only its own noise function. The simplex implementation is adapted from Ashima Arts and Stefan Gustavson's `webgl-noise`, with its MIT notice in `META-INF/licenses/webgl-noise-MIT.txt` inside the jar.

### Crafting

All four base recipes produce **4 blocks**:

```text
M R M
R M R
M R M
```

- **Sky Block:** `M` = lapis lazuli; `R` = redstone dust.
- **Void Block:** `M` = obsidian; `R` = redstone dust.
- **Ocean Block:** `M` = prismarine shards; `R` = redstone dust.
- **Color Block:** `M` = wool of any colors, including a mixture; `R` = redstone dust.

Craft a single block by itself to convert it to its inverted variant. Craft the inverted variant by itself to convert it back, one for one. Recipes unlock in the recipe book when the relevant material or opposite variant is obtained.

### Dimensions of Color

Color windows display a procedural sky fading into dense fog in one of the 16 vanilla dye colors. Floating cubes have shaded faces and subtle variations of the chosen color, becoming fainter with distance so the fog has visible depth. Each cube slowly rotates around its own center with a varied axis, direction and full-turn period of two to five minutes; face lighting follows the rotation. Animation uses world time with smooth partial ticks, pauses with the world, and loops seamlessly. Their centers stay anchored as the camera moves, giving perspective and parallax, including when looking down. There is no floor or cloud layer. The view uses the actual camera projection, including head bob and FOV, so adjoining windows share a continuous view and angled faces do not warp it.

The cube field is one cached mesh of 729 cubes, rendered once per requested frame into a shared image for every color window. Geometry wraps around the observer beyond a soft fog fade, keeping the scene infinite without a growing object count. The capture is capped at 1280x720 on Fancy/Fabulous and 960x540 on Fast, preserving the viewport's aspect ratio. Its half-float material data prevents visible fog quantization bands, with bilinear upsampling at higher screen resolutions. Windows composite that same image with their own dye tint at native resolution. Cubes need no texture assets, entities, server ticks, or per-pixel ray marching. Different colors still share one window render buffer using per-vertex tints; the capture pass runs only while active color windows request it.

Newly placed blocks start white. Right-click with a dye to recolor the active view without consuming the dye. Two quick clicks recolor the target and its six face-sharing neighbors; three quick clicks recolor the entire connected group of loaded, editable color windows, including both variants. Each click must use the same dye, hand and target within ten ticks (half a second) of the previous click. Large connected groups recolor gradually in bounded server batches. Changing the dye or target starts a new gesture and cancels that player's unfinished fill.

The chosen color is saved with the placed block, synchronized to clients, and preserved when redstone switches it. Dyeing also works while inactive, but the casing and inventory textures never change color. Mining drops the ordinary variant without its selected color, so placing it again starts white. Original casing artwork is in `textures/ColorBlock.png` and `textures/InvertedColorBlock.png`; Minecraft-ready copies use `color_block.png` and `inverted_color_block.png` in the block textures directory. Pack authors can disable both variants with `features.color_blocks`.

## Simple Lights

Sixteen solid, always-on light blocks use the vanilla dye colors and emit light at level **15**, including black lights. Their surfaces stay bright at night. The colored surfaces illuminate their surroundings using Minecraft's standard block light. Lights drop themselves in their original color, including when broken by hand; pickaxes mine them faster. Find them in the **Chickens Random Things** creative tab.

Every color uses the supplied `textures/LightBlock.png`, copied unchanged to `assets/chickensrandomthings/textures/block/light_block.png`. Vanilla block and item tint handlers recolor that shared texture, preserving its pattern for placed blocks, inventory items and resource packs. These are ordinary baked blocks, with no block entities or custom shaders.

Craft **four lights** with glass in the corners, glowstone dust on the edges, and a dye in the center:

```text
G S G
S D S
G S G
```

Recolor **eight lights** by surrounding one dye with eight lights. The input lights can be any mixture of colors; the output is eight lights matching the dye. Recipes accept dyes through the standard `c:dyes/<color>` tags, and recoloring uses `chickensrandomthings:simple_lights`.

Set `features.simple_lights = false` to hide the family and its crafting/recoloring recipes and prevent placement. Existing lights stay registered and keep their appearance, but stop emitting light. Loaded saved chunks recheck these light sources so disabling or re-enabling the feature updates stored lighting.

## Metal Signs

Metal Signs have two widely spaced legs and use the vanilla sign editor, with four lines of independent text on each side. Dyes, glow ink, ink sacs, honeycomb waxing, waterlogging, rotation, and wall placement follow vanilla behavior. Wall placement hides the legs. Sneak-place against another sign to extend a horizontal chain, including mixed metal/vanilla chains. Craft six with six iron ingots across the first two rows and iron nuggets in both bottom corners. The feature toggle is `features.metal_signs`.

The painted texture is **`textures/MetalSign.png`**, at **64 Ã— 32 pixels**. Keep the image dimensions and UV positions when repainting. The front panel occupies x=2â€“25, y=2â€“13; the back occupies x=28â€“51, y=2â€“13. Each leg has its own UV island. The board is three model pixels thick, with its existing two-pixel edge UVs stretched to fit, preserving the painting's layout. Front/back text is moved outward to remain above the thicker surfaces. The game texture is `src/main/resources/assets/chickensrandomthings/textures/entity/signs/metal.png`; copying the painted texture there updates the placed signs, editor preview, and inventory model together.

The custom model layer changes only the mod's metal sign material; vanilla sign models and text rendering are preserved. Metal signs use their own registered sign block entity, with vanilla text editing, synchronization, saving and editor-lock ticking.

## Futuristic and Hologram Signs

**Futuristic Signs** use the authored downward-moving light strip in place of their legs; pixels outside the line are transparent, without an opaque support casing. **Hologram Signs** use the authored projector and rotated translucent projection model, with a separate animated line scanning down the plate. Hologram models render brightly and start with glowing light-blue text. Only the text facing the camera is drawn, so writing on the far side does not overlap through the transparent panel. Models and scan layers render without back-face culling in the world, editor, and inventory. Dyes, ink sacs, glow ink, waxing, independent front/back editing, rotation, waterlogging, wall mounting, and horizontal sign chains use native sign behavior. Wall mounting hides the support/projector. The toggles are `features.futuristic_signs` and `features.hologram_signs`.

Both recipes produce six signs. Futuristic Signs use iron ingots in the first two rows, lapis in the bottom corners and redstone between them. Hologram Signs use glass in the first two rows, amethyst shards in the bottom corners and an iron ingot between them.

The current artist sources are **`textures/FuturisticSign.png`**, a 64 Ã— 896 strip with fourteen 64 Ã— 64 frames, and **`textures/HologramSign.png`**, the new model's static 128 Ã— 128 atlas. Both models are read directly from **`src/main/resources/assets/chickensrandomthings/models/item/futuristic_sign.json`** and **`hologram_sign.json`**. Keep the plate as the first element, followed by support/projector elements. The same geometry, rotations, and per-face UVs are baked for the placed sign and editor on resource reload, so edits to either JSON carry through without changing Java model dimensions. Text depth follows the plate thickness. Preserve partial alpha when painting. Install updated art with:

```powershell
python scripts/build-sign-textures.py
```

The helper uses Pillow and copies both authored PNGs unchanged. It normalizes the hologram model's resource IDs and Java rotation fields, and maintains the generated plate-scan overlay. It never rebuilds the art from the old placeholder `-Frame.png` files. Pass `futuristic` or `hologram` to install only one. The separate **`textures/HologramSign-Scan.png`** is a 32 Ã— 256 strip with sixteen 32 Ã— 16 frames at two ticks per frame; edit that strip and its metadata for a custom sweep, or pass `--generate-scan` to recreate the default line. The scan is shared by the world model, editor, and item. Runtime copies live under `assets/chickensrandomthings/textures/entity/signs/`.

The geometry is baked once on resource load, just like native signs. Animation uses Minecraft's shared atlas ticker; there are no per-sign animation timers, particles, moving geometry, or custom shaders. The hologram uses native translucent rendering and full-bright model lighting, without emitting terrain light.

## Modular Gates

Build a gate of any width, height or connected outline using **Modular Iron Gates** and **Modular Wooden Gates**. Both styles join along shared edges in the same vertical plane and orientation, and operate as one gate while retaining each section's material. Wood is a solid two-pixel-thick panel; iron uses three individual cuboid bars with actual gaps and stepped bottom tips. Place the first section facing the wall opening; sneak-place against another section to extend it while preserving its orientation, including mixed materials.

Decorated/framed iron is retired from crafting and the creative tab. Its saved block and item IDs remain registered; existing sections now use the plain iron model and continue operating normally. Craft an old framed section alone to recover one regular iron section. The old artwork remains in `textures/` as a reference.

Right-click any section to open or close the entire connected gate. Closed sections use their style's sheet with thin iron-bars collision. A section with an aligned gate directly below uses rows 0-15; a bottom section uses rows 8-23. This includes mixed styles and updates when blocks below are added or removed. In upward mode, open sections disappear and lose collision; only sections at the gate's highest Y level remain half visible, using rows 16-23. Lower peaks in irregular shapes disappear too. Both the visible caps and invisible sections remain selectable for closing. Adding or removing sections from an open gate recalculates its caps; joining an open gate to a closed one closes the resulting gate. Waterlogging and saved open states are supported.

Craft a **Gate Tool** from an iron ingot, redstone dust and a stick, in any arrangement. Right-click a gate with it to configure the whole connected gate. Choose **Upward**, **Door**, or **Double Door**. Door has a hinge selector: West/East for a gate facing north/south, or North/South for a gate facing east/west. Double Door hinges at both outside edges and splits its width equally, including splitting the middle column of odd-width gates. Both hinged modes turn 90 degrees away from the player opening them. Their panels remain visible and solid in the turned positions. These are instant state changes, like vanilla doors.

Upward mode also has **Visual height (rows)**. Leave it blank or set 0 for the existing full-height opening. A positive value limits how many rows appear to rise, counting from the gate's lowest row: the last of those rows keeps the half-height cap and the rows above retain their closed appearance. This is purely visual: **every section of the open gate loses collision**, including the retained upper rows. Clicking any section closes the whole gate. The setting is saved with the placed gate, copied to newly attached sections and retained when switching opening modes.

Power any original gate section to open the whole connected gate, and remove all power to close it. Hand operation remains available while powered or unpowered, like a vanilla wooden door; an unchanged signal does not undo a manual toggle. The next rising/falling edge takes control again. Hinged redstone openings remember the last direction used by hand, defaulting to south/east before the first manual opening. Controls stay attached to the original opening when the panels swing out. Neighbor changes are coalesced into a one-tick update per connected gate; there is no continuous redstone scan. Loaded-area and size checks still apply, and a blocked powered opening never overwrites obstacles.

Saving settings closes the gate. Click either a turned panel or an invisible section of the original opening to close it without the tool. A hinged gate needs empty destination cells and refuses to open through blocks or entities. Close it before mining or extending its sections; its original opening remains reserved while open. Configuration, open panels, per-section artwork and waterlogging survive saving and loading. The tool uses the supplied `textures/GateTool.png`, installed unchanged.

Paint **`textures/IronGate.png`** and **`textures/WoodenGate.png`**, each **16 x 24 pixels**, then run `python scripts/build-gate-textures.py`. Both use the supplied artist textures. Front/back crops use rows 0-15 for filler sections, 8-23 for the lowest sections, and 16-23 for open-top caps. These overlapping rows should join naturally. Wood side faces use columns 0-1; iron edge faces use columns 2-3, rows 0-1. Keep those edge patches opaque. The installer pads runtime sheets to 16 x 32 for normal mipmaps and builds native cuboid models, using opaque texture regions for their top, bottom and side faces. It preserves the source artwork. Open hinged gates use the same cuboid layout, including half-width cuts in double doors; the collision/selection plane and opening controls remain unchanged.

Surround a redstone torch with eight iron bars to craft **eight iron gate sections**; use eight planks of any mixture of woods instead for **eight wooden gate sections**. Iron sections mine fastest with a pickaxe and require a correct tool to drop; wooden sections mine fastest with an axe and can also be harvested by hand. Wood does not convert into iron. The toggle is `features.modular_gates`, including both materials, legacy sections, redstone operation and the tool; `gate_limits.max_blocks` defaults to 4096. Gates exceeding that limit or touching an unloaded chunk refuse to operate as a whole. Closed and upward gates retain native block models and passive, non-ticking settings entities; open hinged gates also save their panel and restoration data. Neither mode simulates moving entities or runs continuous per-gate updates.

Touching cuboids cull shared faces. Wood edges remain visible beside openings between iron bars. Open hinged models also remove internal clipping faces and solid terrain contacts, including coplanar floor contacts. Faces render outward with back-face culling; the cached cuboid mesh updates only when nearby geometry changes.

## Scraping Table

Right-click a Scraping Table to open its anvil-style screen. The layout is **enchanted item + ordinary book â†’ enchanted book + retained item**, with the supplied chisel sprite in place of the hammer and no rename field. The placed table and inventory item use the supplied `models/ScrapingTable.json` model and `models/ScrapingTable.png` texture. Collision and selection use a full-width box at enchanting-table height (12/16 of a block).

Insert one enchanted item and an unenchanted book. The empty book slot shows a book outline; there are no instructional slot tooltips. The previews extract the first enchantment, keeping its full level on the output book and removing only that enchantment from the retained item. Selection follows vanilla's `minecraft:tooltip_order` enchantment tag; enchantments outside that tag use registry-ID order as a stable fallback. Curses and ordinary Soulbound items are supported. Enchanted books must have at least two enchantments, allowing them to be split; single-enchantment books are rejected. Item durability, custom names, prior-work repair cost, container contents and other components are preserved; the blank book's custom components are also retained on its enchanted output.

The level cost uses the vanilla anvil's book multiplier: `max(1, enchantment anvil cost / 2)` with integer division, multiplied by the extracted enchantment's level. For example, Unbreaking III costs 3 levels and Mending costs 2. There is no 40-level "Too Expensive" limit. Creative bypasses the XP requirement. An enchantment disabled by server config cannot be extracted.

Taking either output commits the operation once: one input item and one book are consumed and the levels are charged. The second output is then yours to collect without another charge; the screen shows **Paid** while it waits. Shift-click and empty-hotbar number-key pickup work. A full inventory blocks shift-click before any charge. Closing returns unused inputs and any paid output still waiting, with normal inventory overflow drops. Unpurchased preview outputs are discarded.

Craft one table with three iron ingots across the top, a crafting table in the centre and four logs in the side columns beneath the iron. Any mix of logs, wood, stripped variants and Nether stems works through `minecraft:logs`. Leave the bottom centre empty:

```text
I I I
L C L
L   L
```

The feature toggle is `features.scraping_table`. Disabling it hides the block and recipe and prevents placement or opening its menu, while keeping saved blocks registered. The original sprite is `textures/UIChisel.png`, copied unchanged to `assets/chickensrandomthings/textures/gui/scraping_chisel.png`.

## Particle emitter

Right-click a **Particle Emitter** to open its editor. The searchable, paged browser includes every registered particle type, including particles from other mods. Tiles show translated names where available, with readable names generated from IDs otherwise. Search accepts names and IDs; pages stop at the first and last page. Visible tiles have private animated previews; hover a tile for its full ID, preview availability and behavior notes. The layout adapts to GUI scale, and the control panel supports the mouse wheel and draggable scrollbar.

- **Emit:** particles per burst, burst interval, optional minimum/maximum lifetime override, point/box/sphere/ring volumes, per-axis volume radius and spawn offset. Timing controls use ticks; twenty ticks equal one second.
- **Move:** custom or native motion, initial velocity and random velocity paired on each XYZ row, gravity (including negative gravity), drag and collision of particles with the world.
- **Look:** start/end size, random size, start/end RGB color and opacity over lifetime. Color fields have live swatches and compact preset palettes; click a live swatch to copy the other endpoint for a uniform tint. Custom hex values remain available. Ordinary sprite particles are recolored while preserving their texture brightness and alpha, so colored sprites such as flames can change hue.
- **Block:** independent model visibility and physical collision, always-on/powered/unpowered/pulse redstone modes, extra particle-options JSON, and copy/paste of the whole settings document. A pulse emits one burst per rising edge; continuous modes use the interval.

**Apply** sends the draft to the server; **Close** discards unsaved edits. Mining an emitter preserves its configuration on the dropped item, and placing it restores the settings. Hidden, non-solid emitters remain selectable. Hold an emitter item in either hand to reveal hidden emitter models for editing.

Some particles require extra data, such as a block, item or vibration target. The **Block** tab provides vanilla defaults and an editable options document using `/particle` JSON fields; modded types with additional required fields need their corresponding options. Native animation, environment checks and custom renderers may still end particles early or limit size/color/opacity controls; these limits are described in the particle hover notes. Effect spawners use a representative tile preview where available, while their actual child effects run in the world. The editor previews have their own bounded simulation and do not spawn particles into the world.

Emitters generate particles locally on nearby clients and synchronize settings, rather than sending packets for each particle. The server config adds `features.particle_emitter` and these limits (including secondary particles):

```toml
[particle_limits]
per_emitter = 512
total = 4096
spawn_per_tick = 256
distance = 64
```

Client Decreased/Minimal particle settings reduce emission counts. Preview particles use a separate small budget. Resource reloads and world changes clear their caches and particle accounting.

Craft one emitter with **obsidian in all four corners**, glass at top centre, **redstoneâ€“observerâ€“redstone** across the middle, and smooth stone at bottom centre. Its model and texture come from `models/ParticleEmitter.bbmodel`; collision and selection use a simple full cube.

## Enchantments

Both enchantments have one level and use Mending's treasure-enchantment acquisition pools: librarian books, fishing treasure and eligible enchanted loot. Their books are also available in the **Chickens Random Things** creative tab. They are compatible with Mending, Unbreaking and each other. With the experimental villager trade rebalance enabled, they join Mending's swamp-special trade pool.

- **Soulbound:** apply a book to any item in an anvil, including ordinary blocks, food and modded items. Enchant single items using the normal anvil rules; matching enchanted stackable items can then be stacked. On death, the entire enchanted stack stays with the player and returns to its original inventory, armor or offhand slot on respawn. Durability, names and container contents are preserved, including when saving and disconnecting before respawning. It is incompatible with Curse of Vanishing.
- **Unusing:** applies to durable gear, including tools, weapons, armor, shields and elytra. Normally, at **five durability or less**, the item becomes inactive until repaired; very short-lived gear uses a smaller reserve. A loaded crossbow also checks the combined durability cost of its volley before firing. Mining, attacks and item use stop; armor loses its attribute bonuses and equipment enchantment effects, shields stop blocking, and elytra stop granting flight. A large durability hit preserves the last point so the item remains repairable. Mending XP and normal repairs reactivate it automatically. Inactive items show a red repair notice in their tooltip.

Soulbound temporarily moves enchanted stacks out of the inventory before player death handlers run, keeping them out of grave snapshots and death drops. It returns them afterward, including if death is cancelled. On a completed death, they remain in the dead player's saved inventory until the respawn handler moves them to the new player. This respects `keepInventory` and End-return behavior without making duplicate copies. The shared death handling has been tested with GraveStone 1.0.40, Corpse 1.1.22 and You're in Grave Danger 2.0.13 on Minecraft 1.21.1; none is a required dependency. Unusing follows the small durability reserve used by [EvilCraft](https://github.com/CyclopsMC/EvilCraft/issues/993), with additional protection against large durability hits and inactive worn equipment.

Unusing also stops Occultism's Dimensional Mineshaft when its miner reaches the inactive durability reserve. The machine generates no further loot while depleted and resumes normally after repair. This is an optional compatibility hook: Occultism itself only checks for `evilcraft:unusing`, so preserving an item's final durability point alone would otherwise let it keep mining. No Occultism or EvilCraft dependency is required to use this mod.

## Development

Curios is an optional Soulbound integration. When Curios API is installed, enchanted accessories in both functional and cosmetic slots stay out of death drops and graves, survive saving before respawn, and return to their original accessory slots. Curios' own behavior remains in charge of unenchanted accessories. No Curios classes are bundled, and Curios is not required to run the mod. This is tested with Curios 9.6.1 on Minecraft 1.21.1, including GraveStone, Corpse and You're in Grave Danger.

```powershell
.\gradlew.bat build
.\gradlew.bat runGameTestServer
.\gradlew.bat runClient
```

The distributable is `build/libs/chickensrandomthings-1.0.0.jar`. GameTests live in `src/gameTest` and are excluded from that jar. They cover window power, placement, recipes, collision, drops and culling, plus enchantment acquisition, survival anvils on ordinary items, death/save/respawn, container contents, `keepInventory`, End returns, durability, item use, inactive armor/shields, and real Mending XP repair. `build` compiles the tests; `runGameTestServer` executes them in `run/gametest`.

In VS Code, select **Client** in **Run and Debug** and press **F5** or the Run button. Each launch repairs its configuration, compiles the mod, and prepares its Minecraft arguments through a Gradle task. The debugger loads classes and resources from `build/`, so it works without VS Code's `bin/` output folders. `gradle/vscode.gradle` manages these shared launch profiles and disables ModDevGradle's VS Code launch generation, which otherwise overwrites them during model-only IDE refreshes. `.vscode/launch.json` and `.vscode/tasks.json` are shared project files. Run `.\gradlew.bat configureVSCodeLaunch` to recreate or repair the four profiles manually.

For a repeatable graphics check:

```powershell
.\gradlew.bat runClient -PwindowSmoke
```

This runs the GameTests, copies their generated world into a separate `run/client-smoke` directory, and launches a display wall. It captures daytime, nighttime with power switched, and a resource reload to `run/client-smoke/screenshots`, then closes automatically. It does not modify normal development saves.

Use `.\gradlew.bat runClient -PgateSmoke` for the modular gate check. It verifies walking collision, native ray selection and clicking invisible sections, whole-gate state synchronization, irregular top caps, iron-bars models, inventory rendering, and resource reloads. Screenshots are saved in the same isolated smoke directory.

Use `.\gradlew.bat runClient -PgateToolSmoke` to verify the tool's screen and settings packets, both hinge choices, opening from either side, walking through a hinged gate, equal leaves for an odd-width double door, selecting turned panels and invisible original sections, and resource reloads. Server GameTests also cover both orientations, blocked destinations, entity obstruction, saved open gate data, waterlogging, restoration, and settings authorization.

Use `.\gradlew.bat runClient -PcloudSmoke` for the cloud-specific scene just below cloud height. It captures Fancy, Off, Fast, Fabulous, and a resource reload in the same screenshot directory, then closes automatically.

Use `.\gradlew.bat runClient -PoceanSmoke` for the procedural ocean preview. It captures a close view at two times, a wall joining normal and inverted ocean windows, the inactive casings, resource reloads, all three graphics modes, both oblique viewing angles, side-to-side walking with head bob enabled, and steep top views of a floor of ocean blocks, then closes automatically. It checks that water pixels animate, that the rendered horizon matches the camera projection during movement, and that live graphics-mode changes and reloads select the appropriate shader. Screenshots are saved to the same directory.

Use `.\gradlew.bat runClient -PoceanNoiseBenchmark` to compare the shipping Fast (value noise) and Fancy/Fabulous (2D simplex noise) shaders, both using analytic derivatives. It renders the complete ocean shader with identical time, camera and wave settings, using paired GPU timestamps and alternating draw order after warmup. The cases cover full-screen horizon, reflection and downward views, plus a 256Ã—256 window. It also checks the shipping surface-intersection function against 262,144 analytically known flat-surface hits to catch search-probe discontinuities. GPU details, median/p95 draw times and comparison images go to `build/reports/ocean-noise/`. These are isolated shader draw measurements, not whole-game FPS measurements; results depend on the GPU and driver. The benchmark lives only in `src/gameTest` and is excluded from the release jar.

After any graphics smoke test or benchmark, run `.\gradlew.bat prepareClientRun` without its optional property to restore normal client launch arguments.

Use `.\gradlew.bat runClient -PenchantmentSmoke` for the connected-client enchantment regression. It checks synchronized enchanted dirt and depleted gear, actual player death and network respawning, inventory slots and counts, normal death drops, and armor reactivation through Mending. Inventory screenshots go to `run/client-smoke/screenshots/enchantments-*.png`; the client closes automatically.

Use `.\gradlew.bat runGameTestServer -PfeatureConfigSmoke` for the isolated all-disabled suite in `run/feature-config`. It checks saved content, inert behavior, blocked acquisition/placement, creative visibility, safe respawning from previously retained inventory, and datapack reloads. `.\gradlew.bat runClient -PfeatureConfigSmoke` adds a connected-client check with an enabled global file and a disabled world override, verifies synchronized recipes/tags and rendering, reloads datapacks, then verifies that settings unload on disconnect. Its screenshots are in `run/feature-config-client/screenshots`. These runs keep the normal development world's configuration separate.

Use `.\gradlew.bat runClient -PemitterSmoke` for the connected-client emitter regression. It checks every vanilla particle's default options, opens the editor through the actual interaction/packet path, edits and applies appearance controls, verifies motion/size/color/lifetime numerically, checks hidden collision and redstone behavior, stresses secondary-effect budgets and reloads resources. Screenshots are saved to `run/client-smoke/screenshots/emitter-*.png`. Emitter GameTests also cover input bounds, save/load, mined-item settings, recipes, redstone mode selection and edit permissions.

Use `.\gradlew.bat runClient -PcolorSmoke` for the Dimensions of Color client check. It samples all 16 dyes rendered together, exercises single/double/triple clicks through the real interaction packets, checks client color synchronization and dye counts, captures white/angled/top views in Fast/Fancy/Fabulous, reloads resources, and compares inactive casing pixels before and after dyeing. Screenshots are saved to `run/client-smoke/screenshots/color-*.png`. Server GameTests cover connected fills across batches, cancellation, gesture resets, saved colors, mining/placement reset, recipes and disabled behavior.

Use `.\gradlew.bat runClient -PcolorCubeBenchmark` to measure the original color gradient, stationary cubes, spinning cubes, and the Fancy ocean shader. Both cube timings include the full shared capture and color-window composite; the report also gives the rotation delta. GPU timestamps alternate variants after warmup, covering full-screen 1080p/1440p/4K views, looking down, a 256x256 window, and Fast capture quality. The check verifies cube visibility, movement parallax, fixed-camera rotation and a seamless animation loop. GPU details, median/p95 timings and comparison images go to `build/reports/color-cubes/`. These are isolated pass costs, not whole-game FPS. Combine `-PcolorSmoke -PcolorCubeBenchmark` to run both checks in one client; it exits automatically when they finish.

Use `.\gradlew.bat runClient -PlightSmoke` for the Simple Lights client check. It verifies all 16 block/item tint handlers, baked texture/tint indices and night-time rendered colors, reloads resources, and checks real illumination and light removal. Screenshots are saved to `run/client-smoke/screenshots/lights-*.png`. Server GameTests check crafting four lights, recoloring eight mixed-color lights, whole-block drops, light propagation and disabled behavior. The test client exits automatically after passing.

Use `.\gradlew.bat runClient -PscrapingSmoke` for the Scraping Table client check. It opens the screen through a real block interaction, moves inputs and collects both output orders through inventory packets, checks insufficient XP, closes with one paid output remaining, performs a second extraction, verifies item data, and reloads the chisel texture. Screenshots are saved to `run/client-smoke/screenshots/scraping-*.png`. Server GameTests additionally cover preview cancellation, hotbar pickup, full inventories, stackable Soulbound sources, curses, costs above 40, and feature disabling. The test client exits automatically after passing.

Use `.\gradlew.bat runClient -PmetalSignSmoke` for the Metal Sign client check. It verifies the two-legged layer, unchanged vanilla signs, native front/back text editing, visible text pixels on all four editor lines for both faces, dye/glow/wax interactions, the inventory texture and resource reloads. Screenshots are saved to `run/client-smoke/screenshots/metal-sign-*.png`. Server GameTests cover standing and wall placement, rotation, waterlogging, saved text, support removal, recipe/drops, and feature disabling.

Use `.\gradlew.bat runClient -PstyledSignSmoke` for both animated sign styles. It checks all four visible editor lines on both faces, real placement/edit packets, animated pixels moving in the GPU atlas, hologram alpha and blend mode, inventory models, and resource reloads. Screenshots are saved to `run/client-smoke/screenshots/futuristic-*.png`, `hologram-*.png`, and `styled-signs-*.png`.

For Iris compatibility checks, install Iris and its Sodium dependency in the isolated client's `run/client-smoke/mods/` folder, select a shader pack in `run/client-smoke/config/iris.properties`, then run `.\gradlew.bat runClient -PshaderPackSmoke`. It checks all four effects, opaque occlusion, shader toggling, color-cube geometry and resource reloads. Screenshots are saved as `run/client-smoke/screenshots/shader-windows-*.png`. The optional Occultism GameTest runs its real Foliot miner when Occultism and its dependencies are installed for the test server; it verifies production before depletion, stopping without free loot, and recovery after repair.

For Soulbound/grave compatibility, install one grave mod and its dependencies in `run/grave-smoke/mods/`, then run `.\gradlew.bat runGameTestServer -PgraveSmoke`. The isolated suite inspects the actual GraveStone, Corpse or You're in Grave Danger storage, checks ordinary drops versus retained stacks, and covers cancelled deaths, saving before respawn, repeated respawn callbacks, `keepInventory` and End returns. The normal server suite also simulates an inventory collector running at the highest death-event priority.

The optional Curios regression suite runs with `.\gradlew.bat runGameTestServer -PcuriosSmoke`. This development flag loads Curios only for that run and uses the isolated `run/curios-smoke/` directory. It checks equipped and cosmetic slots, grave/drop contents, relogging before respawn, duplicate prevention, cancelled deaths, Curios drop overrides, feature disabling, `keepInventory` and End returns. Install a grave mod and its dependencies in that directory's `mods/` folder to exercise the same accessory checks with graves.

## Ideas for later

- Additional window blocks using custom skybox assets, once those files are available.
- Metal signs with two widely spaced legs.
- Floating signs with a futuristic appearance and ordinary sign editing behavior.

The signs can start with models defined in code or JSON; externally supplied models are optional. Final dimensions, materials, recipes, and artwork can be chosen when implementing them.

## Editing textures

`textures/` contains the current source artwork and the animation `.png.mcmeta` files consumed by the installers. Keep those metadata files beside their PNGs; they specify frame sizes and timing. Unused placeholder renders, preview frames, GIFs and UV guides have been removed.

Run the matching installer after painting:

- `python scripts/build-blood-textures.py` installs blood fluids, coagulated blocks, buckets, effect icons and the overlay. It preserves painted source files. Still sheets contain sixteen 16 x 16 frames (16 x 256 total); flow sheets contain sixteen 32 x 32 frames (32 x 512 total) to match Minecraft's directional UVs. Both use three ticks per frame. Only the explicit `--regenerate-fluids` option replaces the four fluid sheets and their metadata with generated noise.
- `python scripts/install-toybox-textures.py` installs the six Chibi category sprites, box background and Toybox item. Toybox smoke-test reference exports go to `build/references/toybox/`.
- `python scripts/build-sign-textures.py` installs the futuristic and hologram sign textures; it preserves the authored PNGs.
- `python scripts/build-gate-textures.py` installs the iron/wooden gate textures and Gate Tool, padding the 16 x 24 source sheets for runtime mipmaps.
