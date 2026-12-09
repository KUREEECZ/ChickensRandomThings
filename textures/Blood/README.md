# Blood texture templates

The temporary fluids use periodic noise: both the tile edges and animation loops repeat. Paint the source PNGs here, then run `python scripts/build-blood-textures.py` to copy them into the mod. Existing source PNGs and `.mcmeta` files are preserved. The generator only creates placeholders that are missing.

| Source | Frame / sheet size | Use |
| --- | --- | --- |
| `blood_still.png` | 16 × 16 / 16 × 256 | Ordinary blood, still surface |
| `blood_flow.png` | 32 × 32 / 32 × 512 | Ordinary blood, flowing surface; two 16-pixel tiles per axis |
| `golden_blood_still.png` | 16 × 16 / 16 × 256 | Golden blood, still surface |
| `golden_blood_flow.png` | 32 × 32 / 32 × 512 | Golden blood, flowing surface; two 16-pixel tiles per axis |
| `coagulated_blood.png` | 16 × 16 | Solid blood formed by lava contact; all six block faces |
| `coagulated_golden_blood.png` | 16 × 16 | Solid golden blood formed by lava contact; all six block faces |
| `blood_bucket.png` | 16 × 16 | Blood bucket item |
| `golden_blood_bucket.png` | 16 × 16 | Golden blood bucket item / temporary Blood toy |
| `holy_regeneration.png` | 18 × 18 | Effect icon, shared by all three tracking levels |
| `holy_addiction.png` | 18 × 18 | Addiction effect icon |
| `holy_addiction_overlay.png` | 128 × 128 RGBA | Screen edge overlay; keep the centre transparent |

Each fluid sheet has sixteen square frames stacked vertically. Metadata uses three ticks per frame, giving a 2.4-second loop. Edit `.png.mcmeta` to change frame timing/count or enable interpolation. Still textures tile as full frames; Minecraft uses half of the larger flow frame for directional UVs, so both sprites have 16-pixel detail per block, matching vanilla fluids. Keep flow patterns tileable across both axes.

The fluids were regenerated directly from the same periodic noise and palette at this lower resolution, rather than resized. To deliberately regenerate only the four fluid sheets, their metadata and their previews, run `python scripts/build-blood-textures.py --regenerate-fluids`. That option overwrites fluid artwork; normal runs preserve it. Bucket art, coagulated blocks, effect icons and the overlay are preserved in either mode.

The `*-frame.png` images show the first frame and `*-preview.gif` files preview the original placeholder animation. They are references, not runtime assets, and are not overwritten after painting. The PNG sheets plus their metadata are installed under `textures/block/`; icons and overlay go to `textures/item/`, `textures/mob_effect/` and `textures/misc/` respectively.

Fluids currently have 244/255 alpha for a mostly opaque look. The addiction overlay is drawn more softly in Golden Blood, and more strongly during withdrawal. All golden regeneration stages heal equally; icon levels are exposure tracking, not stronger healing.
