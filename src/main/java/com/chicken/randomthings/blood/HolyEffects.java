package com.chicken.randomthings.blood;

import com.chicken.randomthings.ChickensRandomThings;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.neoforged.neoforge.registries.*;

public final class HolyEffects {
    public static final DeferredRegister<MobEffect> EFFECTS=DeferredRegister.create(Registries.MOB_EFFECT,ChickensRandomThings.MODID);
    public static final DeferredHolder<MobEffect,HolyRegeneration> REGENERATION=EFFECTS.register("holy_regeneration",HolyRegeneration::new);
    public static final DeferredHolder<MobEffect,HolyAddiction> ADDICTION=EFFECTS.register("holy_addiction",HolyAddiction::new);
    public static final class HolyRegeneration extends MobEffect {
        HolyRegeneration() { super(MobEffectCategory.BENEFICIAL,0xF5C254); }
        @Override public boolean shouldApplyEffectTickThisTick(int ticks,int amplifier) { return true; }
        @Override public boolean applyEffectTick(LivingEntity entity,int amplifier) {
            // Levels only track exposure; all three heal at Regeneration I's rate.
            BloodLogic.heal(entity);
            return true;
        }
    }
    public static final class HolyAddiction extends MobEffect {
        HolyAddiction() { super(MobEffectCategory.HARMFUL,0xB68020); }
        @Override public void removeAttributeModifiers(AttributeMap attributes) { super.removeAttributeModifiers(attributes); BloodLogic.clearWithdrawal(attributes); }
    }
    private HolyEffects() {}
}
