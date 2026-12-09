package com.chicken.randomthings.effect;

import com.chicken.randomthings.blood.BloodLogic;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

public final class HolyRegenerationEffect extends MobEffect
{

    public HolyRegenerationEffect()
    {
        super(MobEffectCategory.BENEFICIAL, 0xF5C254);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int ticks, int amplifier)
    {
        return true;
    }

    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier)
    {
        // Levels only track exposure; all three heal at Regeneration I's rate.
        BloodLogic.heal(entity);
        return true;
    }
}
