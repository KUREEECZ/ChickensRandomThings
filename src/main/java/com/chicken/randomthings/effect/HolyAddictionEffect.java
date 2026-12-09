package com.chicken.randomthings.effect;

import com.chicken.randomthings.blood.BloodLogic;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeMap;

public final class HolyAddictionEffect extends MobEffect
{

    public HolyAddictionEffect()
    {
        super(MobEffectCategory.HARMFUL, 0xB68020);
    }

    @Override
    public void removeAttributeModifiers(AttributeMap attributes)
    {
        super.removeAttributeModifiers(attributes);
        BloodLogic.clearWithdrawal(attributes);
    }
}
