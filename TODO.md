# Feature TODO

Planned additions, not yet implemented. Each feature should have its own server config toggle, following the existing feature configuration.

## Simple Lights

- [ ] Add generic light blocks in all 16 vanilla dye colors.

Use a minimal texture with a clear, solid color. Each block emits light. Recipe and light level are still to be decided.

## Dimensions of Color

- [ ] Add a window block showing a world that fades into its selected color.

Craft it using wool of any color. The placed block starts white, regardless of the wool used. It displays a decorative window effect.

Click with any dye to set its color without consuming the dye. A quick double-click with a dye also recolors the immediately adjacent blocks of this type. A quick triple-click recolors all connected blocks of this type. Breaking the block discards its selected color; placing it again starts white.

Before implementation, settle the wool recipe, the window scene, the quick-click timing, and whether adjacency includes only shared faces or also edges/corners.

## Scraping Table

- [ ] Add a workstation for extracting one enchantment at a time into a book.

Inputs are an enchanted item and an ordinary book. Completing the operation produces an enchanted book containing the item's first enchantment and returns the original item with that enchantment removed. Keep its other enchantments and item data. Scraping costs experience levels, similar to an anvil.

Before implementation, define a consistent meaning of "first enchantment," level-cost scaling, and the table's crafting recipe.

## Bucket of Blood

- [ ] Add a harmless, thick fluid and its bucket.

Craft a bucket of blood from one bucket and three pieces of any raw meat in a crafting table. It flows slowly like lava, but spreads farther than lava and less far than water. Swimming in it is slow, like swimming in lava, without damage or burning.

Before implementation, settle the eligible raw meats, recipe layout, and exact flow distance and timing.

## Bucket of Golden Blood

- [ ] Add golden blood with regeneration while immersed.

Craft it by surrounding a **bucket of blood** with eight gold ingots.

Use the same flow speed, spread distance, and swimming slowdown as ordinary blood. It does not damage or burn entities and grants regeneration while swimming in it. Regeneration strength and refresh duration are still to be decided.
