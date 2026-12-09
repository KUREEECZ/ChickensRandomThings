package com.chicken.randomthings.registry;

import com.chicken.randomthings.ChickensRandomThings;
import com.chicken.randomthings.effect.HolyAddictionEffect;
import com.chicken.randomthings.effect.HolyRegenerationEffect;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Deferred registration of the mod's mob effects.
 */
public final class ModMobEffects
{

    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT,
            ChickensRandomThings.MOD_ID);
    public static final DeferredHolder<MobEffect, HolyRegenerationEffect> REGENERATION = EFFECTS
            .register("holy_regeneration", HolyRegenerationEffect::new);
    public static final DeferredHolder<MobEffect, HolyAddictionEffect> ADDICTION = EFFECTS.register("holy_addiction",
            HolyAddictionEffect::new);

    private ModMobEffects()
    {
    }
}
