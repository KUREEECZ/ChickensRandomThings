package com.chicken.randomthings.gate;

import com.chicken.randomthings.config.Feature;
import com.chicken.randomthings.registry.ModBlocks;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Grid-clipped quarter turns about the outside edges, including split middle
 * columns.
 */
public final class GateSwing
{

    private GateSwing()
    {
    }

    public static GatePartBlockEntity anchor(ServerLevel level, BlockPos pos)
    {
        if (!level.hasChunkAt(pos) || !(level.getBlockEntity(pos) instanceof GatePartBlockEntity part)
                || !level.hasChunkAt(part.anchor)
                || !(level.getBlockEntity(part.anchor) instanceof GatePartBlockEntity master)
                || !master.session.equals(part.session) || master.restore.isEmpty())
        {
            return null;
        }
        return master;
    }

    public static Map<BlockPos, List<GatePanel>> layout(List<BlockPos> cells, Direction.Axis axis, GateOpening mode,
            boolean highHinge, int away)
    {
        return layout(cells, axis, mode, highHinge, away, unused -> null);
    }

    public static Map<BlockPos, List<GatePanel>> layout(List<BlockPos> cells, Direction.Axis axis, GateOpening mode,
            boolean highHinge, int away, Function<BlockPos, BlockState> appearance)
    {
        boolean alongX = axis == Direction.Axis.X;
        int min = cells.stream().mapToInt(p -> alongX ? p.getX() : p.getZ()).min().orElseThrow();
        int max = cells.stream().mapToInt(p -> alongX ? p.getX() : p.getZ()).max().orElseThrow() + 1;
        double middle = (min + (double) max) / 2;
        double plane = (alongX ? cells.getFirst().getZ() : cells.getFirst().getX()) + .5;
        var result = new LinkedHashMap<BlockPos, List<GatePanel>>();
        for (var source : cells)
        {
            var paint = appearance.apply(source);
            double start = alongX ? source.getX() : source.getZ();
            double end = start + 1;
            if (mode == GateOpening.DOUBLE_DOOR)
            {
                if (start < middle)
                {
                    piece(result, source, alongX, start, Math.min(end, middle), start, min + .0625, plane, false, away,
                            paint);
                }
                if (end > middle)
                {
                    piece(result, source, alongX, Math.max(start, middle), end, start, max - .0625, plane, true, away,
                            paint);
                }
            }
            else
            {
                piece(result, source, alongX, start, end, start, highHinge ? max - .0625 : min + .0625, plane,
                        highHinge, away, paint);
            }
        }
        return result;
    }

    private static void piece(Map<BlockPos, List<GatePanel>> result, BlockPos source, boolean wasX, double s0,
            double s1, double originalStart, double hinge, double plane, boolean high, int away, BlockState paint)
    {
        int sign = away * (high ? -1 : 1);
        double a = plane + sign * (s0 - hinge);
        double b = plane + sign * (s1 - hinge);
        var world = wasX
                ? new AABB(hinge - .0625, source.getY(), Math.min(a, b), hinge + .0625, source.getY() + 1,
                        Math.max(a, b))
                : new AABB(Math.min(a, b), source.getY(), hinge - .0625, Math.max(a, b), source.getY() + 1,
                        hinge + .0625);
        for (int x = (int) Math.floor(world.minX + 1E-7); x < Math.ceil(world.maxX - 1E-7); x++)
        {
            for (int z = (int) Math.floor(world.minZ + 1E-7); z < Math.ceil(world.maxZ - 1E-7); z++)
            {
                var cell = new BlockPos(x, source.getY(), z);
                var clip = world.intersect(new AABB(cell));
                double lo = wasX ? clip.minZ : clip.minX;
                double hi = wasX ? clip.maxZ : clip.maxX;
                float u0 = (float) ((hinge + (lo - plane) / sign - originalStart) * 16);
                float u1 = (float) ((hinge + (hi - plane) / sign - originalStart) * 16);
                var local = clip.move(-x, -source.getY(), -z);
                var panel = new GatePanel(local, !wasX, u0, u1);
                if (paint != null && paint.getBlock() instanceof ModularGateBlock block)
                {
                    float v0 = paint.getValue(ModularGateBlock.BOTTOM) ? 8 : 0;
                    panel = new GatePanel(local, !wasX, u0, u1, block.texture(), v0, v0 + 16);
                }
                result.computeIfAbsent(cell, unused -> new ArrayList<>()).add(panel);
            }
        }
    }

    public static boolean open(ServerLevel level, GateController.Group group, BlockPos origin, Player player)
    {
        var state = level.getBlockState(origin);
        var axis = state.getValue(ModularGateBlock.AXIS);
        var settings = GateBlockEntity.at(level, origin);
        int height = settings.visualHeight();
        double plane = (axis == Direction.Axis.X ? origin.getZ() : origin.getX()) + .5;
        double side = player == null ? 0 : (axis == Direction.Axis.X ? player.getZ() : player.getX()) - plane;
        int away = player == null ? settings.swingAway()
                : side > 0 ? -1
                        : side < 0 ? 1
                                : (axis == Direction.Axis.X ? player.getLookAngle().z : player.getLookAngle().x) >= 0
                                        ? 1
                                        : -1;
        var panels = layout(group.blocks(), axis, state.getValue(ModularGateBlock.OPENING),
                state.getValue(ModularGateBlock.HIGH_HINGE), away, level::getBlockState);
        var original = new HashSet<>(group.blocks());
        var restore = new LinkedHashMap<BlockPos, BlockState>();
        for (var pos : group.blocks())
        {
            restore.put(pos,
                    level.getBlockState(pos).setValue(ModularGateBlock.STATE, GateState.CLOSED)
                            .setValue(ModularGateBlock.OPENING, state.getValue(ModularGateBlock.OPENING))
                            .setValue(ModularGateBlock.HIGH_HINGE, state.getValue(ModularGateBlock.HIGH_HINGE)));
        }
        // Check every destination before modifying any cell. Only empty extra cells are
        // reserved.
        for (var entry : panels.entrySet())
        {
            var pos = entry.getKey();
            if (level.isOutsideBuildHeight(pos) || !level.getWorldBorder().isWithinBounds(pos)
                    || !level.hasChunkAt(pos))
            {
                GateController.message(player, "unloaded");
                return false;
            }
            if (player != null && !level.mayInteract(player, pos))
            {
                GateController.message(player, "protected");
                return false;
            }
            if (!original.contains(pos))
            {
                var existing = level.getBlockState(pos);
                if (!existing.isAir())
                {
                    GateController.message(player, "blocked");
                    return false;
                }
                restore.put(pos, existing);
            }
            for (var panel : entry.getValue())
            {
                if (!level.getEntities(null, panel.box().move(pos)).isEmpty())
                {
                    GateController.message(player, "blocked");
                    return false;
                }
            }
        }
        UUID session = UUID.randomUUID();
        for (var entry : restore.entrySet())
        {
            var pos = entry.getKey();
            boolean wet = original.contains(pos) && entry.getValue().getValue(ModularGateBlock.WATERLOGGED);
            level.setBlock(pos, ModBlocks.GATE_PART.get().defaultBlockState().setValue(GatePartBlock.WATERLOGGED, wet)
                    .setValue(GatePartBlock.POWERED, state.getValue(ModularGateBlock.POWERED)), 3);
            var part = (GatePartBlockEntity) level.getBlockEntity(pos);
            part.anchor = origin.immutable();
            part.session = session;
            part.original = original.contains(pos);
            part.originalAlongX = axis == Direction.Axis.X;
            part.panels = List.copyOf(panels.getOrDefault(pos, List.of()));
            part.rebuildShape();
            if (pos.equals(origin))
            {
                part.restore = restore;
                part.visualHeight = height;
                part.swingAway = away;
            }
            part.setChanged();
            level.sendBlockUpdated(pos, part.getBlockState(), part.getBlockState(), Block.UPDATE_CLIENTS);
        }
        GateController.sound(level, origin, player, true);
        return true;
    }

    public static boolean close(ServerLevel level, BlockPos clicked, Player player)
    {
        if (!Feature.MODULAR_GATES.isEnabled() || (player != null && player.isSpectator()))
        {
            return false;
        }
        var master = anchor(level, clicked);
        if (master == null)
        {
            return false;
        }
        for (var pos : master.restore.keySet())
        {
            if (!level.hasChunkAt(pos))
            {
                GateController.message(player, "unloaded");
                return false;
            }
            if (player != null && !level.mayInteract(player, pos))
            {
                GateController.message(player, "protected");
                return false;
            }
            if (!(level.getBlockEntity(pos) instanceof GatePartBlockEntity part)
                    || !part.session.equals(master.session))
            {
                GateController.message(player, "changed");
                return false;
            }
        }
        if (player != null && GateRedstone.ready(level, GateRedstone.sources(master)))
        {
            GateRedstone.latchOpen(level, master, GateRedstone.powered(level, GateRedstone.sources(master)));
        }
        // Restore air first so placement callbacks see the complete closed gate
        // afterwards.
        var saved = master.restore;
        for (var entry : saved.entrySet())
        {
            if (!(entry.getValue().getBlock() instanceof ModularGateBlock))
            {
                level.setBlock(entry.getKey(), entry.getValue(), 3);
            }
        }
        for (var entry : saved.entrySet())
        {
            if (entry.getValue().getBlock() instanceof ModularGateBlock)
            {
                level.setBlock(entry.getKey(), entry.getValue(), 3);
            }
        }
        for (var entry : saved.entrySet())
        {
            if (entry.getValue().getBlock() instanceof ModularGateBlock)
            {
                GateBlockEntity.at(level, entry.getKey()).configure(master.visualHeight, master.swingAway);
            }
        }
        GateController.sound(level, clicked, player, false);
        return true;
    }
}
