package com.chicken.randomthings.mixin.compat;

import com.chicken.randomthings.enchantment.ModEnchantments;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Extends Occultism's depleted-miner check to this mod's Unusing enchantment.
 */
@Pseudo
@Mixin(targets = "com.klikli_dev.occultism.common.blockentity.DimensionalMineshaftBlockEntity", remap = false)
public abstract class OccultismMineshaftMixin
{
    @Shadow
    public int miningTime;

    @Inject(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;isEnchanted()Z", ordinal = 0), cancellable = true)
    private void chickensrandomthings$stopDepletedMiner(CallbackInfo callback, @Local ItemStack input)
    {
        // Occultism's own check only recognizes evilcraft:unusing. Stop the operation
        // before any loot is generated, rather than only preventing durability loss.
        if (ModEnchantments.isInactive(input))
        {
            miningTime = 0;
            callback.cancel();
        }
    }
}
