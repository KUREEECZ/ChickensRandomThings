package com.chicken.randomthings.emitter;

import com.chicken.randomthings.registry.ModBlockEntities;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class EmitterBlockEntity extends BlockEntity
{

    public static Consumer<EmitterBlockEntity> clientTick = emitter ->
    {
    };
    private EmitterSettings settings = EmitterSettings.DEFAULT;

    public EmitterBlockEntity(BlockPos pos, BlockState state)
    {
        super(ModBlockEntities.EMITTER_BLOCK_ENTITY.get(), pos, state);
    }

    public EmitterSettings settings()
    {
        return settings;
    }

    public void configure(EmitterSettings next)
    {
        settings = next;
        setChanged();
        if (level != null)
        {
            BlockState state = getBlockState().setValue(EmitterBlock.VISIBLE, next.flag("visible"))
                    .setValue(EmitterBlock.SOLID, next.flag("solid"));
            level.setBlock(worldPosition, state, 3);
            level.sendBlockUpdated(worldPosition, state, state, 3);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries)
    {
        super.loadAdditional(tag, registries);
        settings = new EmitterSettings(tag.getCompound("Emitter"));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries)
    {
        super.saveAdditional(tag, registries);
        tag.put("Emitter", settings.save());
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
