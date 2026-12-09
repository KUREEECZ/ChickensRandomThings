package com.chicken.randomthings.gate;

import com.chicken.randomthings.ChickensRandomThings;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.ChunkEvent;

/**
 * Old saves lack the bottom property. Repair it once on load without loading
 * neighbors.
 */
@EventBusSubscriber(modid = ChickensRandomThings.MOD_ID)
public final class GateTextureMaintenance
{

    @SubscribeEvent
    public static void loaded(ChunkEvent.Load event)
    {
        if (!event.isNewChunk() && !event.getLevel().isClientSide() && event.getChunk() instanceof LevelChunk chunk)
        {
            repair(chunk);
        }
    }

    public static void repair(LevelChunk chunk)
    {
        var sections = chunk.getSections();
        for (int section = 0; section < sections.length; section++)
        {
            var data = sections[section];
            if (!data.maybeHas(state -> state.getBlock() instanceof ModularGateBlock))
            {
                continue;
            }
            int baseY = chunk.getSectionYFromSectionIndex(section) * 16;
            for (int x = 0; x < 16; x++)
            {
                for (int y = 0; y < 16; y++)
                {
                    for (int z = 0; z < 16; z++)
                    {
                        var state = data.getBlockState(x, y, z);
                        if (!(state.getBlock() instanceof ModularGateBlock))
                        {
                            continue;
                        }
                        var pos = new BlockPos(chunk.getPos().getMinBlockX() + x, baseY + y,
                                chunk.getPos().getMinBlockZ() + z);
                        boolean bottom = !GateController.samePlane(chunk.getBlockState(pos.below()),
                                state.getValue(ModularGateBlock.AXIS));
                        if (state.getValue(ModularGateBlock.BOTTOM) != bottom)
                        {
                            chunk.setBlockState(pos, state.setValue(ModularGateBlock.BOTTOM, bottom), false);
                        }
                    }
                }
            }
        }
    }
}
