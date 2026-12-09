package com.chicken.randomthings.blood;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.fluids.FluidType;

public final class BloodFluidType extends FluidType
{

    private final boolean golden;

    public BloodFluidType(boolean golden)
    {
        super(Properties.create()
                .descriptionId("fluid_type.chickensrandomthings." + (golden ? "golden_blood" : "blood")).density(1600)
                .viscosity(6000).temperature(300).motionScale(.007).fallDistanceModifier(0).canExtinguish(true)
                .canHydrate(false).canConvertToSource(false).canDrown(!golden)
                .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY));
        this.golden = golden;
    }

    @Override
    public boolean canDrownIn(LivingEntity entity)
    {
        return !golden && BloodInteractions.enabled(false);
    }

    @Override
    public boolean move(FluidState state, LivingEntity entity, Vec3 travel, double gravity)
    {
        if (!BloodInteractions.enabled(golden))
        {
            return false;
        }
        double oldY = entity.getY();
        entity.moveRelative(.02F, travel);
        entity.move(MoverType.SELF, entity.getDeltaMovement());
        if (entity.getFluidTypeHeight(this) <= entity.getFluidJumpThreshold())
        {
            entity.setDeltaMovement(entity.getDeltaMovement().multiply(.5, .8, .5));
            entity.setDeltaMovement(entity.getFluidFallingAdjustedMovement(gravity, entity.getDeltaMovement().y <= 0,
                    entity.getDeltaMovement()));
        }
        else
        {
            entity.setDeltaMovement(entity.getDeltaMovement().scale(.5));
        }
        if (gravity != 0)
        {
            entity.setDeltaMovement(entity.getDeltaMovement().add(0, -gravity / 4, 0));
        }
        var velocity = entity.getDeltaMovement();
        if (entity.horizontalCollision && entity.isFree(velocity.x, velocity.y + .6 - entity.getY() + oldY, velocity.z))
        {
            entity.setDeltaMovement(velocity.x, .3, velocity.z);
        }
        entity.resetFallDistance();
        return true;
    }
}
