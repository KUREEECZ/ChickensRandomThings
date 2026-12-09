package com.chicken.randomthings.gate;

import com.chicken.randomthings.config.Feature;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.LevelReader;

public final class GateToolItem extends Item
{

    public GateToolItem(Properties properties)
    {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag)
    {
        lines.add(Component.translatable("tooltip.chickensrandomthings.gate_tool").withStyle(ChatFormatting.GRAY));
    }

    @Override
    public InteractionResult useOn(UseOnContext context)
    {
        var block = context.getLevel().getBlockState(context.getClickedPos()).getBlock();
        if (!Feature.MODULAR_GATES.isEnabled()
                || !(block instanceof ModularGateBlock || block instanceof GatePartBlock))
        {
            return InteractionResult.PASS;
        }
        if (context.getPlayer() instanceof ServerPlayer player)
        {
            GateNetwork.open(player, context.getClickedPos());
        }
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
    }

    @Override
    public boolean doesSneakBypassUse(ItemStack stack, LevelReader level, BlockPos pos, Player player)
    {
        return true;
    }
}
