package com.chicken.randomthings.mixin;

import com.chicken.randomthings.enchantment.ModEnchantments;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(EnchantmentHelper.class)
public abstract class EnchantmentHelperUnusingMixin
{

    @Redirect(method = "runIterationOnEquipment", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getItemBySlot(Lnet/minecraft/world/entity/EquipmentSlot;)Lnet/minecraft/world/item/ItemStack;"))
    private static ItemStack chickensrandomthings$deactivateEquipmentEffects(LivingEntity entity, EquipmentSlot slot)
    {
        ItemStack stack = entity.getItemBySlot(slot);
        // XP repair chooses items through getRandomItemWith, which deliberately stays
        // active.
        return ModEnchantments.isInactive(stack) ? ItemStack.EMPTY : stack;
    }
}
