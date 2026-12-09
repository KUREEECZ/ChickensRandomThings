package com.chicken.randomthings.mixin;

import com.chicken.randomthings.config.Feature;
import com.chicken.randomthings.enchantment.ModEnchantments;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Inventory.class)
public abstract class InventorySoulboundMixin
{

    @Shadow
    @Final
    public Player player;

    @Redirect(method = "dropAll", at = @At(value = "INVOKE", target = "Ljava/util/List;get(I)Ljava/lang/Object;"))
    private Object chickensrandomthings$retainSoulbound(List<ItemStack> compartment, int index)
    {
        ItemStack stack = compartment.get(index);
        // Skip the entire drop-and-clear branch. The item stays in the inventory saved
        // with the dead player, including if they disconnect before choosing Respawn.
        return Feature.SOULBOUND.isEnabled() && player instanceof ServerPlayer && player.isDeadOrDying()
                && ModEnchantments.has(stack, ModEnchantments.SOULBOUND) ? ItemStack.EMPTY : stack;
    }
}
