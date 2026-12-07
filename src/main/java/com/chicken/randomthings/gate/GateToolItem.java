package com.chicken.randomthings.gate;

import com.chicken.randomthings.config.Feature;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;

public final class GateToolItem extends Item {
    public GateToolItem(Properties properties) { super(properties); }
    @Override public void appendHoverText(net.minecraft.world.item.ItemStack stack,TooltipContext context,
                                         java.util.List<net.minecraft.network.chat.Component> lines,net.minecraft.world.item.TooltipFlag flag) {
        lines.add(net.minecraft.network.chat.Component.translatable("tooltip.chickensrandomthings.gate_tool").withStyle(net.minecraft.ChatFormatting.GRAY));
    }
    @Override public InteractionResult useOn(UseOnContext context) {
        var block = context.getLevel().getBlockState(context.getClickedPos()).getBlock();
        if (!Feature.MODULAR_GATES.isEnabled() || !(block instanceof ModularGateBlock || block instanceof GatePartBlock)) return InteractionResult.PASS;
        if (context.getPlayer() instanceof ServerPlayer player) GateNetwork.open(player,context.getClickedPos());
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
    }
    @Override public boolean doesSneakBypassUse(net.minecraft.world.item.ItemStack stack,net.minecraft.world.level.LevelReader level,
                                              net.minecraft.core.BlockPos pos,net.minecraft.world.entity.player.Player player) { return true; }
}
