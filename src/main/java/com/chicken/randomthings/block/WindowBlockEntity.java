package com.chicken.randomthings.block;

import com.chicken.randomthings.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Redstone lives in the blockstate; color windows also save and synchronize
 * their selected dye.
 */
public class WindowBlockEntity extends BlockEntity
{

    private DyeColor color = DyeColor.WHITE;

    public WindowBlockEntity(BlockPos pos, BlockState state)
    {
        super(ModBlockEntities.WINDOW_BLOCK_ENTITY.get(), pos, state);
    }

    public DyeColor color()
    {
        return color;
    }

    public void setColor(DyeColor next)
    {
        if (color == next)
        {
            return;
        }
        color = next;
        setChanged();
        if (level != null && !level.isClientSide)
        {
            var state = getBlockState();
            level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries)
    {
        super.loadAdditional(tag, registries);
        color = DyeColor.byId(tag.getInt("WindowColor"));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries)
    {
        super.saveAdditional(tag, registries);
        if (getBlockState().getBlock() instanceof WindowBlock block && block.effect() == WindowBlock.Effect.COLOR)
        {
            tag.putInt("WindowColor", color.getId());
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries)
    {
        return saveWithoutMetadata(registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket()
    {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
