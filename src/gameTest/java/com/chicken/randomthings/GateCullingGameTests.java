package com.chicken.randomthings;

import com.chicken.randomthings.gate.GateGeometry;
import com.chicken.randomthings.gate.GateOpening;
import com.chicken.randomthings.gate.GatePanel;
import com.chicken.randomthings.gate.GatePanelMesh;
import com.chicken.randomthings.gate.GatePartBlockEntity;
import com.chicken.randomthings.gate.GateState;
import com.chicken.randomthings.gate.GateSwing;
import com.chicken.randomthings.gate.ModularGateBlock;
import com.chicken.randomthings.registry.ModBlocks;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(ChickensRandomThings.MOD_ID)
@PrefixGameTestTemplate(false)
public final class GateCullingGameTests
{

    private static GatePanel panel(double x0, double x1)
    {
        return new GatePanel(new AABB(x0, 0, .4375, x1, 1, .5625), true, (float) x0 * 16, (float) x1 * 16);
    }

    private static GatePartBlockEntity part(GameTestHelper h, BlockPos local, List<GatePanel> panels)
    {
        h.setBlock(local, ModBlocks.GATE_PART.get());
        var part = (GatePartBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(local));
        part.panels = panels;
        part.rebuildShape();
        return part;
    }

    @GameTest(template = "empty")
    public static void ironHasThreeSolidBarsAndWoodRetainsEdgesBetweenThem(GameTestHelper h)
    {
        var full = new AABB(0, 0, .4375, 1, 1, .5625);
        var iron = new GatePanel(full, true, 0, 16, ModBlocks.IRON_GATE.get().texture(), 0, 16);
        var bars = GateGeometry.renderPanels(List.of(iron));
        h.assertTrue(bars.size() == 3 && bars.stream().noneMatch(p -> p.box().contains(.35, .5, .5)),
                "Iron is still a textured sheet without real gaps");
        h.assertTrue(Math.abs(volume(bars) - .046875) < 1E-8, "Iron bars have incorrect physical thickness");
        var local = new BlockPos(2, 2, 2);
        var wood = new GatePanel(full, true, 0, 16, ModBlocks.WOODEN_GATE.get().texture(), 0, 16);
        var center = part(h, local, List.of(wood));
        part(h, local.east(), List.of(iron));
        part(h, local.above(), List.of(iron));
        var faces = GatePanelMesh.faces(center);
        h.assertTrue(faces.stream().anyMatch(f -> f.side() == Direction.EAST),
                "Wood's edge was removed beside gaps in iron");
        double top = faces.stream().filter(f -> f.side() == Direction.UP)
                .mapToDouble(f -> f.bounds().getXsize() * f.bounds().getZsize()).sum();
        h.assertTrue(Math.abs(top - .078125) < 1E-8, "Wood surface between iron bars was erased");
        h.assertTrue(GatePanelMesh.faces(center) == faces, "Static cuboid mesh was rebuilt unnecessarily");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void cuboidVolumeSurvivesBothAxesHingesAndOddWidthSplits(GameTestHelper h)
    {
        for (var axis : new Direction.Axis[] { Direction.Axis.X, Direction.Axis.Z })
        {
            for (var mode : List.of(GateOpening.DOOR, GateOpening.DOUBLE_DOOR))
            {
                for (boolean high : new boolean[] { false, true })
                {
                    for (int away : new int[] { -1, 1 })
                    {
                        var cells = new ArrayList<BlockPos>();
                        for (int i = 0; i < 3; i++)
                        {
                            cells.add(axis == Direction.Axis.X ? new BlockPos(2 + i, 1, 2) : new BlockPos(2, 1, 2 + i));
                        }
                        var state = ModBlocks.IRON_GATE.get().defaultBlockState().setValue(ModularGateBlock.BOTTOM,
                                false);
                        var logical = GateSwing.layout(cells, axis, mode, high, away, unused -> state);
                        double volume = logical.values().stream().mapToDouble(p -> volume(GateGeometry.renderPanels(p)))
                                .sum();
                        h.assertTrue(Math.abs(volume - 3 * .046875) < 1E-8,
                                "Rotation or double-door split lost cuboid geometry");
                    }
                }
            }
        }
        h.succeed();
    }

    private static double volume(List<GatePanel> panels)
    {
        return panels.stream().mapToDouble(p -> p.box().getXsize() * p.box().getYsize() * p.box().getZsize()).sum();
    }

    @GameTest(template = "empty")
    public static void closedMixedGatesCullOnlyTouchingAlignedVisibleSections(GameTestHelper h)
    {
        var pos = new BlockPos(3, 2, 3);
        var absolute = h.absolutePos(pos);
        var level = h.getLevel();
        var iron = ModBlocks.IRON_GATE.get().defaultBlockState();
        var wood = ModBlocks.WOODEN_GATE.get().defaultBlockState();
        h.setBlock(pos, iron);
        h.setBlock(pos.east(), wood);
        iron = h.getBlockState(pos);
        h.assertTrue(!Block.shouldRenderFace(iron, level, absolute, Direction.EAST, absolute.east()),
                "Mixed touching end faces remain visible");
        h.assertTrue(
                Block.shouldRenderFace(h.getBlockState(pos.east()), level, absolute.east(), Direction.WEST, absolute),
                "Wood edge beside openings between iron bars was erased");
        h.setBlock(pos.east(), wood.setValue(ModularGateBlock.AXIS, Direction.Axis.Z));
        h.assertTrue(Block.shouldRenderFace(iron, level, absolute, Direction.EAST, absolute.east()),
                "Perpendicular section erased an exposed edge");
        h.setBlock(pos.east(), wood.setValue(ModularGateBlock.STATE, GateState.OPEN));
        h.assertTrue(Block.shouldRenderFace(iron, level, absolute, Direction.EAST, absolute.east()),
                "Invisible section erased an exposed edge");
        h.setBlock(pos.east(), wood.setValue(ModularGateBlock.STATE, GateState.OPEN_TOP));
        h.assertTrue(Block.shouldRenderFace(iron, level, absolute, Direction.EAST, absolute.east()),
                "Half-height neighbor erased a full exposed edge");
        h.setBlock(pos, iron.setValue(ModularGateBlock.STATE, GateState.OPEN_TOP));
        h.assertTrue(!Block.shouldRenderFace(h.getBlockState(pos), level, absolute, Direction.EAST, absolute.east()),
                "Adjacent top caps retain shared faces");
        h.setBlock(pos.above(), wood.setValue(ModularGateBlock.STATE, GateState.OPEN_TOP));
        h.assertTrue(Block.shouldRenderFace(h.getBlockState(pos), level, absolute, Direction.UP, absolute.above()),
                "A vertical half-block gap was culled");
        h.setBlock(pos.above(), wood);
        h.assertTrue(!Block.shouldRenderFace(h.getBlockState(pos), level, absolute, Direction.UP, absolute.above()),
                "Touching vertical caps remain visible");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void openPanelsCullInternalCutsAdjacentRowsAndFloorAndRefreshAfterEdits(GameTestHelper h)
    {
        var local = new BlockPos(2, 2, 2);
        var center = part(h, local, List.of(panel(0, .5), panel(.5, 1)));
        part(h, local.east(), List.of(panel(0, 1)));
        part(h, local.above(), List.of(panel(0, 1)));
        h.setBlock(local.below(), Blocks.STONE);
        var faces = GatePanelMesh.faces(center);
        h.assertTrue(faces.size() == 5, "Unexpected number of exterior faces: " + faces.size());
        h.assertTrue(
                faces.stream()
                        .noneMatch(f -> f.side() == Direction.DOWN || f.side() == Direction.UP
                                || f.side() == Direction.EAST || (f.side() == Direction.WEST && f.bounds().minX == .5)),
                "Internal or floor-contact face still drawn");
        h.assertTrue(GatePanelMesh.faces(center) == faces, "Static panel mesh rebuilt without changes");
        h.setBlock(local.below(), Blocks.AIR);
        var exposed = GatePanelMesh.faces(center);
        h.assertTrue(exposed != faces && exposed.stream().filter(f -> f.side() == Direction.DOWN).count() == 2,
                "Removing floor did not restore exposed bottom faces");
        h.setBlock(local.east(), Blocks.AIR);
        h.assertTrue(GatePanelMesh.faces(center).stream().anyMatch(f -> f.side() == Direction.EAST),
                "Removing neighbor did not restore exposed end cap");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void partialContactsClipOnlyCoveredAreasAndLeaveFloatingBottomsVisible(GameTestHelper h)
    {
        var local = new BlockPos(2, 2, 2);
        var center = part(h, local, List.of(panel(0, 1)));
        part(h, local.above(), List.of(panel(0, .25), panel(.75, 1)));
        h.setBlock(local.below(),
                Blocks.STONE_SLAB.defaultBlockState().setValue(BlockStateProperties.SLAB_TYPE, SlabType.BOTTOM));
        var faces = GatePanelMesh.faces(center);
        double topArea = 0;
        for (var face : faces)
        {
            if (face.side() == Direction.UP)
            {
                topArea += face.bounds().getXsize() * face.bounds().getZsize();
            }
        }
        h.assertTrue(Math.abs(topArea - .0625) < 1E-7,
                "Partial contact removed exposed top or retained overlapping geometry");
        h.assertTrue(faces.stream().anyMatch(f -> f.side() == Direction.DOWN),
                "Bottom was culled across an air gap above a bottom slab");
        h.setBlock(local.below(),
                Blocks.STONE_SLAB.defaultBlockState().setValue(BlockStateProperties.SLAB_TYPE, SlabType.TOP));
        h.assertTrue(GatePanelMesh.faces(center).stream().noneMatch(f -> f.side() == Direction.DOWN),
                "Top slab contact still draws a coplanar bottom face");
        h.succeed();
    }
}
