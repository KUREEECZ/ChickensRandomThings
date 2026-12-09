package com.chicken.randomthings.gate;

import java.util.ArrayList;
import java.util.List;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Visible surfaces of open panels. Clipped interfaces and terrain contacts
 * never draw twice.
 */
public final class GatePanelMesh
{

    public record Face(GatePanel panel, Direction side, AABB bounds)
    {
    }

    private record Rect(double a0, double b0, double a1, double b1)
    {
    }

    private static final double EPS = 1E-7;
    private static final Direction[] SIDES = Direction.values();
    private static final WeakHashMap<GatePartBlockEntity, Cached> CACHE = new WeakHashMap<>();

    private GatePanelMesh()
    {
    }

    /**
     * Rebuild only when the panels or adjacent cells change, not each frame.
     */
    public static List<Face> faces(GatePartBlockEntity part)
    {
        if (part.getLevel() == null || part.panels.isEmpty())
        {
            return List.of();
        }
        var cached = CACHE.computeIfAbsent(part, unused -> new Cached(part.getBlockPos()));
        boolean dirty = cached.own != part.panels;
        for (int i = 0; i < SIDES.length; i++)
        {
            var pos = cached.positions[i];
            var level = part.getLevel();
            var state = level.hasChunkAt(pos) ? level.getBlockState(pos) : Blocks.AIR.defaultBlockState();
            List<GatePanel> panels = state.getBlock() instanceof GatePartBlock
                    && level.getBlockEntity(pos) instanceof GatePartBlockEntity other ? other.panels : List.of();
            dirty |= state != cached.states[i] || panels != cached.neighbors.get(i);
            cached.states[i] = state;
            cached.neighbors.set(i, panels);
        }
        if (dirty)
        {
            cached.own = part.panels;
            cached.geometry = GateGeometry.renderPanels(part.panels);
            for (int i = 0; i < SIDES.length; i++)
            {
                cached.neighborGeometry.set(i, GateGeometry.renderPanels(cached.neighbors.get(i)));
            }
            cached.faces = build(part, cached);
        }
        return cached.faces;
    }

    private static final class Cached
    {

        final BlockPos[] positions = new BlockPos[SIDES.length];
        final BlockState[] states = new BlockState[SIDES.length];
        final List<List<GatePanel>> neighbors = new ArrayList<>();
        final List<List<GatePanel>> neighborGeometry = new ArrayList<>();
        List<GatePanel> geometry = List.of();
        List<GatePanel> own;
        List<Face> faces = List.of();

        Cached(BlockPos origin)
        {
            for (int i = 0; i < SIDES.length; i++)
            {
                positions[i] = origin.relative(SIDES[i]);
                neighbors.add(List.of());
                neighborGeometry.add(List.of());
            }
        }
    }

    private static List<Face> build(GatePartBlockEntity part, Cached cached)
    {
        var result = new ArrayList<Face>();
        for (var panel : cached.geometry)
        {
            for (var side : SIDES)
            {
                var axis = side.getAxis();
                double plane = edge(panel.box(), side);
                var visible = new ArrayList<Rect>();
                visible.add(project(panel.box(), axis));
                for (var other : cached.geometry)
                {
                    if (other != panel)
                    {
                        subtract(visible, other.box(), side, plane);
                    }
                }
                if (Math.abs(plane - (side.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 1 : 0)) < EPS)
                {
                    int index = side.ordinal();
                    for (var other : cached.neighborGeometry.get(index))
                    {
                        subtract(visible, other.box().move(side.getStepX(), side.getStepY(), side.getStepZ()), side,
                                plane);
                    }
                    var state = cached.states[index];
                    if (state.canOcclude())
                    {
                        for (var box : state.getOcclusionShape(part.getLevel(), cached.positions[index]).toAabbs())
                        {
                            subtract(visible, box.move(side.getStepX(), side.getStepY(), side.getStepZ()), side, plane);
                        }
                    }
                }
                for (var rect : visible)
                {
                    result.add(new Face(panel, side, unproject(rect, axis, plane)));
                }
            }
        }
        return List.copyOf(result);
    }

    private static double edge(AABB box, Direction side)
    {
        return side.getAxisDirection() == Direction.AxisDirection.POSITIVE ? box.max(side.getAxis())
                : box.min(side.getAxis());
    }

    private static Rect project(AABB box, Direction.Axis normal)
    {
        return switch (normal)
        {
            case X -> new Rect(box.minZ, box.minY, box.maxZ, box.maxY);
            case Y -> new Rect(box.minX, box.minZ, box.maxX, box.maxZ);
            case Z -> new Rect(box.minX, box.minY, box.maxX, box.maxY);
        };
    }

    private static AABB unproject(Rect rect, Direction.Axis normal, double plane)
    {
        return switch (normal)
        {
            case X -> new AABB(plane, rect.b0, rect.a0, plane, rect.b1, rect.a1);
            case Y -> new AABB(rect.a0, plane, rect.b0, rect.a1, plane, rect.b1);
            case Z -> new AABB(rect.a0, rect.b0, plane, rect.a1, rect.b1, plane);
        };
    }

    private static void subtract(ArrayList<Rect> visible, AABB blocker, Direction side, double plane)
    {
        if (visible.isEmpty() || Math.abs(edge(blocker, side.getOpposite()) - plane) > EPS)
        {
            return;
        }
        var cut = project(blocker, side.getAxis());
        for (int i = visible.size() - 1; i >= 0; i--)
        {
            var rect = visible.get(i);
            double a0 = Math.max(rect.a0, cut.a0);
            double a1 = Math.min(rect.a1, cut.a1);
            double b0 = Math.max(rect.b0, cut.b0);
            double b1 = Math.min(rect.b1, cut.b1);
            if (a1 - a0 <= EPS || b1 - b0 <= EPS)
            {
                continue;
            }
            visible.remove(i);
            add(visible, rect.a0, rect.b0, a0, rect.b1);
            add(visible, a1, rect.b0, rect.a1, rect.b1);
            add(visible, a0, rect.b0, a1, b0);
            add(visible, a0, b1, a1, rect.b1);
        }
    }

    private static void add(ArrayList<Rect> list, double a0, double b0, double a1, double b1)
    {
        if (a1 - a0 > EPS && b1 - b0 > EPS)
        {
            list.add(new Rect(a0, b0, a1, b1));
        }
    }
}
