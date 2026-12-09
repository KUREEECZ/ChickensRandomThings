package com.chicken.randomthings.toybox;

import com.chicken.randomthings.config.Feature;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

public final class ToyboxItem extends Item
{

    public ToyboxItem(Properties properties)
    {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand)
    {
        if (!Feature.TOYBOX.isEnabled())
        {
            return InteractionResultHolder.fail(player.getItemInHand(hand));
        }
        if (player instanceof ServerPlayer serverPlayer)
        {
            ToyboxNetwork.open(serverPlayer);
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag)
    {
        lines.add(Component.translatable("tooltip.chickensrandomthings.toybox").withStyle(ChatFormatting.GRAY));
    }
}
