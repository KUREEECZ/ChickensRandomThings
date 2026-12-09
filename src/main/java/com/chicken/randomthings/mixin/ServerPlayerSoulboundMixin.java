package com.chicken.randomthings.mixin;

import com.chicken.randomthings.compat.SoulboundAccessories;
import com.chicken.randomthings.config.Feature;
import com.chicken.randomthings.enchantment.ModEnchantments;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
public abstract class ServerPlayerSoulboundMixin
{
    @WrapMethod(method = "die")
    private void chickensrandomthings$retainSoulbound(DamageSource source, Operation<Void> original)
    {
        ServerPlayer player = (ServerPlayer) (Object) this;
        if (!Feature.SOULBOUND.isEnabled() || player.isSpectator())
        {
            original.call(source);
            return;
        }
        if (player.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY))
        {
            // Curios can override keepInventory for its own slots.
            SoulboundAccessories.duringDeath(player, () -> original.call(source));
            return;
        }

        // Grave mods may snapshot or empty the inventory in LivingDeathEvent, before
        // vanilla ever creates drops. Move these stacks out before any death handlers.
        var inventory = player.getInventory();
        var retained = NonNullList.withSize(inventory.getContainerSize(), ItemStack.EMPTY);
        for (int slot = 0; slot < retained.size(); slot++)
        {
            ItemStack stack = inventory.getItem(slot);
            if (ModEnchantments.has(stack, ModEnchantments.SOULBOUND))
            {
                retained.set(slot, inventory.removeItemNoUpdate(slot));
            }
        }

        try
        {
            SoulboundAccessories.duringDeath(player, () -> original.call(source));
        }
        finally
        {
            // Also restore cancelled deaths. On a completed death vanilla saves these
            // stacks with the dead player; the clone handler moves them on respawn.
            for (int slot = 0; slot < retained.size(); slot++)
            {
                ItemStack stack = retained.get(slot);
                if (stack.isEmpty())
                {
                    continue;
                }
                ItemStack displaced = inventory.getItem(slot);
                inventory.setItem(slot, stack);
                if (!displaced.isEmpty() && !inventory.add(displaced))
                {
                    player.drop(displaced, false);
                }
            }
        }
    }

    @Inject(method = "restoreFrom", at = @At("RETURN"))
    private void chickensrandomthings$restoreAccessories(ServerPlayer original, boolean keepEverything,
            CallbackInfo callback)
    {
        SoulboundAccessories.afterClone((ServerPlayer) (Object) this, original, keepEverything);
    }
}
