package com.chicken.randomthings.sign;

import com.chicken.randomthings.ChickensRandomThings;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Vanilla sign text, editing, synchronization, filtering, dyeing and waxing. */
public final class MetalSignBlockEntity extends SignBlockEntity {
    public MetalSignBlockEntity(BlockPos pos, BlockState state) { super(ChickensRandomThings.METAL_SIGN_BLOCK_ENTITY.get(), pos, state); }
}
