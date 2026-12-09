package com.chicken.randomthings.blood;

import com.chicken.randomthings.ChickensRandomThings;
import com.chicken.randomthings.config.Feature;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.material.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.fluids.FluidInteractionRegistry;
import net.minecraft.tags.FluidTags;
import net.neoforged.neoforge.registries.*;

public final class BloodContent {
    public static final DeferredRegister<FluidType> TYPES=DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES,ChickensRandomThings.MODID);
    public static final DeferredRegister<Fluid> FLUIDS=DeferredRegister.create(Registries.FLUID,ChickensRandomThings.MODID);
    public static final DeferredHolder<FluidType,BloodFluidType> BLOOD_TYPE=TYPES.register("blood",() -> new BloodFluidType(false));
    public static final DeferredHolder<FluidType,BloodFluidType> GOLDEN_TYPE=TYPES.register("golden_blood",() -> new BloodFluidType(true));
    public static final DeferredHolder<Fluid,BloodFluid> BLOOD=FLUIDS.register("blood",() -> new BloodFluid(false,true));
    public static final DeferredHolder<Fluid,BloodFluid> FLOWING_BLOOD=FLUIDS.register("flowing_blood",() -> new BloodFluid(false,false));
    public static final DeferredHolder<Fluid,BloodFluid> GOLDEN=FLUIDS.register("golden_blood",() -> new BloodFluid(true,true));
    public static final DeferredHolder<Fluid,BloodFluid> FLOWING_GOLDEN=FLUIDS.register("flowing_golden_blood",() -> new BloodFluid(true,false));
    public static final DeferredBlock<BloodLiquidBlock> BLOOD_BLOCK=ChickensRandomThings.BLOCKS.register("blood",() -> new BloodLiquidBlock(false));
    public static final DeferredBlock<BloodLiquidBlock> GOLDEN_BLOCK=ChickensRandomThings.BLOCKS.register("golden_blood",() -> new BloodLiquidBlock(true));
    public static final DeferredBlock<Block> COAGULATED_BLOOD=coagulated("coagulated_blood",false);
    public static final DeferredBlock<Block> COAGULATED_GOLDEN_BLOOD=coagulated("coagulated_golden_blood",true);
    public static final DeferredItem<BloodBucketItem> BLOOD_BUCKET=ChickensRandomThings.ITEMS.register("blood_bucket",() -> new BloodBucketItem(false));
    public static final DeferredItem<BloodBucketItem> GOLDEN_BUCKET=ChickensRandomThings.ITEMS.register("golden_blood_bucket",() -> new BloodBucketItem(true));
    public static boolean enabled(boolean golden) { return (golden?Feature.GOLDEN_BLOOD:Feature.BLOOD).isEnabled(); }
    private static DeferredBlock<Block> coagulated(String name,boolean golden) {
        var block=ChickensRandomThings.BLOCKS.register(name,() -> new Block(Block.Properties.of()
                .mapColor(golden?MapColor.GOLD:MapColor.COLOR_RED).strength(1.5F,6).sound(SoundType.BASALT).requiresCorrectToolForDrops()));
        ChickensRandomThings.ITEMS.registerSimpleBlockItem(name,block);
        return block;
    }
    static BaseFlowingFluid.Properties properties(boolean gold) {
        return new BaseFlowingFluid.Properties(gold?GOLDEN_TYPE:BLOOD_TYPE,gold?GOLDEN:BLOOD,gold?FLOWING_GOLDEN:FLOWING_BLOOD)
                .block(gold?GOLDEN_BLOCK:BLOOD_BLOCK).bucket(gold?GOLDEN_BUCKET:BLOOD_BUCKET).tickRate(30).levelDecreasePerBlock(1).slopeFindDistance(4).explosionResistance(100);
    }
    public static void register(IEventBus bus) {
        TYPES.register(bus); FLUIDS.register(bus); HolyEffects.EFFECTS.register(bus);
        bus.addListener(BloodContent::setup);
    }
    private static void setup(net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            for(boolean golden:new boolean[]{false,true}) {
                // Native fluid interactions check sides and above. Also check below so a
                // blood source/stream on lava hardens before either fluid can spread.
                FluidInteractionRegistry.addInteraction((golden?GOLDEN_TYPE:BLOOD_TYPE).get(),new FluidInteractionRegistry.InteractionInformation(
                        (level,pos,neighbor,state) -> !level.isClientSide && enabled(golden)
                                && (level.getFluidState(neighbor).is(FluidTags.LAVA) || level.getFluidState(pos.below()).is(FluidTags.LAVA)),
                        (golden?COAGULATED_GOLDEN_BLOOD:COAGULATED_BLOOD).get().defaultBlockState()));
            }
            var behavior=DispenserBlock.DISPENSER_REGISTRY.get(Items.WATER_BUCKET);
            DispenserBlock.registerBehavior(BLOOD_BUCKET.get(),behavior); DispenserBlock.registerBehavior(GOLDEN_BUCKET.get(),behavior);
        });
    }
    private BloodContent() {}
}
