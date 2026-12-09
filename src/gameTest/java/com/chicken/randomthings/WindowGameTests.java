package com.chicken.randomthings;

import com.chicken.randomthings.block.WindowBlock;
import com.chicken.randomthings.block.WindowBlockEntity;
import com.chicken.randomthings.registry.ModBlocks;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(ChickensRandomThings.MOD_ID)
@PrefixGameTestTemplate(false)
public class WindowGameTests
{

    private static List<WindowBlock> windows()
    {
        return List.of(ModBlocks.SKY_BLOCK.get(), ModBlocks.INVERTED_SKY_BLOCK.get(), ModBlocks.VOID_BLOCK.get(),
                ModBlocks.INVERTED_VOID_BLOCK.get(), ModBlocks.OCEAN_BLOCK.get(), ModBlocks.INVERTED_OCEAN_BLOCK.get(),
                ModBlocks.COLOR_BLOCK.get(), ModBlocks.INVERTED_COLOR_BLOCK.get());
    }

    @GameTest(template = "empty")
    public static void redstoneSwitchesEveryVariantFromEverySide(GameTestHelper helper)
    {
        BlockPos pos = new BlockPos(3, 2, 3);
        for (WindowBlock block : windows())
        {
            helper.setBlock(pos, block);
            Object entity = helper.getLevel().getBlockEntity(helper.absolutePos(pos));
            helper.assertTrue(entity instanceof WindowBlockEntity, "Window block entity must exist");
            boolean initiallyActive = block == ModBlocks.INVERTED_SKY_BLOCK.get()
                    || block == ModBlocks.INVERTED_VOID_BLOCK.get() || block == ModBlocks.INVERTED_OCEAN_BLOCK.get()
                    || block == ModBlocks.INVERTED_COLOR_BLOCK.get();
            helper.assertTrue(block.isWindow(helper.getBlockState(pos)) == initiallyActive,
                    "Only inverted variants should start with the window active");
            for (Direction side : Direction.values())
            {
                helper.setBlock(pos.relative(side), Blocks.REDSTONE_BLOCK);
                helper.assertBlockProperty(pos, WindowBlock.POWERED, true);
                helper.assertTrue(block.isWindow(helper.getBlockState(pos)) != initiallyActive,
                        "Power must switch appearance");
                helper.setBlock(pos.relative(side), Blocks.AIR);
                helper.assertBlockProperty(pos, WindowBlock.POWERED, false);
                helper.assertTrue(block.isWindow(helper.getBlockState(pos)) == initiallyActive,
                        "Removing power must restore appearance");
                helper.assertTrue(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) == entity,
                        "Switching must preserve the block entity");
            }
            helper.setBlock(pos, Blocks.AIR);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void placementReadsExistingPower(GameTestHelper helper)
    {
        BlockPos pos = new BlockPos(3, 2, 3);
        helper.setBlock(pos.below(), Blocks.STONE);
        helper.setBlock(pos.east(), Blocks.REDSTONE_BLOCK);
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        for (WindowBlock block : windows())
        {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(block));
            BlockPos support = helper.absolutePos(pos.below());
            UseOnContext context = new UseOnContext(player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(support).add(0, 0.5, 0), Direction.UP, support, false));
            block.asItem().useOn(context);
            helper.assertBlockPresent(block, pos);
            helper.assertBlockProperty(pos, WindowBlock.POWERED, true);
            helper.setBlock(pos, Blocks.AIR);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void recipesProduceFourAndConvertBothWays(GameTestHelper helper)
    {
        List<WindowBlock> blocks = windows();
        var materials = List.of(Items.LAPIS_LAZULI, Items.OBSIDIAN, Items.PRISMARINE_SHARD, Items.WHITE_WOOL);
        for (int pair = 0; pair < blocks.size() / 2; pair++)
        {
            WindowBlock normal = blocks.get(pair * 2);
            WindowBlock inverted = blocks.get(pair * 2 + 1);
            List<ItemStack> grid = new ArrayList<>();
            for (int slot = 0; slot < 9; slot++)
            {
                grid.add(new ItemStack(slot % 2 == 0 ? materials.get(pair) : Items.REDSTONE));
            }
            assertRecipe(helper, CraftingInput.of(3, 3, grid), normal, 4);
            assertRecipe(helper, CraftingInput.of(1, 1, List.of(new ItemStack(normal))), inverted, 1);
            assertRecipe(helper, CraftingInput.of(1, 1, List.of(new ItemStack(inverted))), normal, 1);
        }
        helper.succeed();
    }

    private static void assertRecipe(GameTestHelper helper, CraftingInput input, Block result, int count)
    {
        ItemStack output = helper.getLevel().getRecipeManager()
                .getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
                .orElseThrow(() -> new AssertionError("Missing recipe for " + result)).value()
                .assemble(input, helper.getLevel().registryAccess());
        helper.assertTrue(output.is(result.asItem()) && output.getCount() == count,
                "Unexpected crafting result for " + result);
    }

    @GameTest(template = "empty")
    public static void windowsRemainSolidAndDropTheCorrectVariant(GameTestHelper helper)
    {
        BlockPos pos = new BlockPos(3, 2, 3);
        for (WindowBlock block : windows())
        {
            for (boolean powered : new boolean[] { false, true })
            {
                BlockState state = block.defaultBlockState().setValue(WindowBlock.POWERED, powered);
                helper.setBlock(pos, state);
                helper.assertTrue(
                        Block.isShapeFullBlock(state.getCollisionShape(helper.getLevel(), helper.absolutePos(pos))),
                        "Both appearances must have full block collision");
                helper.assertTrue(
                        state.getRenderShape() == (block.isWindow(state) ? RenderShape.INVISIBLE : RenderShape.MODEL),
                        "Only inactive windows should use the static model");
                List<ItemStack> drops = Block.getDrops(state, helper.getLevel(), helper.absolutePos(pos),
                        helper.getLevel().getBlockEntity(helper.absolutePos(pos)), null,
                        new ItemStack(Items.DIAMOND_PICKAXE));
                helper.assertTrue(
                        drops.size() == 1 && drops.getFirst().is(block.asItem()) && drops.getFirst().getCount() == 1,
                        "Mining must preserve the variant");
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void adjoiningWindowsCullOnlyMatchingActiveFaces(GameTestHelper helper)
    {
        BlockPos pos = new BlockPos(3, 2, 3);
        BlockPos next = pos.east();
        helper.setBlock(pos.below(), Blocks.REDSTONE_BLOCK);
        List<WindowBlock> blocks = windows();
        for (int pair = 0; pair < blocks.size() / 2; pair++)
        {
            WindowBlock normal = blocks.get(pair * 2);
            WindowBlock inverted = blocks.get(pair * 2 + 1);
            helper.setBlock(pos, normal.defaultBlockState().setValue(WindowBlock.POWERED, true));
            helper.setBlock(next, inverted);
            helper.assertTrue(!visibleEastFace(helper, pos),
                    "Matching normal and inverted windows should join seamlessly");
            helper.setBlock(next, inverted.defaultBlockState().setValue(WindowBlock.POWERED, true));
            helper.assertTrue(visibleEastFace(helper, pos), "An inactive casing must not hide an active window face");
            helper.setBlock(next, blocks.get(pair == 0 ? 3 : 1));
            helper.assertTrue(visibleEastFace(helper, pos), "Different window effects must keep their boundary");
        }
        helper.succeed();
    }

    private static boolean visibleEastFace(GameTestHelper helper, BlockPos pos)
    {
        return Block.shouldRenderFace(helper.getBlockState(pos), helper.getLevel(), helper.absolutePos(pos),
                Direction.EAST, helper.absolutePos(pos.east()));
    }
}
