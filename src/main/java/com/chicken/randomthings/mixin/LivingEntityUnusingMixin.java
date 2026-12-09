package com.chicken.randomthings.mixin;

import com.chicken.randomthings.enchantment.ModEnchantments;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityUnusingMixin
{

    @Inject(method = "isBlocking", at = @At("HEAD"), cancellable = true)
    private void chickensrandomthings$deactivateShield(CallbackInfoReturnable<Boolean> cir)
    {
        if (ModEnchantments.isInactive(((LivingEntity) (Object) this).getUseItem()))
        {
            cir.setReturnValue(false);
        }
    }
}
