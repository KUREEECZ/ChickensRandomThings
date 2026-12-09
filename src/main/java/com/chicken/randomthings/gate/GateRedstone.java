package com.chicken.randomthings.gate;

import com.chicken.randomthings.config.Feature;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Coalesced neighbor updates, using a power latch like vanilla manually
 * operable doors.
 */
public final class GateRedstone
{

    private static final WeakHashMap<ServerLevel, Batch> BATCHES = new WeakHashMap<>();

    private static final class Batch
    {

        long tick = Long.MIN_VALUE;
        final HashSet<BlockPos> seen = new HashSet<>();
    }

    private GateRedstone()
    {
    }

    public static boolean powered(ServerLevel level, List<BlockPos> sources)
    {
        return sources.stream().anyMatch(level::hasNeighborSignal);
    }

    public static boolean ready(ServerLevel level, List<BlockPos> sources)
    {
        for (var pos : sources)
        {
            for (var side : Direction.values())
            {
                var adjacent = pos.relative(side);
                if (!level.hasChunkAt(adjacent))
                {
                    return false;
                }
                if (level.getBlockState(adjacent).isRedstoneConductor(level, adjacent))
                {
                    for (var next : Direction.values())
                    {
                        if (!level.hasChunkAt(adjacent.relative(next)))
                        {
                            return false;
                        }
                    }
                }
            }
        }
        return true;
    }

    public static void latch(ServerLevel level, GateController.Group group, boolean powered)
    {
        for (var pos : group.blocks())
        {
            var state = level.getBlockState(pos);
            if (state.getValue(ModularGateBlock.POWERED) != powered)
            {
                level.setBlock(pos, state.setValue(ModularGateBlock.POWERED, powered), Block.UPDATE_CLIENTS);
            }
        }
    }

    public static List<BlockPos> sources(GatePartBlockEntity master)
    {
        return master.restore.entrySet().stream().filter(e -> e.getValue().getBlock() instanceof ModularGateBlock)
                .map(Map.Entry::getKey).toList();
    }

    public static void latchOpen(ServerLevel level, GatePartBlockEntity master, boolean powered)
    {
        var saved = new LinkedHashMap<BlockPos, BlockState>();
        master.restore.forEach((pos, state) -> saved.put(pos,
                state.getBlock() instanceof ModularGateBlock ? state.setValue(ModularGateBlock.POWERED, powered)
                        : state));
        master.restore = saved;
        master.setChanged();
        for (var pos : saved.keySet())
        {
            var state = level.getBlockState(pos);
            if (state.getBlock() instanceof GatePartBlock && state.getValue(GatePartBlock.POWERED) != powered)
            {
                level.setBlock(pos, state.setValue(GatePartBlock.POWERED, powered), Block.UPDATE_CLIENTS);
            }
        }
    }

    public static void tick(ServerLevel level, BlockPos origin)
    {
        if (!Feature.MODULAR_GATES.isEnabled())
        {
            return;
        }
        var batch = BATCHES.computeIfAbsent(level, unused -> new Batch());
        if (batch.tick != level.getGameTime())
        {
            batch.tick = level.getGameTime();
            batch.seen.clear();
        }
        if (batch.seen.contains(origin))
        {
            return;
        }
        if (level.getBlockState(origin).getBlock() instanceof GatePartBlock)
        {
            var master = GateSwing.anchor(level, origin);
            if (master == null || master.restore.keySet().stream().anyMatch(p -> !level.hasChunkAt(p)))
            {
                return;
            }
            batch.seen.addAll(master.restore.keySet());
            var sources = sources(master);
            if (!ready(level, sources))
            {
                return;
            }
            boolean signal = powered(level, sources);
            boolean was = master.restore.get(master.getBlockPos()).getValue(ModularGateBlock.POWERED);
            if (was == signal)
            {
                return;
            }
            latchOpen(level, master, signal);
            if (!signal)
            {
                GateSwing.close(level, master.getBlockPos(), null);
            }
        }
        else
        {
            var group = GateController.collect(level, origin);
            if (!group.complete() || group.blocks().isEmpty())
            {
                return;
            }
            batch.seen.addAll(group.blocks());
            GateController.refresh(level, group);
            if (!ready(level, group.blocks()))
            {
                return;
            }
            boolean signal = powered(level, group.blocks());
            boolean was = group.blocks().stream()
                    .anyMatch(p -> level.getBlockState(p).getValue(ModularGateBlock.POWERED));
            latch(level, group, signal);
            if (was != signal)
            {
                GateController.setOpen(level, group, origin, null, signal);
            }
        }
    }
}
