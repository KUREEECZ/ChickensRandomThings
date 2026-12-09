package com.chicken.randomthings.blood;

import com.chicken.randomthings.registry.ModFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;

public final class BloodBucketItem extends BucketItem
{

    public final boolean golden;

    public BloodBucketItem(boolean golden)
    {
        // The golden-blood craft already carries the input bucket into its output.
        super((golden ? ModFluids.GOLDEN : ModFluids.BLOOD).get(), new Item.Properties().stacksTo(1));
        this.golden = golden;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand)
    {
        return BloodInteractions.enabled(golden) ? super.use(level, player, hand)
                : InteractionResultHolder.fail(player.getItemInHand(hand));
    }

    @Override
    public boolean emptyContents(Player player, Level level, BlockPos pos, BlockHitResult hit, ItemStack container)
    {
        return BloodInteractions.enabled(golden) && super.emptyContents(player, level, pos, hit, container);
    }
}
