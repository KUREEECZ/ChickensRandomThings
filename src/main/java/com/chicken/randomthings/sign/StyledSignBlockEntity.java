package com.chicken.randomthings.sign;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.BlockState;

public final class StyledSignBlockEntity extends SignBlockEntity
{

    public StyledSignBlockEntity(BlockPos pos, BlockState state)
    {
        super(((StyledSign) state.getBlock()).style().entityType(), pos, state);
    }

    @Override
    protected SignText createDefaultSignText()
    {
        var text = super.createDefaultSignText();
        return ((StyledSign) getBlockState().getBlock()).style() == SignStyle.HOLOGRAM
                ? text.setColor(DyeColor.LIGHT_BLUE).setHasGlowingText(true)
                : text;
    }
}
