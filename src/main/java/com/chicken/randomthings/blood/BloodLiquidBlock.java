package com.chicken.randomthings.blood;

import com.chicken.randomthings.registry.ModFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;

public final class BloodLiquidBlock extends LiquidBlock
{

    private final boolean golden;

    public BloodLiquidBlock(boolean golden)
    {
        super((golden ? ModFluids.GOLDEN : ModFluids.BLOOD).get(),
                Properties.ofFullCopy(Blocks.WATER).mapColor(golden ? MapColor.GOLD : MapColor.COLOR_RED));
        this.golden = golden;
    }

    @Override
    public ItemStack pickupBlock(Player player, LevelAccessor level, BlockPos pos, BlockState state)
    {
        return BloodInteractions.enabled(golden) ? super.pickupBlock(player, level, pos, state) : ItemStack.EMPTY;
    }
}
