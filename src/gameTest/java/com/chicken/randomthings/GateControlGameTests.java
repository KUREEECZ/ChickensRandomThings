package com.chicken.randomthings;

import com.chicken.randomthings.gate.GateBlockEntity;
import com.chicken.randomthings.gate.GateController;
import com.chicken.randomthings.gate.GateOpening;
import com.chicken.randomthings.gate.GatePartBlockEntity;
import com.chicken.randomthings.gate.GateState;
import com.chicken.randomthings.gate.GateSwing;
import com.chicken.randomthings.gate.ModularGateBlock;
import com.chicken.randomthings.registry.ModItems;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(ChickensRandomThings.MOD_ID)
@PrefixGameTestTemplate(false)
public final class GateControlGameTests
{

    private static List<BlockPos> build(GameTestHelper h, GateOpening mode)
    {
        var cells = new ArrayList<BlockPos>();
        for (int x = 2; x <= 4; x++)
        {
            for (int y = 1; y <= 4; y++)
            {
                var local = new BlockPos(x, y, 3);
                h.setBlock(local,
                        GateStyleGameTests.style(x + y).defaultBlockState().setValue(ModularGateBlock.OPENING, mode));
                cells.add(h.absolutePos(local));
            }
        }
        return cells;
    }

    private static ServerPlayer player(GameTestHelper h, BlockPos origin)
    {
        var p = EnchantmentGameTests.player(h);
        p.setPos(origin.getX() + .5, origin.getY(), origin.getZ() - 2);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.GATE_TOOL.get()));
        return p;
    }

    private static void closed(GameTestHelper h, List<BlockPos> cells, boolean power)
    {
        for (var pos : cells)
        {
            var state = h.getLevel().getBlockState(pos);
            h.assertTrue(state.getBlock() instanceof ModularGateBlock
                    && state.getValue(ModularGateBlock.STATE) == GateState.CLOSED
                    && state.getValue(ModularGateBlock.POWERED) == power, "Wrong closed/power state at " + pos);
        }
    }

    private static void visual(GameTestHelper h, List<BlockPos> cells, int rows, boolean power)
    {
        int bottom = cells.stream().mapToInt(BlockPos::getY).min().orElseThrow();
        int top = cells.stream().mapToInt(BlockPos::getY).max().orElseThrow();
        int cap = rows == 0 ? top : Math.min(top, bottom + rows - 1);
        for (var pos : cells)
        {
            var state = h.getLevel().getBlockState(pos);
            var expected = pos.getY() > cap ? GateState.OPEN_PANEL
                    : pos.getY() == cap ? GateState.OPEN_TOP : GateState.OPEN;
            h.assertTrue(state.getValue(ModularGateBlock.STATE) == expected
                    && state.getValue(ModularGateBlock.POWERED) == power, "Wrong visual-height or power state");
            h.assertTrue(state.getCollisionShape(h.getLevel(), pos).isEmpty(),
                    "Retained-looking rows still block movement");
        }
    }

    @GameTest(template = "empty")
    public static void visualHeightIsOnlyVisualAndCanCloseFromRetainedUpperRows(GameTestHelper h)
    {
        var cells = build(h, GateOpening.UP);
        var origin = cells.getFirst();
        var p = player(h, origin);
        for (int height : new int[] { 1, 2, 0, 4096 })
        {
            h.assertTrue(GateController.configure(h.getLevel(), origin, p, GateOpening.UP, false, height),
                    "Visual height rejected");
            GateController.toggle(h.getLevel(), origin, p);
            visual(h, cells, height, false);
            GateController.toggle(h.getLevel(), cells.getLast(), p);
            closed(h, cells, false);
        }
        h.assertTrue(
                !GateController.configure(h.getLevel(), origin, p, GateOpening.UP, false, -1)
                        && !GateController.configure(h.getLevel(), origin, p, GateOpening.UP, false, 4097),
                "Invalid visual height accepted");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void savedVisualHeightSurvivesHingedModesAndOrdinaryBlockEntityReload(GameTestHelper h)
    {
        var cells = build(h, GateOpening.UP);
        var origin = cells.getFirst();
        var p = player(h, origin);
        GateController.configure(h.getLevel(), origin, p, GateOpening.DOUBLE_DOOR, false, 2);
        GateController.toggle(h.getLevel(), origin, p);
        var master = GateSwing.anchor(h.getLevel(), origin);
        h.assertTrue(master.visualHeight == 2, "Hinged snapshot lost visual height");
        var saved = master.saveWithFullMetadata(h.getLevel().registryAccess());
        var restored = (GatePartBlockEntity) BlockEntity.loadStatic(origin, master.getBlockState(), saved,
                h.getLevel().registryAccess());
        h.assertTrue(restored.visualHeight == 2, "Saved open gate lost visual height");
        h.getLevel().setBlockEntity(restored);
        GateSwing.close(h.getLevel(), origin, p);
        for (var pos : cells)
        {
            var data = GateBlockEntity.at(h.getLevel(), pos);
            var copy = (GateBlockEntity) BlockEntity.loadStatic(pos, data.getBlockState(),
                    data.saveWithFullMetadata(h.getLevel().registryAccess()), h.getLevel().registryAccess());
            h.assertTrue(copy.visualHeight() == 2 && copy.swingAway() == data.swingAway(),
                    "Ordinary section settings did not survive saving");
            h.getLevel().setBlockEntity(copy);
        }
        GateController.configure(h.getLevel(), origin, p, GateOpening.UP, false);
        GateController.toggle(h.getLevel(), origin, p);
        visual(h, cells, 2, false);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void redstoneOpensEntireGateAndManualOverridePersistsUntilAnEdge(GameTestHelper h)
    {
        var cells = build(h, GateOpening.UP);
        var origin = cells.getFirst();
        var p = player(h, origin);
        var source = h.absolutePos(new BlockPos(5, 1, 3));
        GateController.configure(h.getLevel(), origin, p, GateOpening.UP, false, 2);
        h.getLevel().setBlock(source, Blocks.REDSTONE_BLOCK.defaultBlockState(), 3);
        h.runAfterDelay(3, () ->
        {
            visual(h, cells, 2, true);
            GateController.toggle(h.getLevel(), cells.getLast(), p);
            h.runAfterDelay(3, () ->
            {
                closed(h, cells, true);
                h.getLevel().setBlock(source, Blocks.AIR.defaultBlockState(), 3);
                h.runAfterDelay(3, () ->
                {
                    closed(h, cells, false);
                    h.getLevel().setBlock(source, Blocks.REDSTONE_BLOCK.defaultBlockState(), 3);
                    h.runAfterDelay(3, () ->
                    {
                        visual(h, cells, 2, true);
                        h.getLevel().setBlock(source, Blocks.AIR.defaultBlockState(), 3);
                        h.runAfterDelay(3, () ->
                        {
                            closed(h, cells, false);
                            h.succeed();
                        });
                    });
                });
            });
        });
    }

    @GameTest(template = "empty")
    public static void unpoweredManualOpeningStaysOpenAfterUnrelatedUpdates(GameTestHelper h)
    {
        var cells = build(h, GateOpening.UP);
        var origin = cells.getFirst();
        var p = player(h, origin);
        GateController.toggle(h.getLevel(), origin, p);
        h.setBlock(new BlockPos(5, 1, 3), Blocks.STONE);
        h.runAfterDelay(4, () ->
        {
            visual(h, cells, 0, false);
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void hingedRedstoneUsesOriginalFootprintAndRestoresLastManualSwingDirection(GameTestHelper h)
    {
        var cells = build(h, GateOpening.DOOR);
        var origin = cells.getFirst();
        var p = player(h, origin);
        p.setPos(origin.getX() + .5, origin.getY(), origin.getZ() + 3);
        GateController.toggle(h.getLevel(), origin, p);
        var initial = GateSwing.anchor(h.getLevel(), origin);
        h.assertTrue(initial.swingAway == -1, "Manual swing direction was not stored");
        GateSwing.close(h.getLevel(), origin, p);
        var source = h.absolutePos(new BlockPos(5, 1, 3));
        h.getLevel().setBlock(source, Blocks.REDSTONE_BLOCK.defaultBlockState(), 3);
        h.runAfterDelay(3, () ->
        {
            var master = GateSwing.anchor(h.getLevel(), origin);
            h.assertTrue(master != null && master.swingAway == -1, "Redstone did not reuse last pushed direction");
            GateSwing.close(h.getLevel(), origin, p);
            h.runAfterDelay(3, () ->
            {
                closed(h, cells, true);
                h.getLevel().setBlock(source, Blocks.AIR.defaultBlockState(), 3);
                h.runAfterDelay(3, () ->
                {
                    h.getLevel().setBlock(source, Blocks.REDSTONE_BLOCK.defaultBlockState(), 3);
                    h.runAfterDelay(3, () ->
                    {
                        h.assertTrue(GateSwing.anchor(h.getLevel(), origin) != null,
                                "Hinged gate failed to open on second rising edge");
                        h.getLevel().setBlock(source, Blocks.AIR.defaultBlockState(), 3);
                        h.runAfterDelay(3, () ->
                        {
                            closed(h, cells, false);
                            h.succeed();
                        });
                    });
                });
            });
        });
    }

    @GameTest(template = "empty")
    public static void blockedRedstoneOpeningLeavesAllOriginalSectionsUntouched(GameTestHelper h)
    {
        var cells = build(h, GateOpening.DOUBLE_DOOR);
        var origin = cells.getFirst();
        var layout = GateSwing.layout(cells, Direction.Axis.X, GateOpening.DOUBLE_DOOR, false, 1);
        var obstacle = layout.keySet().stream().filter(p -> !cells.contains(p)).findFirst().orElseThrow();
        h.getLevel().setBlock(obstacle, Blocks.DIAMOND_BLOCK.defaultBlockState(), 3);
        h.setBlock(new BlockPos(5, 1, 3), Blocks.REDSTONE_BLOCK);
        h.runAfterDelay(4, () ->
        {
            closed(h, cells, true);
            h.assertTrue(h.getLevel().getBlockState(obstacle).is(Blocks.DIAMOND_BLOCK),
                    "Redstone overwrote an obstruction");
            h.succeed();
        });
    }
}
