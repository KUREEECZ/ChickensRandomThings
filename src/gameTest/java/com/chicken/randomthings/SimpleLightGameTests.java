package com.chicken.randomthings;

import com.chicken.randomthings.registry.ModBlocks;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(ChickensRandomThings.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SimpleLightGameTests
{

    @GameTest(template = "empty")
    public static void allSixteenVariantsAreSolidMaximumLightsAndDropTheirOwnColor(GameTestHelper helper)
    {
        BlockPos pos = new BlockPos(3, 2, 3);
        BlockPos absolute = helper.absolutePos(pos);
        helper.assertTrue(ModBlocks.SIMPLE_LIGHTS.size() == 16, "Missing dye colors");
        for (DyeColor color : DyeColor.values())
        {
            var block = ModBlocks.SIMPLE_LIGHTS.get(color).get();
            helper.setBlock(pos, block);
            var state = helper.getBlockState(pos);
            helper.assertTrue(block.color() == color && state.getLightEmission(helper.getLevel(), absolute) == 15,
                    "Wrong dye or light emission: " + color);
            helper.assertTrue(
                    Block.isShapeFullBlock(state.getCollisionShape(helper.getLevel(), absolute))
                            && helper.getLevel().getBlockEntity(absolute) == null,
                    "Lights must be ordinary solid blocks");
            helper.assertTrue(state.emissiveRendering(helper.getLevel(), absolute), "Light surface must stay lit");
            var drops = Block.getDrops(state, helper.getLevel(), absolute, null, null, ItemStack.EMPTY);
            helper.assertTrue(
                    drops.size() == 1 && drops.getFirst().is(block.asItem()) && drops.getFirst().getCount() == 1,
                    "Breaking a light lost or changed its color");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void craftingAndMixedColorRecoloringPreserveExpectedCounts(GameTestHelper helper)
    {
        for (DyeColor color : DyeColor.values())
        {
            var base = new ArrayList<ItemStack>();
            var recolor = new ArrayList<ItemStack>();
            for (int slot = 0; slot < 9; slot++)
            {
                base.add(new ItemStack(
                        slot == 4 ? DyeItem.byColor(color) : slot % 2 == 0 ? Items.GLASS : Items.GLOWSTONE_DUST));
                recolor.add(slot == 4 ? new ItemStack(DyeItem.byColor(color))
                        : new ItemStack(ModBlocks.SIMPLE_LIGHTS.get(DyeColor.byId((color.getId() + slot) % 16)).get()));
            }
            assertRecipe(helper, base, color, 4);
            assertRecipe(helper, recolor, color, 8);
        }
        helper.succeed();
    }

    private static void assertRecipe(GameTestHelper helper, List<ItemStack> grid, DyeColor color, int count)
    {
        var input = CraftingInput.of(3, 3, grid);
        var output = helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
                .orElseThrow(() -> new AssertionError("Missing light recipe: " + color + " count=" + count)).value()
                .assemble(input, helper.getLevel().registryAccess());
        helper.assertTrue(output.is(ModBlocks.SIMPLE_LIGHTS.get(color).asItem()) && output.getCount() == count,
                "Unexpected light recipe result: " + color + " count=" + count);
    }

    @GameTest(template = "empty", timeoutTicks = 160)
    public static void realBlockLightPropagatesAndIsRemovedWhenBroken(GameTestHelper helper)
    {
        // Isolate this test from other GameTests' light sources.
        for (int x = 1; x <= 5; x++)
        {
            for (int y = 1; y <= 5; y++)
            {
                for (int z = 1; z <= 5; z++)
                {
                    helper.setBlock(new BlockPos(x, y, z),
                            x == 1 || x == 5 || y == 1 || y == 5 || z == 1 || z == 5 ? Blocks.STONE : Blocks.AIR);
                }
            }
        }
        BlockPos pos = new BlockPos(3, 3, 3);
        BlockPos neighbor = helper.absolutePos(pos.east());
        helper.setBlock(pos, ModBlocks.SIMPLE_LIGHTS.get(DyeColor.BLACK).get());
        helper.startSequence()
                .thenWaitUntil(
                        () -> helper.assertTrue(helper.getLevel().getBrightness(LightLayer.BLOCK, neighbor) == 14,
                                "Even black lights must illuminate neighboring air at level 14"))
                .thenExecute(() -> helper.setBlock(pos, Blocks.AIR))
                .thenWaitUntil(() -> helper.assertTrue(helper.getLevel().getBrightness(LightLayer.BLOCK, neighbor) == 0,
                        "Removed light left stale block lighting"))
                .thenSucceed();
    }
}
