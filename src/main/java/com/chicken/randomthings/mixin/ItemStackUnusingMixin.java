package com.chicken.randomthings.mixin;

import com.chicken.randomthings.config.FeatureConfig;
import com.chicken.randomthings.enchantment.EnchantmentEvents;
import com.chicken.randomthings.enchantment.ModEnchantments;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import java.util.function.Consumer;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemStack.class)
public abstract class ItemStackUnusingMixin
{

    public boolean supportsEnchantment(Holder<Enchantment> enchantment)
    {
        ItemStack stack = (ItemStack) (Object) this;
        return FeatureConfig.isEnchantmentEnabled(enchantment)
                && stack.getItem().supportsEnchantment(stack, enchantment);
    }

    @ModifyExpressionValue(method = "hurtAndBreak(ILnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;Ljava/util/function/Consumer;)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;processDurabilityChange(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/item/ItemStack;I)I"))
    private int chickensrandomthings$preserveLastDurability(int processedDamage)
    {
        return ModEnchantments.limitDamage((ItemStack) (Object) this, processedDamage);
    }

    @Inject(method = "hurtAndBreak(ILnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;Ljava/util/function/Consumer;)V", at = @At("TAIL"))
    private void chickensrandomthings$deactivateEquipment(int amount, ServerLevel level, LivingEntity entity,
            Consumer<Item> onBreak, CallbackInfo ci)
    {
        ItemStack stack = (ItemStack) (Object) this;
        if (entity == null || !ModEnchantments.isInactive(stack))
        {
            return;
        }
        for (EquipmentSlot slot : EquipmentSlot.values())
        {
            if (entity.getItemBySlot(slot) != stack)
            {
                continue;
            }
            stack.forEachModifier(slot, (attribute, modifier) ->
            {
                var instance = entity.getAttributes().getInstance(attribute);
                if (instance != null)
                {
                    instance.addOrUpdateTransientModifier(modifier);
                }
            });
        }
    }

    @Inject(method = "use", at = @At("HEAD"), cancellable = true)
    private void chickensrandomthings$blockUse(Level level, Player player, InteractionHand hand,
            CallbackInfoReturnable<InteractionResultHolder<ItemStack>> cir)
    {
        ItemStack stack = (ItemStack) (Object) this;
        if (EnchantmentEvents.blocksUse(player, stack))
        {
            cir.setReturnValue(InteractionResultHolder.fail(stack));
        }
    }

    @Inject(method = "interactLivingEntity", at = @At("HEAD"), cancellable = true)
    private void chickensrandomthings$blockEntityUse(Player player, LivingEntity target, InteractionHand hand,
            CallbackInfoReturnable<InteractionResult> cir)
    {
        if (EnchantmentEvents.blocksUse(player, (ItemStack) (Object) this))
        {
            cir.setReturnValue(InteractionResult.FAIL);
        }
    }

    @Inject(method = "releaseUsing", at = @At("HEAD"), cancellable = true)
    private void chickensrandomthings$blockRelease(Level level, LivingEntity entity, int timeLeft, CallbackInfo ci)
    {
        if (!(entity instanceof Player player && player.hasInfiniteMaterials())
                && ModEnchantments.isInactive((ItemStack) (Object) this))
        {
            ci.cancel();
        }
    }

    // Override NeoForge's interface defaults so depleted elytra cannot sustain free
    // flight.
    public boolean canElytraFly(LivingEntity entity)
    {
        ItemStack stack = (ItemStack) (Object) this;
        return !ModEnchantments.isInactive(stack) && stack.getItem().canElytraFly(stack, entity);
    }

    public boolean elytraFlightTick(LivingEntity entity, int flightTicks)
    {
        ItemStack stack = (ItemStack) (Object) this;
        return !ModEnchantments.isInactive(stack) && stack.getItem().elytraFlightTick(stack, entity, flightTicks);
    }
}
