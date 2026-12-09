package com.chicken.randomthings.blood;

import com.chicken.randomthings.ChickensRandomThings;
import com.chicken.randomthings.registry.ModFluids;
import com.chicken.randomthings.registry.ModMobEffects;
import java.util.List;
import java.util.Objects;
import java.util.WeakHashMap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingBreatheEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

@EventBusSubscriber(modid = ChickensRandomThings.MOD_ID)
public final class BloodLogic
{

    private static final WeakHashMap<LivingEntity, Integer> LAST_HEAL = new WeakHashMap<>();
    private static final String NEXT = "chickensrandomthings:holy_next";
    private static final String INSIDE = "chickensrandomthings:holy_inside";
    public static final ResourceLocation WITHDRAWAL = ResourceLocation.fromNamespaceAndPath(ChickensRandomThings.MOD_ID,
            "holy_withdrawal");

    public static boolean inGolden(LivingEntity e)
    {
        return BloodInteractions.enabled(true) && e.getFluidTypeHeight(ModFluids.GOLDEN_TYPE.get()) > 0;
    }

    public static void heal(LivingEntity e)
    {
        if (!e.level().isClientSide && BloodInteractions.enabled(true) && e.tickCount % 50 == 0
                && e.getHealth() < e.getMaxHealth() && !Objects.equals(LAST_HEAL.get(e), e.tickCount))
        {
            LAST_HEAL.put(e, e.tickCount);
            e.heal(1);
        }
    }

    @SubscribeEvent
    public static void breathe(LivingBreatheEvent event)
    {
        if (event.getEntity().getEyeInFluidType() == ModFluids.GOLDEN_TYPE.get())
        {
            event.setCanBreathe(true);
            event.setRefillAirAmount(event.getEntity().getMaxAirSupply());
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void expired(MobEffectEvent.Expired event)
    {
        var effect = event.getEffectInstance();
        if (!event.getEntity().level().isClientSide && !event.isCanceled() && effect != null
                && effect.is(ModMobEffects.REGENERATION) && inGolden(event.getEntity()))
        {
            event.getEntity().getPersistentData().putInt(NEXT, Math.min(3, effect.getAmplifier() + 1) + 1);
        }
    }

    @SubscribeEvent
    public static void tick(EntityTickEvent.Post event)
    {
        if (event.getEntity() instanceof LivingEntity e && e.isAlive())
        {
            if (e.level().isClientSide)
            {
                // Attack damage is not a synced attribute; mirror the owned modifiers for
                // client prediction/UI.
                if (BloodInteractions.enabled(true) && e.hasEffect(ModMobEffects.ADDICTION) && !inGolden(e))
                {
                    withdrawal(e.getAttributes());
                }
                else
                {
                    clearWithdrawal(e.getAttributes());
                }
            }
            else
            {
                update(e);
            }
        }
    }

    public static void update(LivingEntity e)
    {
        var data = e.getPersistentData();
        if (!BloodInteractions.enabled(true))
        {
            data.remove(NEXT);
            data.remove(INSIDE);
            e.removeEffect(ModMobEffects.REGENERATION);
            e.removeEffect(ModMobEffects.ADDICTION);
            clearWithdrawal(e.getAttributes());
            return;
        }
        boolean inside = inGolden(e);
        int next = data.getInt(NEXT) - 1;
        data.remove(NEXT);
        if (inside && next >= 0 && !e.hasEffect(ModMobEffects.ADDICTION) && !e.hasEffect(ModMobEffects.REGENERATION))
        {
            if (next >= 3)
            {
                e.addEffect(new MobEffectInstance(ModMobEffects.ADDICTION, 600, 0, false, false, true));
            }
            else
            {
                e.addEffect(new MobEffectInstance(ModMobEffects.REGENERATION, 100, next, false, false, true));
            }
        }
        var addiction = e.getEffect(ModMobEffects.ADDICTION);
        if (addiction != null)
        {
            if (inside)
            {
                clearWithdrawal(e.getAttributes());
                if (addiction.getDuration() < 580)
                {
                    e.addEffect(new MobEffectInstance(ModMobEffects.ADDICTION, 600, 0, false, false, true));
                }
                heal(e);
            }
            else
            {
                if (data.getBoolean(INSIDE))
                {
                    e.addEffect(new MobEffectInstance(ModMobEffects.ADDICTION, 600, 0, false, false, true));
                }
                withdrawal(e.getAttributes());
            }
        }
        else
        {
            clearWithdrawal(e.getAttributes());
            if (inside && !e.hasEffect(ModMobEffects.REGENERATION))
            {
                e.addEffect(new MobEffectInstance(ModMobEffects.REGENERATION, 100, 0, false, false, true));
            }
        }
        if (inside && e.hasEffect(ModMobEffects.ADDICTION))
        {
            data.putBoolean(INSIDE, true);
        }
        else
        {
            data.remove(INSIDE);
        }
    }

    private static void withdrawal(AttributeMap attributes)
    {
        var speed = attributes.getInstance(Attributes.MOVEMENT_SPEED);
        var attack = attributes.getInstance(Attributes.ATTACK_DAMAGE);
        if (speed != null && !speed.hasModifier(WITHDRAWAL))
        {
            speed.addTransientModifier(
                    new AttributeModifier(WITHDRAWAL, -.15, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
        if (attack != null && !attack.hasModifier(WITHDRAWAL))
        {
            attack.addTransientModifier(new AttributeModifier(WITHDRAWAL, -4, AttributeModifier.Operation.ADD_VALUE));
        }
    }

    public static void clearWithdrawal(AttributeMap attributes)
    {
        for (var type : List.of(Attributes.MOVEMENT_SPEED, Attributes.ATTACK_DAMAGE))
        {
            var attr = attributes.getInstance(type);
            if (attr != null)
            {
                attr.removeModifier(WITHDRAWAL);
            }
        }
    }

    private BloodLogic()
    {
    }
}
