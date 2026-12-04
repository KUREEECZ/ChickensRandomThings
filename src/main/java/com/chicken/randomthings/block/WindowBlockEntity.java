package com.chicken.randomthings.block;

import com.chicken.randomthings.ChickensRandomThings;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Supplies a renderer without a ticker or additional saved data. Redstone lives in the blockstate. */
public class WindowBlockEntity extends BlockEntity {
    public WindowBlockEntity(BlockPos pos, BlockState state) {
        super(ChickensRandomThings.WINDOW_BLOCK_ENTITY.get(), pos, state);
    }
}
