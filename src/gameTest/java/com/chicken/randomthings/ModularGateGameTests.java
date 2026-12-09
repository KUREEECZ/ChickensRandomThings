package com.chicken.randomthings;

import com.chicken.randomthings.config.FeatureConfig;
import com.chicken.randomthings.gate.GateBlockEntity;
import com.chicken.randomthings.gate.GateController;
import com.chicken.randomthings.gate.GateState;
import com.chicken.randomthings.gate.ModularGateBlock;
import com.chicken.randomthings.registry.ModBlocks;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(ChickensRandomThings.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ModularGateGameTests
{

    private static BlockState gate(Direction.Axis axis)
    {
        return ModBlocks.IRON_GATE.get().defaultBlockState().setValue(ModularGateBlock.AXIS, axis);
    }

    private static List<BlockPos> rectangle(GameTestHelper helper, Direction.Axis axis)
    {
        var cells = new ArrayList<BlockPos>();
        for (int across = 0; across < 3; across++)
        {
            for (int y = 1; y <= 3; y++)
            {
                var pos = axis == Direction.Axis.X ? new BlockPos(2 + across, y, 2) : new BlockPos(2, y, 2 + across);
                helper.setBlock(pos, gate(axis));
                cells.add(pos);
            }
        }
        return cells;
    }

    private static void click(GameTestHelper helper, BlockPos pos)
    {
        var player = EnchantmentGameTests.player(helper);
        var absolute = helper.absolutePos(pos);
        var result = player.gameMode.useItemOn(player, helper.getLevel(), ItemStack.EMPTY, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(absolute), Direction.NORTH, absolute, false));
        helper.assertTrue(result.consumesAction(), "Gate click was not handled");
    }

    private static void expect(GameTestHelper helper, BlockPos pos, GateState expected)
    {
        helper.assertTrue(helper.getBlockState(pos).getValue(ModularGateBlock.STATE) == expected,
                "Wrong gate state at " + pos + ": expected " + expected);
    }

    @GameTest(template = "empty")
    public static void rectanglesToggleTogetherOnBothAxesAndHiddenCellsRemainClickable(GameTestHelper helper)
    {
        for (var axis : new Direction.Axis[] { Direction.Axis.X, Direction.Axis.Z })
        {
            var cells = rectangle(helper, axis);
            click(helper, cells.getFirst());
            for (var pos : cells)
            {
                expect(helper, pos, pos.getY() == 3 ? GateState.OPEN_TOP : GateState.OPEN);
                var state = helper.getBlockState(pos);
                var absolute = helper.absolutePos(pos);
                helper.assertTrue(
                        state.getCollisionShape(helper.getLevel(), absolute).isEmpty()
                                && !state.getShape(helper.getLevel(), absolute).isEmpty(),
                        "Open section either blocks passage or cannot be targeted");
                helper.assertTrue(
                        state.getRenderShape() == (pos.getY() == 3 ? RenderShape.MODEL : RenderShape.INVISIBLE),
                        "Wrong open rendering state");
                helper.assertTrue(helper.getLevel().getBlockEntity(absolute) instanceof GateBlockEntity,
                        "Gate settings were not initialized");
            }
            // An invisible cell closes the entire gate.
            click(helper, cells.getFirst());
            for (var pos : cells)
            {
                expect(helper, pos, GateState.CLOSED);
            }
            // The cap also operates the whole gate.
            click(helper, cells.getLast());
            // The cap also operates the whole gate.
            click(helper, cells.getLast());
            for (var pos : cells)
            {
                expect(helper, pos, GateState.CLOSED);
                helper.setBlock(pos, Blocks.AIR);
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void irregularGatesUseGlobalHeightAndExcludeDiagonalsParallelPlanesAndOtherAxes(GameTestHelper helper)
    {
        var cells = List.of(new BlockPos(1, 1, 2), new BlockPos(2, 1, 2), new BlockPos(3, 1, 2), new BlockPos(1, 2, 2),
                new BlockPos(1, 3, 2), new BlockPos(1, 4, 2), new BlockPos(3, 2, 2), new BlockPos(3, 3, 2),
                new BlockPos(3, 4, 2), new BlockPos(4, 3, 2));
        for (var pos : cells)
        {
            helper.setBlock(pos, gate(Direction.Axis.X));
        }
        var diagonal = new BlockPos(5, 4, 2);
        var parallel = new BlockPos(1, 1, 3);
        var perpendicular = new BlockPos(0, 1, 2);
        helper.setBlock(diagonal, gate(Direction.Axis.X));
        helper.setBlock(parallel, gate(Direction.Axis.X));
        helper.setBlock(perpendicular, gate(Direction.Axis.Z));
        click(helper, cells.getFirst());
        for (var pos : cells)
        {
            expect(helper, pos, pos.getY() == 4 ? GateState.OPEN_TOP : GateState.OPEN);
        }
        expect(helper, diagonal, GateState.CLOSED);
        expect(helper, parallel, GateState.CLOSED);
        expect(helper, perpendicular, GateState.CLOSED);
        click(helper, new BlockPos(4, 3, 2));
        for (var pos : cells)
        {
            expect(helper, pos, GateState.CLOSED);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void sizeAndUnloadedBoundariesRefuseWithoutPartialChangesOrChunkLoads(GameTestHelper helper)
    {
        var cells = rectangle(helper, Direction.Axis.X);
        var player = EnchantmentGameTests.player(helper);
        var level = helper.getLevel();
        int oldLimit = FeatureConfig.GATE_MAX_BLOCKS.get();
        try
        {
            FeatureConfig.GATE_MAX_BLOCKS.set(8);
            FeatureConfig.GATE_MAX_BLOCKS.clearCache();
            helper.assertTrue(!GateController.toggle(level, helper.absolutePos(cells.getFirst()), player),
                    "Oversized gate operated");
            for (var pos : cells)
            {
                expect(helper, pos, GateState.CLOSED);
            }
            FeatureConfig.GATE_MAX_BLOCKS.set(16);
            FeatureConfig.GATE_MAX_BLOCKS.clearCache();
            click(helper, cells.getFirst());
            FeatureConfig.GATE_MAX_BLOCKS.set(8);
            FeatureConfig.GATE_MAX_BLOCKS.clearCache();
            helper.assertTrue(!GateController.toggle(level, helper.absolutePos(cells.getFirst()), player),
                    "Oversized open gate partially closed");
            for (var pos : cells)
            {
                expect(helper, pos, pos.getY() == 3 ? GateState.OPEN_TOP : GateState.OPEN);
            }
        }
        finally
        {
            FeatureConfig.GATE_MAX_BLOCKS.set(oldLimit);
            FeatureConfig.GATE_MAX_BLOCKS.clearCache();
        }
        var home = helper.absolutePos(new BlockPos(3, 1, 3));
        BlockPos edge = null;
        for (int offset = 0; offset < 128; offset++)
        {
            var candidate = new BlockPos(((home.getX() >> 4) + offset) * 16 + 15, 96, (home.getZ() >> 4) * 16 + 8);
            if (level.hasChunkAt(candidate) && !level.hasChunkAt(candidate.east()))
            {
                edge = candidate;
                break;
            }
        }
        helper.assertTrue(edge != null, "No loaded/unloaded chunk boundary found for gate test");
        var original = level.getBlockState(edge);
        try
        {
            // Avoid vanilla neighbor-shape updates loading the adjacent chunk during setup.
            level.setBlock(edge, gate(Direction.Axis.X), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            helper.assertTrue(
                    GateController.collect(level, edge, 4096).problem() == GateController.Problem.UNLOADED
                            && !GateController.toggle(level, edge, player),
                    "Incomplete component was allowed to operate");
            helper.assertTrue(
                    level.getBlockState(edge).getValue(ModularGateBlock.STATE) == GateState.CLOSED
                            && !level.hasChunkAt(edge.east()),
                    "Gate changed a partial component or force-loaded its neighbor");
        }
        finally
        {
            level.setBlock(edge, original, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void placementInheritsOrientationAndOpenModeAndKeepsWater(GameTestHelper helper)
    {
        var local = new BlockPos(2, 1, 2);
        var absolute = helper.absolutePos(local);
        var level = helper.getLevel();
        helper.setBlock(local.below(), Blocks.STONE);
        helper.setBlock(local, Blocks.WATER);
        var player = EnchantmentGameTests.player(helper);
        player.setYRot(0);
        player.setXRot(70);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModBlocks.IRON_GATE.get(), 2));
        var support = absolute.below();
        player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(support).add(0, .5, 0), Direction.UP, support, false)));
        helper.assertTrue(
                helper.getBlockState(local).is(ModBlocks.IRON_GATE.get())
                        && helper.getBlockState(local).getValue(ModularGateBlock.AXIS) == Direction.Axis.X
                        && helper.getBlockState(local).getValue(ModularGateBlock.WATERLOGGED),
                "Initial placement orientation/waterlogging failed");
        var remaining = player.getMainHandItem().copy();
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        click(helper, local);
        player.setItemInHand(InteractionHand.MAIN_HAND, remaining);
        player.setYRot(90);
        player.setXRot(-70);
        player.setShiftKeyDown(true);
        player.gameMode.useItemOn(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(absolute).add(0, .5, 0), Direction.UP, absolute, false));
        helper.runAfterDelay(3, () ->
        {
            expect(helper, local, GateState.OPEN);
            expect(helper, local.above(), GateState.OPEN_TOP);
            helper.assertTrue(
                    helper.getBlockState(local.above()).getValue(ModularGateBlock.AXIS) == Direction.Axis.X
                            && helper.getBlockState(local).getFluidState().getType() == Fluids.WATER,
                    "Joining an open gate lost orientation/water");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void editingOpenGatesRepairsTopCapsAfterRemovalAndSplitting(GameTestHelper helper)
    {
        var cells = List.of(new BlockPos(1, 1, 2), new BlockPos(2, 1, 2), new BlockPos(3, 1, 2), new BlockPos(1, 2, 2),
                new BlockPos(1, 3, 2), new BlockPos(1, 4, 2), new BlockPos(3, 2, 2));
        for (var pos : cells)
        {
            helper.setBlock(pos, gate(Direction.Axis.X));
        }
        click(helper, cells.getFirst());
        helper.setBlock(new BlockPos(1, 4, 2), Blocks.AIR);
        helper.runAfterDelay(3, () ->
        {
            expect(helper, new BlockPos(1, 3, 2), GateState.OPEN_TOP);
            expect(helper, new BlockPos(3, 2, 2), GateState.OPEN);
            helper.setBlock(new BlockPos(2, 1, 2), Blocks.AIR);
            helper.runAfterDelay(3, () ->
            {
                expect(helper, new BlockPos(1, 3, 2), GateState.OPEN_TOP);
                expect(helper, new BlockPos(3, 2, 2), GateState.OPEN_TOP);
                helper.succeed();
            });
        });
    }

    @GameTest(template = "empty")
    public static void barsCollisionHalfCapRecipeDropsAndStateSaveRoundTrip(GameTestHelper helper)
    {
        var local = new BlockPos(3, 1, 3);
        var pos = helper.absolutePos(local);
        var level = helper.getLevel();
        for (var axis : new Direction.Axis[] { Direction.Axis.X, Direction.Axis.Z })
        {
            var bars = Blocks.IRON_BARS.defaultBlockState();
            bars = axis == Direction.Axis.X
                    ? bars.setValue(BlockStateProperties.EAST, true).setValue(BlockStateProperties.WEST, true)
                    : bars.setValue(BlockStateProperties.NORTH, true).setValue(BlockStateProperties.SOUTH, true);
            for (var phase : GateState.values())
            {
                var state = gate(axis).setValue(ModularGateBlock.STATE, phase).setValue(ModularGateBlock.WATERLOGGED,
                        true);
                var restored = NbtUtils.readBlockState(level.registryAccess().lookupOrThrow(Registries.BLOCK),
                        NbtUtils.writeBlockState(state));
                helper.assertTrue(restored == state, "Axis, gate state or waterlogging did not survive serialization");
                if (phase == GateState.CLOSED)
                {
                    helper.assertTrue(
                            !Shapes.joinIsNotEmpty(state.getCollisionShape(level, pos),
                                    bars.getCollisionShape(level, pos), BooleanOp.NOT_SAME),
                            "Closed gate collision does not match a straight row of iron bars");
                }
                else
                {
                    helper.assertTrue(state.getCollisionShape(level, pos).isEmpty(), "Open gate has collision");
                }
                if (phase == GateState.OPEN_TOP)
                {
                    helper.assertTrue(
                            state.getShape(level, pos).bounds().minY == .5
                                    && state.getShape(level, pos).bounds().maxY == 1,
                            "Open-top selection is not the upper half");
                }
                helper.assertTrue(state.rotate(Rotation.CLOCKWISE_90).getValue(ModularGateBlock.AXIS) != axis,
                        "Rotation did not turn the gate plane");
                var drops = Block.getDrops(state, level, pos, null, null, new ItemStack(Items.IRON_PICKAXE));
                helper.assertTrue(drops.size() == 1 && drops.getFirst().is(ModBlocks.IRON_GATE.get().asItem()),
                        "Gate state changed its drops");
            }
        }
        var bars = new ItemStack(Items.IRON_BARS);
        var input = CraftingInput.of(3, 3,
                List.of(bars, bars, bars, bars, new ItemStack(Items.REDSTONE_TORCH), bars, bars, bars, bars));
        var crafted = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level).orElseThrow().value()
                .assemble(input, level.registryAccess());
        helper.assertTrue(crafted.is(ModBlocks.IRON_GATE.get().asItem()) && crafted.getCount() == 8,
                "Gate recipe is incorrect");
        helper.succeed();
    }
}
