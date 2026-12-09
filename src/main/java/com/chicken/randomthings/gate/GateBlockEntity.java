package com.chicken.randomthings.gate;

import com.chicken.randomthings.config.Feature;
import com.chicken.randomthings.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Passive settings only; ordinary gate sections retain native chunk models and
 * have no ticker.
 */
public final class GateBlockEntity extends BlockEntity
{

    public static final int MAX_HEIGHT = 4096;
    private int visualHeight;
    private int swingAway = 1;

    public GateBlockEntity(BlockPos pos, BlockState state)
    {
        super(ModBlockEntities.GATE_SETTINGS_ENTITY.get(), pos, state);
    }

    public int visualHeight()
    {
        return visualHeight;
    }

    public int swingAway()
    {
        return swingAway;
    }

    public void configure(int height, int away)
    {
        height = Math.clamp(height, 0, MAX_HEIGHT);
        away = away < 0 ? -1 : 1;
        if (height == visualHeight && away == swingAway)
        {
            return;
        }
        visualHeight = height;
        swingAway = away;
        setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries)
    {
        super.saveAdditional(tag, registries);
        tag.putInt("VisualHeight", visualHeight);
        tag.putInt("SwingAway", swingAway);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries)
    {
        super.loadAdditional(tag, registries);
        visualHeight = Math.clamp(tag.getInt("VisualHeight"), 0, MAX_HEIGHT);
        swingAway = tag.getInt("SwingAway") < 0 ? -1 : 1;
    }

    public static GateBlockEntity at(Level level, BlockPos pos)
    {
        return (GateBlockEntity) level.getBlockEntity(pos);
    }

    @Override
    public void onLoad()
    {
        super.onLoad();
        if (level instanceof ServerLevel server && Feature.MODULAR_GATES.isEnabled())
        {
            server.scheduleTick(worldPosition, getBlockState().getBlock(), 1);
        }
    }
}
