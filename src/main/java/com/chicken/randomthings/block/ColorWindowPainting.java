package com.chicken.randomthings.block;

import com.chicken.randomthings.ChickensRandomThings;
import com.chicken.randomthings.config.Feature;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Server-authoritative dye gestures. Floods visit loaded, face-connected
 * windows in bounded batches.
 */
@EventBusSubscriber(modid = ChickensRandomThings.MOD_ID)
public final class ColorWindowPainting
{

    private static final int CLICK_WINDOW_TICKS = 10;

    private record Click(ResourceKey<Level> dimension, BlockPos pos, DyeColor color, InteractionHand hand, long tick,
            int count)
    {
    }

    private static final Map<UUID, Click> CLICKS = new HashMap<>();
    private static final Map<UUID, Flood> ACTIVE = new HashMap<>();
    private static final ArrayDeque<Flood> QUEUED = new ArrayDeque<>();

    private ColorWindowPainting()
    {
    }

    public static void paint(Level world, BlockPos pos, Player player, DyeColor color, InteractionHand hand)
    {
        if (!(world instanceof ServerLevel level) || !(player instanceof ServerPlayer serverPlayer)
                || !Feature.COLOR_BLOCKS.isEnabled() || !editable(level, pos, player))
        {
            return;
        }
        UUID id = player.getUUID();
        Click last = CLICKS.get(id);
        long tick = level.getGameTime();
        boolean repeat = last != null && last.dimension.equals(level.dimension()) && last.pos.equals(pos)
                && last.color == color && last.hand == hand && tick >= last.tick
                && tick - last.tick <= CLICK_WINDOW_TICKS;
        int count = repeat && last.count < 3 ? last.count + 1 : 1;
        CLICKS.put(id, new Click(level.dimension(), pos.immutable(), color, hand, tick, count));
        // A newer dye gesture supersedes this player's unfinished fill.
        ACTIVE.remove(id);
        recolor(level, pos, color);
        if (count == 2)
        {
            for (Direction side : Direction.values())
            {
                BlockPos neighbor = pos.relative(side);
                if (editable(level, neighbor, player))
                {
                    recolor(level, neighbor, color);
                }
            }
        }
        else if (count == 3)
        {
            Flood flood = new Flood(level, serverPlayer, color, pos);
            ACTIVE.put(id, flood);
            QUEUED.addLast(flood);
        }
        player.displayClientMessage(Component.translatable("message.chickensrandomthings.color_window." + count,
                Component.translatable("color.minecraft." + color.getName())), true);
    }

    private static boolean editable(ServerLevel level, BlockPos pos, Player player)
    {
        return player.mayBuild() && !player.isSpectator() && level.hasChunkAt(pos) && level.mayInteract(player, pos)
                && level.getBlockState(pos).getBlock() instanceof WindowBlock block
                && block.effect() == WindowBlock.Effect.COLOR;
    }

    private static void recolor(ServerLevel level, BlockPos pos, DyeColor color)
    {
        if (level.getBlockEntity(pos) instanceof WindowBlockEntity window)
        {
            window.setColor(color);
        }
    }

    private static final class Flood
    {

        private final ServerLevel level;
        private final ServerPlayer player;
        private final DyeColor color;
        private final Set<BlockPos> visited = new HashSet<>();
        private final ArrayDeque<BlockPos> remaining = new ArrayDeque<>();

        private Flood(ServerLevel level, ServerPlayer player, DyeColor color, BlockPos start)
        {
            this.level = level;
            this.player = player;
            this.color = color;
            visited.add(start.immutable());
            remaining.add(start.immutable());
        }

        private int step(int budget)
        {
            int processed = 0;
            while (processed < budget && !remaining.isEmpty())
            {
                BlockPos pos = remaining.removeFirst();
                processed++;
                if (!editable(level, pos, player))
                {
                    continue;
                }
                recolor(level, pos, color);
                for (Direction side : Direction.values())
                {
                    BlockPos next = pos.relative(side);
                    if (!visited.contains(next) && editable(level, next, player))
                    {
                        visited.add(next);
                        remaining.addLast(next);
                    }
                }
            }
            return processed;
        }
    }

    @SubscribeEvent
    public static void tick(ServerTickEvent.Post event)
    {
        int budget = 512;
        int turns = QUEUED.size();
        while (budget > 0 && turns-- > 0 && !QUEUED.isEmpty())
        {
            Flood flood = QUEUED.removeFirst();
            UUID id = flood.player.getUUID();
            if (ACTIVE.get(id) != flood)
            {
                continue;
            }
            if (!Feature.COLOR_BLOCKS.isEnabled() || flood.player.isRemoved() || flood.player.level() != flood.level
                    || flood.level.getServer() != event.getServer())
            {
                ACTIVE.remove(id);
                continue;
            }
            budget -= flood.step(Math.min(64, budget));
            if (flood.remaining.isEmpty())
            {
                ACTIVE.remove(id);
            }
            else
            {
                QUEUED.addLast(flood);
            }
        }
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event)
    {
        UUID id = event.getEntity().getUUID();
        CLICKS.remove(id);
        ACTIVE.remove(id);
    }

    @SubscribeEvent
    public static void stopped(ServerStoppedEvent event)
    {
        CLICKS.clear();
        ACTIVE.clear();
        QUEUED.clear();
    }
}
