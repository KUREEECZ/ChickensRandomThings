package com.chicken.randomthings.gate;

import com.chicken.randomthings.config.Feature;
import com.chicken.randomthings.config.FeatureConfig;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;

/**
 * A bounded, loaded-chunk-only connected component; state changes happen after
 * full preflight.
 */
public final class GateController
{

    public enum Problem
    {

        NONE, TOO_LARGE, UNLOADED
    }

    public record Group(List<BlockPos> blocks, int highestY, Problem problem)
    {

        public boolean complete()
        {
            return problem == Problem.NONE;
        }
    }

    private static final Direction[] X_PLANE = { Direction.WEST, Direction.EAST, Direction.UP, Direction.DOWN };
    private static final Direction[] Z_PLANE = { Direction.NORTH, Direction.SOUTH, Direction.UP, Direction.DOWN };

    private GateController()
    {
    }

    public static Direction[] directions(Direction.Axis axis)
    {
        return axis == Direction.Axis.X ? X_PLANE : Z_PLANE;
    }

    private static int limit()
    {
        return FeatureConfig.SPEC.isLoaded() ? FeatureConfig.GATE_MAX_BLOCKS.get() : 4096;
    }

    public static Group collect(ServerLevel level, BlockPos origin)
    {
        return collect(level, origin, limit());
    }

    public static void message(Player player, String key)
    {
        if (player != null)
        {
            player.displayClientMessage(Component.translatable("message.chickensrandomthings.gate_" + key), true);
        }
    }

    public static boolean editable(ServerLevel level, Group group, Player player)
    {
        if (!group.complete())
        {
            message(player, group.problem == Problem.TOO_LARGE ? "too_large" : "unloaded");
            return false;
        }
        if (group.blocks.isEmpty())
        {
            return false;
        }
        for (var pos : group.blocks)
        {
            if (!level.mayInteract(player, pos))
            {
                message(player, "protected");
                return false;
            }
        }
        return true;
    }

    public static Group collect(ServerLevel level, BlockPos origin, int limit)
    {
        if (!level.hasChunkAt(origin))
        {
            return new Group(List.of(), origin.getY(), Problem.UNLOADED);
        }
        var first = level.getBlockState(origin);
        if (!(first.getBlock() instanceof ModularGateBlock))
        {
            return new Group(List.of(), origin.getY(), Problem.NONE);
        }
        var axis = first.getValue(ModularGateBlock.AXIS);
        var queue = new ArrayDeque<BlockPos>();
        var checked = new HashSet<BlockPos>();
        var members = new ArrayList<BlockPos>();
        queue.add(origin.immutable());
        checked.add(origin.immutable());
        int highest = origin.getY();
        while (!queue.isEmpty())
        {
            var pos = queue.removeFirst();
            var state = level.getBlockState(pos);
            if (!samePlane(state, axis))
            {
                continue;
            }
            members.add(pos);
            highest = Math.max(highest, pos.getY());
            if (members.size() > limit)
            {
                return new Group(List.copyOf(members), highest, Problem.TOO_LARGE);
            }
            for (var side : directions(axis))
            {
                var next = pos.relative(side);
                if (level.isOutsideBuildHeight(next) || !level.getWorldBorder().isWithinBounds(next)
                        || !checked.add(next))
                {
                    continue;
                }
                if (!level.hasChunkAt(next))
                {
                    return new Group(List.copyOf(members), highest, Problem.UNLOADED);
                }
                queue.addLast(next);
            }
        }
        return new Group(List.copyOf(members), highest, Problem.NONE);
    }

    public static boolean toggle(ServerLevel level, BlockPos origin, Player player)
    {
        if (!Feature.MODULAR_GATES.isEnabled() || player.isSpectator())
        {
            return false;
        }
        var group = collect(level, origin, limit());
        if (!editable(level, group, player))
        {
            return false;
        }
        if (GateRedstone.ready(level, group.blocks))
        {
            GateRedstone.latch(level, group, GateRedstone.powered(level, group.blocks));
        }
        boolean opening = level.getBlockState(origin).getValue(ModularGateBlock.STATE) == GateState.CLOSED;
        return setOpen(level, group, origin, player, opening);
    }

    static boolean setOpen(ServerLevel level, Group group, BlockPos origin, Player player, boolean opening)
    {
        boolean already = group.blocks.stream()
                .anyMatch(pos -> level.getBlockState(pos).getValue(ModularGateBlock.STATE).isOpen());
        if (already == opening)
        {
            return true;
        }
        if (opening && level.getBlockState(origin).getValue(ModularGateBlock.OPENING) != GateOpening.UP)
        {
            return GateSwing.open(level, group, origin, player);
        }
        apply(level, group, opening);
        sound(level, origin, player, opening);
        return true;
    }

    public static void sound(ServerLevel level, BlockPos origin, Player player, boolean opening)
    {
        level.playSound(null, origin, opening ? SoundEvents.IRON_DOOR_OPEN : SoundEvents.IRON_DOOR_CLOSE,
                SoundSource.BLOCKS, 1, .95F + level.random.nextFloat() * .1F);
        level.gameEvent(player, opening ? GameEvent.BLOCK_OPEN : GameEvent.BLOCK_CLOSE, origin);
    }

    public static boolean configure(ServerLevel level, BlockPos clicked, Player player, GateOpening mode, boolean high)
    {
        if (!GateNetwork.canEdit(player, clicked))
        {
            return false;
        }
        int height = level.getBlockEntity(clicked) instanceof GateBlockEntity data ? data.visualHeight() : 0;
        var master = GateSwing.anchor(level, clicked);
        if (master != null)
        {
            height = master.visualHeight;
        }
        return configure(level, clicked, player, mode, high, height);
    }

    public static boolean configure(ServerLevel level, BlockPos clicked, Player player, GateOpening mode, boolean high,
            int height)
    {
        if (height < 0 || height > GateBlockEntity.MAX_HEIGHT)
        {
            return false;
        }
        if (!GateNetwork.canEdit(player, clicked))
        {
            return false;
        }
        var origin = clicked;
        if (level.getBlockEntity(clicked) instanceof GatePartBlockEntity)
        {
            var master = GateSwing.anchor(level, clicked);
            if (master == null)
            {
                return false;
            }
            origin = master.getBlockPos();
            if (!GateSwing.close(level, clicked, player))
            {
                return false;
            }
        }
        var group = collect(level, origin);
        if (!editable(level, group, player))
        {
            return false;
        }
        boolean powered = GateRedstone.ready(level, group.blocks) ? GateRedstone.powered(level, group.blocks)
                : group.blocks.stream().anyMatch(p -> level.getBlockState(p).getValue(ModularGateBlock.POWERED));
        for (var pos : group.blocks)
        {
            level.setBlock(pos,
                    level.getBlockState(pos).setValue(ModularGateBlock.STATE, GateState.CLOSED)
                            .setValue(ModularGateBlock.POWERED, powered).setValue(ModularGateBlock.OPENING, mode)
                            .setValue(ModularGateBlock.HIGH_HINGE, mode == GateOpening.DOOR && high),
                    3);
            var data = GateBlockEntity.at(level, pos);
            data.configure(height, data.swingAway());
        }
        return true;
    }

    private static void apply(ServerLevel level, Group group, boolean open)
    {
        int height = GateBlockEntity.at(level, group.blocks.getFirst()).visualHeight();
        int bottom = group.blocks.stream().mapToInt(BlockPos::getY).min().orElse(group.highestY);
        int cap = height == 0 ? group.highestY : Math.min(group.highestY, bottom + height - 1);
        for (var pos : group.blocks)
        {
            var state = level.getBlockState(pos);
            var target = !open ? GateState.CLOSED
                    : pos.getY() > cap ? GateState.OPEN_PANEL : pos.getY() == cap ? GateState.OPEN_TOP : GateState.OPEN;
            if (state.getValue(ModularGateBlock.STATE) != target)
            {
                level.setBlock(pos, state.setValue(ModularGateBlock.STATE, target), 3);
            }
        }
    }

    /**
     * Repair caps after edits/splits. Mixed open/closed groups settle closed when
     * joined.
     */
    public static void refresh(ServerLevel level, BlockPos origin)
    {
        if (!Feature.MODULAR_GATES.isEnabled())
        {
            return;
        }
        var group = collect(level, origin, limit());
        refresh(level, group);
    }

    static void refresh(ServerLevel level, Group group)
    {
        if (!group.complete() || group.blocks.isEmpty())
        {
            return;
        }
        boolean open = group.blocks.stream()
                .allMatch(pos -> level.getBlockState(pos).getValue(ModularGateBlock.STATE).isOpen());
        apply(level, group, open);
    }

    public static boolean samePlane(BlockState state, Direction.Axis axis)
    {
        return state.getBlock() instanceof ModularGateBlock && state.getValue(ModularGateBlock.AXIS) == axis;
    }
}
