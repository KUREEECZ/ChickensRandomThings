package com.chicken.randomthings;

import com.chicken.randomthings.block.WindowBlockEntity;
import com.chicken.randomthings.registry.ModBlocks;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(ChickensRandomThings.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ColorWindowGameTests
{

    @GameTest(template = "empty")
    public static void largeConnectedFillContinuesAcrossTicksAndNewDyeCancelsOldFill(GameTestHelper helper)
    {
        var positions = new ArrayList<BlockPos>();
        for (int x = 1; x <= 5; x++)
        {
            for (int y = 1; y <= 5; y++)
            {
                for (int z = 1; z <= 5; z++)
                {
                    BlockPos pos = new BlockPos(x, y, z);
                    positions.add(pos);
                    helper.setBlock(pos, ModBlocks.INVERTED_COLOR_BLOCK.get());
                }
            }
        }
        BlockPos root = new BlockPos(1, 1, 1);
        BlockPos far = new BlockPos(5, 5, 5);
        var player = EnchantmentGameTests.player(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.RED_DYE));
        use(helper, player, root);
        use(helper, player, root);
        use(helper, player, root);
        helper.assertTrue(window(helper, far).color() == DyeColor.WHITE, "Large fill ran synchronously on the click");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BLUE_DYE));
        use(helper, player, root);
        helper.runAfterDelay(2, () ->
        {
            helper.assertTrue(
                    window(helper, far).color() == DyeColor.WHITE && window(helper, root).color() == DyeColor.BLUE,
                    "Superseded red fill continued after a new dye gesture");
            use(helper, player, root);
            use(helper, player, root);
            helper.runAfterDelay(5, () ->
            {
                for (BlockPos pos : positions)
                {
                    helper.assertTrue(window(helper, pos).color() == DyeColor.BLUE,
                            "Connected fill stopped at a batch boundary");
                }
                helper.succeed();
            });
        });
    }

    @GameTest(template = "empty")
    public static void dyeGesturesTargetSingleNeighborsThenConnectedWindows(GameTestHelper helper)
    {
        BlockPos root = new BlockPos(2, 2, 2);
        BlockPos far = root.east(2);
        BlockPos isolated = new BlockPos(5, 5, 5);
        helper.setBlock(root, ModBlocks.COLOR_BLOCK.get());
        int i = 0;
        for (Direction side : Direction.values())
        {
            helper.setBlock(root.relative(side),
                    i++ % 2 == 0 ? ModBlocks.COLOR_BLOCK.get() : ModBlocks.INVERTED_COLOR_BLOCK.get());
        }
        helper.setBlock(far, ModBlocks.INVERTED_COLOR_BLOCK.get());
        helper.setBlock(isolated, ModBlocks.COLOR_BLOCK.get());
        var player = EnchantmentGameTests.player(helper);
        var dye = new ItemStack(Items.RED_DYE, 3);
        player.setItemInHand(InteractionHand.MAIN_HAND, dye);
        use(helper, player, root);
        helper.assertTrue(window(helper, root).color() == DyeColor.RED, "Single click did not recolor the target");
        for (Direction side : Direction.values())
        {
            helper.assertTrue(window(helper, root.relative(side)).color() == DyeColor.WHITE,
                    "Single click recolored a neighbor");
        }
        use(helper, player, root);
        for (Direction side : Direction.values())
        {
            helper.assertTrue(window(helper, root.relative(side)).color() == DyeColor.RED,
                    "Double click missed a face-sharing neighbor");
        }
        helper.assertTrue(window(helper, far).color() == DyeColor.WHITE,
                "Double click spread beyond immediate neighbors");
        use(helper, player, root);
        helper.runAfterDelay(5, () ->
        {
            helper.assertTrue(window(helper, far).color() == DyeColor.RED,
                    "Triple click did not traverse through already colored blocks");
            helper.assertTrue(window(helper, isolated).color() == DyeColor.WHITE, "Connected fill crossed an air gap");
            helper.assertTrue(dye.getCount() == 3, "Dye was consumed");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void gestureResetsOnDifferentDyeTargetAndTimeoutAndRespectsAdventure(GameTestHelper helper)
    {
        BlockPos root = new BlockPos(2, 2, 2);
        BlockPos next = root.east();
        BlockPos far = root.east(2);
        for (BlockPos pos : List.of(root, next, far))
        {
            helper.setBlock(pos, ModBlocks.COLOR_BLOCK.get());
        }
        var player = EnchantmentGameTests.player(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.RED_DYE));
        use(helper, player, root);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BLUE_DYE));
        use(helper, player, root);
        helper.assertTrue(window(helper, next).color() == DyeColor.WHITE,
                "Changing dye did not reset the click sequence");
        use(helper, player, next);
        helper.assertTrue(window(helper, far).color() == DyeColor.WHITE,
                "Changing targets did not reset the click sequence");
        player.setGameMode(GameType.ADVENTURE);
        use(helper, player, far);
        helper.assertTrue(window(helper, far).color() == DyeColor.WHITE, "Adventure mode can recolor blocks");
        player.setGameMode(GameType.SURVIVAL);
        helper.runAfterDelay(12, () ->
        {
            use(helper, player, next);
            helper.assertTrue(window(helper, far).color() == DyeColor.WHITE,
                    "A slow second click was treated as a double click");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void colorsPersistAndSynchronizeButMinedItemsPlaceWhite(GameTestHelper helper)
    {
        BlockPos pos = new BlockPos(2, 2, 2);
        BlockPos placed = new BlockPos(5, 1, 5);
        var player = EnchantmentGameTests.player(helper);
        for (var block : List.of(ModBlocks.COLOR_BLOCK.get(), ModBlocks.INVERTED_COLOR_BLOCK.get()))
        {
            helper.setBlock(pos, block);
            var window = window(helper, pos);
            helper.assertTrue(window.color() == DyeColor.WHITE, "New block did not default to white");
            for (DyeColor color : DyeColor.values())
            {
                window.setColor(color);
                var saved = window.saveWithFullMetadata(helper.getLevel().registryAccess());
                var loaded = (WindowBlockEntity) BlockEntity.loadStatic(helper.absolutePos(pos),
                        helper.getBlockState(pos), saved, helper.getLevel().registryAccess());
                helper.assertTrue(loaded != null && loaded.color() == color, "Color did not survive saving: " + color);
                helper.assertTrue(
                        window.getUpdateTag(helper.getLevel().registryAccess()).getInt("WindowColor") == color.getId(),
                        "Color missing from client update");
            }
            helper.setBlock(pos.below(), Blocks.REDSTONE_BLOCK);
            helper.assertTrue(window(helper, pos) == window && window.color() == DyeColor.BLACK,
                    "Redstone reset the selected color");
            var drops = Block.getDrops(helper.getBlockState(pos), helper.getLevel(), helper.absolutePos(pos), window,
                    null, new ItemStack(Items.DIAMOND_PICKAXE));
            helper.assertTrue(
                    drops.size() == 1 && drops.getFirst().is(block.asItem())
                            && !drops.getFirst().has(DataComponents.BLOCK_ENTITY_DATA),
                    "Mined item retained the color");
            helper.setBlock(placed, Blocks.AIR);
            helper.setBlock(placed.below(), Blocks.STONE);
            player.setItemInHand(InteractionHand.MAIN_HAND, drops.getFirst());
            BlockPos support = helper.absolutePos(placed.below());
            block.asItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(support).add(0, .5, 0), Direction.UP, support, false)));
            helper.assertBlockPresent(block, placed);
            helper.assertTrue(window(helper, placed).color() == DyeColor.WHITE,
                    "Replaced mined item did not start white");
            helper.setBlock(pos, Blocks.AIR);
            helper.setBlock(pos.below(), Blocks.AIR);
        }
        var wool = List.of(Items.RED_WOOL, Items.BLUE_WOOL, Items.BLACK_WOOL, Items.GREEN_WOOL, Items.YELLOW_WOOL);
        var grid = new ArrayList<ItemStack>();
        for (int slot = 0; slot < 9; slot++)
        {
            grid.add(new ItemStack(slot % 2 == 0 ? wool.get(slot / 2) : Items.REDSTONE));
        }
        var input = CraftingInput.of(3, 3, grid);
        var result = helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
                .orElseThrow(() -> new AssertionError("Mixed wool recipe missing")).value()
                .assemble(input, helper.getLevel().registryAccess());
        helper.assertTrue(result.is(ModBlocks.COLOR_BLOCK.asItem()) && result.getCount() == 4,
                "Any-color wool recipe must yield four color blocks");
        helper.succeed();
    }

    private static WindowBlockEntity window(GameTestHelper helper, BlockPos pos)
    {
        return (WindowBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(pos));
    }

    private static void use(GameTestHelper helper, ServerPlayer player, BlockPos pos)
    {
        BlockPos target = helper.absolutePos(pos);
        helper.getBlockState(pos).useItemOn(player.getMainHandItem(), helper.getLevel(), player,
                InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(target), Direction.NORTH, target, false));
    }
}
