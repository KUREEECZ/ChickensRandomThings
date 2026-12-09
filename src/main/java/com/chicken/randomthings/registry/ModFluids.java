package com.chicken.randomthings.registry;

import com.chicken.randomthings.ChickensRandomThings;
import com.chicken.randomthings.blood.BloodFluid;
import com.chicken.randomthings.blood.BloodFluidType;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Deferred registration of the mod's fluids and fluid types.
 */
public final class ModFluids
{

    public static final DeferredRegister<FluidType> TYPES = DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES,
            ChickensRandomThings.MOD_ID);
    public static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID,
            ChickensRandomThings.MOD_ID);
    public static final DeferredHolder<FluidType, BloodFluidType> BLOOD_TYPE = TYPES.register("blood",
            () -> new BloodFluidType(false));
    public static final DeferredHolder<FluidType, BloodFluidType> GOLDEN_TYPE = TYPES.register("golden_blood",
            () -> new BloodFluidType(true));
    public static final DeferredHolder<Fluid, BloodFluid> BLOOD = FLUIDS.register("blood",
            () -> new BloodFluid(false, true));
    public static final DeferredHolder<Fluid, BloodFluid> FLOWING_BLOOD = FLUIDS.register("flowing_blood",
            () -> new BloodFluid(false, false));
    public static final DeferredHolder<Fluid, BloodFluid> GOLDEN = FLUIDS.register("golden_blood",
            () -> new BloodFluid(true, true));
    public static final DeferredHolder<Fluid, BloodFluid> FLOWING_GOLDEN = FLUIDS.register("flowing_golden_blood",
            () -> new BloodFluid(true, false));

    private ModFluids()
    {
    }

    public static BaseFlowingFluid.Properties properties(boolean gold)
    {
        return new BaseFlowingFluid.Properties(gold ? GOLDEN_TYPE : BLOOD_TYPE, gold ? GOLDEN : BLOOD,
                gold ? FLOWING_GOLDEN : FLOWING_BLOOD).block(gold ? ModBlocks.GOLDEN_BLOCK : ModBlocks.BLOOD_BLOCK)
                .bucket(gold ? ModItems.GOLDEN_BUCKET : ModItems.BLOOD_BUCKET).tickRate(30).levelDecreasePerBlock(1)
                .slopeFindDistance(4).explosionResistance(100);
    }
}
