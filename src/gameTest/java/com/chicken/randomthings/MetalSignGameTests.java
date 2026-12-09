package com.chicken.randomthings;

import com.chicken.randomthings.registry.ModBlockEntities;
import com.chicken.randomthings.registry.ModBlocks;
import com.chicken.randomthings.registry.ModItems;
import com.chicken.randomthings.sign.MetalSignBlockEntity;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.network.FilteredText;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(ChickensRandomThings.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MetalSignGameTests
{

    @GameTest(template = "empty")
    public static void horizontalChainsMatchVanillaWithStandingAndWallSupports(GameTestHelper helper)
    {
        var player = EnchantmentGameTests.player(helper);
        var level = helper.getLevel();
        var origin = new BlockPos(3, 2, 3);
        var absolute = helper.absolutePos(origin);
        // Include vanilla controls and both directions of metal/oak interoperability.
        for (var base : List.of(Blocks.OAK_SIGN, Blocks.OAK_WALL_SIGN, ModBlocks.METAL_SIGN.get(),
                ModBlocks.METAL_WALL_SIGN.get()))
        {
            for (var item : List.of(Items.OAK_SIGN, ModItems.METAL_SIGN_ITEM.get()))
            {
                for (var direction : Direction.Plane.HORIZONTAL)
                {
                    helper.setBlock(origin, Blocks.AIR);
                    helper.setBlock(origin.below(), Blocks.AIR);
                    for (var side : Direction.Plane.HORIZONTAL)
                    {
                        for (int step = 1; step <= 2; step++)
                        {
                            helper.setBlock(origin.relative(side, step), Blocks.AIR);
                            helper.setBlock(origin.relative(side, step).below(), Blocks.AIR);
                        }
                    }
                    var state = base.defaultBlockState();
                    if (base instanceof WallSignBlock)
                    {
                        helper.setBlock(origin.relative(direction.getOpposite()), Blocks.STONE);
                        state = state.setValue(WallSignBlock.FACING, direction);
                    }
                    else
                    {
                        helper.setBlock(origin.below(), Blocks.STONE);
                    }
                    helper.setBlock(origin, state);
                    player.setPos(absolute.getX() + .5 + direction.getStepX() * 3.5, absolute.getY(),
                            absolute.getZ() + .5 + direction.getStepZ() * 3.5);
                    player.setYRot(direction.getOpposite().toYRot());
                    player.setXRot(0);
                    player.setShiftKeyDown(true);
                    player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item, 3));
                    var expected = item == Items.OAK_SIGN ? Blocks.OAK_WALL_SIGN : ModBlocks.METAL_WALL_SIGN.get();
                    for (int step = 1; step <= 2; step++)
                    {
                        var support = absolute.relative(direction, step - 1);
                        var target = origin.relative(direction, step);
                        var hit = Vec3.atCenterOf(support).add(direction.getStepX() * .5, 0, direction.getStepZ() * .5);
                        var result = player.gameMode.useItemOn(player, level, player.getMainHandItem(),
                                InteractionHand.MAIN_HAND, new BlockHitResult(hit, direction, support, false));
                        var placed = helper.getBlockState(target);
                        helper.assertTrue(
                                result.consumesAction() && placed.is(expected)
                                        && placed.getValue(WallSignBlock.FACING) == direction,
                                "Horizontal sign chain failed: " + item + " on " + base + " toward " + direction
                                        + " at step " + step);
                        helper.assertTrue(
                                level.getBlockEntity(helper.absolutePos(target)) instanceof SignBlockEntity
                                        && placed.getCollisionShape(level, helper.absolutePos(target)).isEmpty(),
                                "Attached sign lost normal sign behavior");
                    }
                    helper.assertTrue(player.getMainHandItem().getCount() == 1,
                            "Chaining consumed the wrong number of signs");
                    helper.setBlock(origin, Blocks.AIR);
                    helper.assertBlockPresent(Blocks.AIR, origin.relative(direction));
                    helper.assertBlockPresent(Blocks.AIR, origin.relative(direction, 2));
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void realPlacementSupportsRotationWaterloggingAndWallMounting(GameTestHelper helper)
    {
        var player = EnchantmentGameTests.player(helper);
        var level = helper.getLevel();
        var local = new BlockPos(2, 1, 2);
        var pos = helper.absolutePos(local);
        helper.setBlock(local.below(), Blocks.STONE);
        helper.setBlock(local, Blocks.WATER);
        player.setXRot(80);
        player.setYRot(37);
        player.setPos(pos.getX() + .5, pos.getY(), pos.getZ() - 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.METAL_SIGN_ITEM.get(), 2));
        var support = pos.below();
        var result = player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(support).add(0, .5, 0), Direction.UP, support, false)));
        var state = level.getBlockState(pos);
        helper.assertTrue(result.consumesAction() && state.is(ModBlocks.METAL_SIGN.get())
                && state.getFluidState().getType() == Fluids.WATER && state.getValue(StandingSignBlock.ROTATION) == 10,
                "Standing placement lost vanilla rotation or waterlogging");
        helper.assertTrue(
                level.getBlockEntity(pos) instanceof MetalSignBlockEntity sign
                        && sign.getPlayerWhoMayEdit().equals(player.getUUID())
                        && state.getCollisionShape(level, pos).isEmpty() && player.getMainHandItem().getCount() == 1,
                "Sign placement failed to create a valid editable sign or consume exactly one item");
        helper.setBlock(local, Blocks.AIR);
        helper.setBlock(local.relative(Direction.SOUTH), Blocks.STONE);
        helper.setBlock(local.below(), Blocks.AIR);
        player.setXRot(0);
        player.setYRot(0);
        support = pos.south();
        result = player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(support).add(0, 0, -.5), Direction.NORTH, support, false)));
        state = level.getBlockState(pos);
        helper.assertTrue(result.consumesAction() && state.is(ModBlocks.METAL_WALL_SIGN.get())
                && state.getValue(WallSignBlock.FACING) == Direction.NORTH
                && level.getBlockEntity(pos) instanceof MetalSignBlockEntity, "Wall placement failed");
        helper.setBlock(local.south(), Blocks.AIR);
        helper.assertBlockPresent(Blocks.AIR, local);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void bothSidesEditDyeGlowWaxAndSaveLikeVanilla(GameTestHelper helper)
    {
        var local = new BlockPos(2, 1, 2);
        var pos = helper.absolutePos(local);
        var level = helper.getLevel();
        helper.setBlock(local.below(), Blocks.STONE);
        helper.setBlock(local, ModBlocks.METAL_SIGN.get());
        var sign = (SignBlockEntity) level.getBlockEntity(pos);
        var player = EnchantmentGameTests.player(helper);
        for (boolean front : new boolean[] { true, false })
        {
            sign.setAllowedPlayerEditor(player.getUUID());
            sign.updateSignText(player, front, List.of(FilteredText.passThrough(front ? "Front" : "Back"),
                    FilteredText.passThrough("Two legs"), FilteredText.passThrough(""), FilteredText.passThrough("")));
        }
        helper.assertTrue(
                sign.getFrontText().getMessage(0, false).getString().equals("Front")
                        && sign.getBackText().getMessage(0, false).getString().equals("Back")
                        && sign.getPlayerWhoMayEdit() == null,
                "Front/back native editing failed or did not release its editor lock");
        player.setPos(pos.getX() + .5, pos.getY(), pos.getZ() + 2);
        var state = level.getBlockState(pos);
        boolean front = sign.isFacingFrontText(player);
        for (var item : List.of(Items.BLUE_DYE, Items.GLOW_INK_SAC, Items.HONEYCOMB))
        {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item, 2));
            state.useItemOn(player.getMainHandItem(), level, player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(pos), Direction.SOUTH, pos, false));
            helper.assertTrue(player.getMainHandItem().getCount() == 1,
                    "Sign applicator was not consumed once: " + item);
        }
        helper.assertTrue(sign.getText(front).getColor() == DyeColor.BLUE && sign.getText(front).hasGlowingText()
                && sign.isWaxed(), "Vanilla dye, glow ink or honeycomb behavior failed");
        sign.setAllowedPlayerEditor(player.getUUID());
        sign.updateSignText(player, front, List.of(FilteredText.passThrough("Should not change")));
        helper.assertTrue(!sign.getText(front).getMessage(0, false).getString().equals("Should not change"),
                "Waxed sign text changed");
        var saved = sign.saveWithFullMetadata(level.registryAccess());
        var restored = BlockEntity.loadStatic(pos, state, saved, level.registryAccess());
        helper.assertTrue(
                restored instanceof MetalSignBlockEntity loaded && loaded.isWaxed()
                        && loaded.getText(front).getColor() == DyeColor.BLUE && loaded.getText(front).hasGlowingText()
                        && loaded.getFrontText().getMessage(0, false).getString().equals("Front")
                        && loaded.getBackText().getMessage(0, false).getString().equals("Back"),
                "Saved sign lost its type or text properties");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void recipeAndBothDropsProduceTheSameSignItem(GameTestHelper helper)
    {
        var iron = new ItemStack(Items.IRON_INGOT);
        var nugget = new ItemStack(Items.IRON_NUGGET);
        var input = CraftingInput.of(3, 3,
                List.of(iron, iron, iron, iron, iron, iron, nugget, ItemStack.EMPTY, nugget));
        var level = helper.getLevel();
        var output = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level).orElseThrow().value()
                .assemble(input, level.registryAccess());
        helper.assertTrue(output.is(ModItems.METAL_SIGN_ITEM.get()) && output.getCount() == 6,
                "Wrong sign recipe/count");
        for (var block : List.of(ModBlocks.METAL_SIGN.get(), ModBlocks.METAL_WALL_SIGN.get()))
        {
            var state = block.defaultBlockState();
            var drops = Block.getDrops(state, level, helper.absolutePos(new BlockPos(2, 1, 2)), null, null,
                    ItemStack.EMPTY);
            helper.assertTrue(drops.size() == 1 && drops.getFirst().is(ModItems.METAL_SIGN_ITEM.get())
                    && drops.getFirst().getCount() == 1, "Sign loot produced an incorrect item");
            helper.assertTrue(
                    ModBlockEntities.METAL_SIGN_BLOCK_ENTITY.get().isValid(state)
                            && state.getTicker(level, ModBlockEntities.METAL_SIGN_BLOCK_ENTITY.get()) != null,
                    "Custom sign is invalid or cannot clear editor locks");
        }
        helper.succeed();
    }
}
