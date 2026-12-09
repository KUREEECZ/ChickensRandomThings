package com.chicken.randomthings;

import com.chicken.randomthings.gate.GateController;
import com.chicken.randomthings.gate.GateOpening;
import com.chicken.randomthings.gate.GatePartBlockEntity;
import com.chicken.randomthings.gate.GateState;
import com.chicken.randomthings.gate.GateSwing;
import com.chicken.randomthings.gate.ModularGateBlock;
import com.chicken.randomthings.registry.ModBlocks;
import com.chicken.randomthings.registry.ModItems;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(ChickensRandomThings.MOD_ID)
@PrefixGameTestTemplate(false)
public final class GateToolGameTests
{

    private static List<BlockPos> build(GameTestHelper h, Direction.Axis axis, int width, GateOpening mode,
            boolean high)
    {
        var cells = new ArrayList<BlockPos>();
        for (int s = 0; s < width; s++)
        {
            for (int y = 1; y <= 2; y++)
            {
                var local = axis == Direction.Axis.X ? new BlockPos(2 + s, y, 3) : new BlockPos(3, y, 2 + s);
                h.setBlock(local, ModBlocks.IRON_GATE.get().defaultBlockState().setValue(ModularGateBlock.AXIS, axis)
                        .setValue(ModularGateBlock.OPENING, mode).setValue(ModularGateBlock.HIGH_HINGE, high));
                cells.add(h.absolutePos(local));
            }
        }
        return cells;
    }

    private static ServerPlayer player(GameTestHelper h, BlockPos origin, Direction.Axis axis, boolean opposite)
    {
        var p = EnchantmentGameTests.player(h);
        p.setPos(origin.getX() + .5 + (axis == Direction.Axis.Z ? opposite ? 3 : -3 : 0), origin.getY(),
                origin.getZ() + .5 + (axis == Direction.Axis.X ? opposite ? 3 : -3 : 0));
        return p;
    }

    private static void clear(GameTestHelper h, List<BlockPos> cells)
    {
        cells.forEach(pos -> h.getLevel().setBlock(pos, Blocks.AIR.defaultBlockState(), 3));
    }

    private static void restored(GameTestHelper h, Map<BlockPos, BlockState> snapshot)
    {
        snapshot.forEach((pos, state) -> h.assertTrue(h.getLevel().getBlockState(pos) == state,
                "Closing did not restore " + pos));
    }

    @GameTest(template = "empty")
    public static void singleDoorsUseBothHingesAndPushAwayOnBothAxes(GameTestHelper h)
    {
        for (var axis : new Direction.Axis[] { Direction.Axis.X, Direction.Axis.Z })
        {
            for (boolean high : new boolean[] { false, true })
            {
                for (boolean opposite : new boolean[] { false, true })
                {
                    var cells = build(h, axis, 3, GateOpening.DOOR, high);
                    var origin = cells.getFirst();
                    var p = player(h, origin, axis, opposite);
                    h.assertTrue(GateController.toggle(h.getLevel(), origin, p), "Single door failed to open");
                    var master = GateSwing.anchor(h.getLevel(), origin);
                    h.assertTrue(master != null, "Opened door has no saved anchor");
                    double plane = (axis == Direction.Axis.X ? origin.getZ() : origin.getX()) + .5;
                    double expectedHinge = (axis == Direction.Axis.X ? origin.getX() : origin.getZ())
                            + (high ? 2.9375 : .0625);
                    double area = 0;
                    for (var pos : master.restore.keySet())
                    {
                        var part = (GatePartBlockEntity) h.getLevel().getBlockEntity(pos);
                        for (var panel : part.panels)
                        {
                            var box = panel.box().move(pos);
                            double transverse = axis == Direction.Axis.X ? box.getCenter().x : box.getCenter().z;
                            h.assertTrue(Math.abs(transverse - expectedHinge) < 1E-6,
                                    "Panel did not turn about requested hinge");
                            double lo = axis == Direction.Axis.X ? box.minZ : box.minX;
                            double hi = axis == Direction.Axis.X ? box.maxZ : box.maxX;
                            // The inset hinge leaves at most 1/16 of a block on the near side.
                            h.assertTrue(opposite ? hi <= plane + .0625 + 1E-6 : lo >= plane - .0625 - 1E-6,
                                    "Door opened toward the player");
                            area += (axis == Direction.Axis.X ? box.getZsize() : box.getXsize()) * box.getYsize();
                        }
                    }
                    h.assertTrue(Math.abs(area - 6) < 1E-6, "Turning lost or duplicated panel area");
                    var snapshot = Map.copyOf(master.restore);
                    var visible = master.restore.keySet().stream()
                            .filter(pos -> !((GatePartBlockEntity) h.getLevel().getBlockEntity(pos)).panels.isEmpty())
                            .findFirst().orElseThrow();
                    h.assertTrue(GateSwing.close(h.getLevel(), visible, p), "Clicking turned panel did not close gate");
                    restored(h, snapshot);
                    clear(h, cells);
                }
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void doubleDoorsSplitOddAndEvenWidthsIntoEqualLeavesWithoutLostTexture(GameTestHelper h)
    {
        for (var axis : new Direction.Axis[] { Direction.Axis.X, Direction.Axis.Z })
        {
            for (int width : new int[] { 1, 3, 4, 5 })
            {
                var cells = build(h, axis, width, GateOpening.DOUBLE_DOOR, false);
                var origin = cells.getFirst();
                var p = player(h, origin, axis, false);
                h.assertTrue(GateController.toggle(h.getLevel(), origin, p), "Double door failed to open");
                var master = GateSwing.anchor(h.getLevel(), origin);
                double lowArea = 0;
                double highArea = 0;
                double mid = (axis == Direction.Axis.X ? origin.getX() : origin.getZ()) + width / 2.0;
                for (var pos : master.restore.keySet())
                {
                    for (var panel : ((GatePartBlockEntity) h.getLevel().getBlockEntity(pos)).panels)
                    {
                        var box = panel.box().move(pos);
                        double area = (panel.alongX() ? box.getXsize() : box.getZsize()) * box.getYsize();
                        if ((axis == Direction.Axis.X ? box.getCenter().x : box.getCenter().z) < mid)
                        {
                            lowArea += area;
                        }
                        else
                        {
                            highArea += area;
                        }
                        h.assertTrue(
                                Math.abs(Math.abs(panel.u1() - panel.u0()) / 16
                                        - (panel.alongX() ? box.getXsize() : box.getZsize())) < 1E-6,
                                "Clipping stretched the bars texture");
                        h.assertTrue(box.minX >= pos.getX() && box.maxX <= pos.getX() + 1 && box.minZ >= pos.getZ()
                                && box.maxZ <= pos.getZ() + 1, "Collision escaped owning cell");
                    }
                }
                h.assertTrue(Math.abs(lowArea - width) < 1E-6 && Math.abs(highArea - width) < 1E-6,
                        "Double-door leaves are unequal");
                var saved = Map.copyOf(master.restore);
                h.assertTrue(GateSwing.close(h.getLevel(), origin, p), "Invisible original section cannot close door");
                restored(h, saved);
                clear(h, cells);
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void blockedDestinationsAndEntitiesRefuseBeforeChangingAnySection(GameTestHelper h)
    {
        var cells = build(h, Direction.Axis.X, 3, GateOpening.DOOR, false);
        var origin = cells.getFirst();
        var p = player(h, origin, Direction.Axis.X, false);
        var layout = GateSwing.layout(cells, Direction.Axis.X, GateOpening.DOOR, false, 1);
        var blocked = layout.keySet().stream().filter(pos -> !cells.contains(pos)).findFirst().orElseThrow();
        h.getLevel().setBlock(blocked, Blocks.DIAMOND_BLOCK.defaultBlockState(), 3);
        h.assertTrue(!GateController.toggle(h.getLevel(), origin, p), "Door overwrote obstruction");
        for (var pos : cells)
        {
            h.assertTrue(h.getLevel().getBlockState(pos).is(ModBlocks.IRON_GATE.get()), "Door changed partially");
        }
        h.assertTrue(h.getLevel().getBlockState(blocked).is(Blocks.DIAMOND_BLOCK), "Obstruction destroyed");
        h.getLevel().setBlock(blocked, Blocks.AIR.defaultBlockState(), 3);
        var entity = h.spawn(EntityType.ARMOR_STAND, h.relativePos(blocked));
        entity.setPos(blocked.getX() + .0625, blocked.getY(), blocked.getZ() + .5);
        h.assertTrue(!GateController.toggle(h.getLevel(), origin, p), "Door opened through an entity");
        entity.discard();
        h.assertTrue(GateController.toggle(h.getLevel(), origin, p), "Clearing obstruction did not allow opening");
        var part = (GatePartBlockEntity) h.getLevel().getBlockEntity(origin);
        h.assertTrue(!part.getBlockState().onDestroyedByPlayer(h.getLevel(), origin, p, false,
                part.getBlockState().getFluidState()), "Open gate was mined and duplicated");
        h.assertTrue(GateSwing.close(h.getLevel(), origin, p), "Blocked test gate could not close");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void openGateEntitiesRoundTripAndRestoreWaterloggedOriginals(GameTestHelper h)
    {
        var cells = build(h, Direction.Axis.X, 3, GateOpening.DOUBLE_DOOR, false);
        var origin = cells.getFirst();
        var p = player(h, origin, Direction.Axis.X, false);
        h.getLevel().setBlock(origin, h.getLevel().getBlockState(origin).setValue(ModularGateBlock.WATERLOGGED, true),
                3);
        h.assertTrue(GateController.toggle(h.getLevel(), origin, p), "Saved test gate failed to open");
        var master = GateSwing.anchor(h.getLevel(), origin);
        var saved = Map.copyOf(master.restore);
        for (var pos : saved.keySet())
        {
            var old = (GatePartBlockEntity) h.getLevel().getBlockEntity(pos);
            var tag = old.saveWithFullMetadata(h.getLevel().registryAccess());
            var fresh = (GatePartBlockEntity) BlockEntity.loadStatic(pos, old.getBlockState(), tag,
                    h.getLevel().registryAccess());
            h.assertTrue(
                    fresh != null && fresh.anchor.equals(old.anchor) && fresh.session.equals(old.session)
                            && fresh.panels.equals(old.panels) && fresh.restore.equals(old.restore),
                    "Open gate data did not survive reload");
            h.getLevel().setBlockEntity(fresh);
        }
        h.assertTrue(GateSwing.close(h.getLevel(), origin, p), "Reloaded gate could not close");
        restored(h, saved);
        h.assertTrue(h.getLevel().getBlockState(origin).getValue(ModularGateBlock.WATERLOGGED), "Waterlogging lost");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void toolConfiguresWholeGateClosesOpenGatesAndRejectsRemoteOrToollessEdits(GameTestHelper h)
    {
        var cells = build(h, Direction.Axis.X, 3, GateOpening.UP, false);
        var origin = cells.getFirst();
        var p = player(h, origin, Direction.Axis.X, false);
        h.assertTrue(!GateController.configure(h.getLevel(), origin, p, GateOpening.DOOR, true),
                "Settings accepted without tool");
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.GATE_TOOL.get()));
        h.assertTrue(GateController.configure(h.getLevel(), origin, p, GateOpening.DOOR, true),
                "Gate tool settings rejected");
        for (var pos : cells)
        {
            h.assertTrue(
                    h.getLevel().getBlockState(pos).getValue(ModularGateBlock.OPENING) == GateOpening.DOOR
                            && h.getLevel().getBlockState(pos).getValue(ModularGateBlock.HIGH_HINGE),
                    "Settings did not reach whole gate");
        }
        var hit = new BlockHitResult(Vec3.atCenterOf(origin), Direction.NORTH, origin, false);
        p.gameMode.useItemOn(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
        h.assertTrue(h.getLevel().getBlockState(origin).getValue(ModularGateBlock.STATE) == GateState.CLOSED,
                "Using tool toggled gate instead of opening settings");
        h.assertTrue(GateController.toggle(h.getLevel(), origin, p), "Configured gate did not open");
        h.assertTrue(GateController.configure(h.getLevel(), origin, p, GateOpening.DOUBLE_DOOR, true),
                "Cannot configure open gate");
        for (var pos : cells)
        {
            h.assertTrue(
                    h.getLevel().getBlockState(pos).getValue(ModularGateBlock.OPENING) == GateOpening.DOUBLE_DOOR
                            && !h.getLevel().getBlockState(pos).getValue(ModularGateBlock.HIGH_HINGE),
                    "Double door kept hinge selector");
        }
        p.setPos(origin.getX() + 40, origin.getY(), origin.getZ());
        h.assertTrue(!GateController.configure(h.getLevel(), origin, p, GateOpening.UP, false),
                "Remote settings accepted");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void hingeRotationAndToolCraftingFollowVanillaCoordinates(GameTestHelper h)
    {
        var x = ModBlocks.IRON_GATE.get().defaultBlockState().setValue(ModularGateBlock.OPENING, GateOpening.DOOR);
        var z = x.rotate(Rotation.CLOCKWISE_90);
        var east = z.rotate(Rotation.CLOCKWISE_90);
        h.assertTrue(z.getValue(ModularGateBlock.AXIS) == Direction.Axis.Z && !z.getValue(ModularGateBlock.HIGH_HINGE)
                && east.getValue(ModularGateBlock.AXIS) == Direction.Axis.X
                && east.getValue(ModularGateBlock.HIGH_HINGE), "Hinge did not rotate West to North to East");
        h.assertTrue(x.mirror(Mirror.FRONT_BACK).getValue(ModularGateBlock.HIGH_HINGE), "Mirror did not swap hinge");
        var input = CraftingInput.of(3, 1,
                List.of(new ItemStack(Items.STICK), new ItemStack(Items.REDSTONE), new ItemStack(Items.IRON_INGOT)));
        var result = h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, h.getLevel())
                .orElseThrow().value().assemble(input, h.getLevel().registryAccess());
        h.assertTrue(result.is(ModItems.GATE_TOOL.get()) && result.getCount() == 1, "Tool recipe missing");
        h.succeed();
    }
}
