package com.chicken.randomthings.blood;

import com.chicken.randomthings.config.Feature;
import com.chicken.randomthings.registry.ModBlocks;
import com.chicken.randomthings.registry.ModFluids;
import com.chicken.randomthings.registry.ModItems;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.DispenserBlock;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.fluids.FluidInteractionRegistry;

public final class BloodInteractions
{

    public static boolean enabled(boolean golden)
    {
        return (golden ? Feature.GOLDEN_BLOOD : Feature.BLOOD).isEnabled();
    }

    public static void register(IEventBus bus)
    {
        bus.addListener(BloodInteractions::setup);
    }

    private static void setup(FMLCommonSetupEvent event)
    {
        event.enqueueWork(() ->
        {
            for (boolean golden : new boolean[] { false, true })
            {
                // Native fluid interactions check sides and above. Also check below so a
                // blood source/stream on lava hardens before either fluid can spread.
                FluidInteractionRegistry.addInteraction((golden ? ModFluids.GOLDEN_TYPE : ModFluids.BLOOD_TYPE).get(),
                        new FluidInteractionRegistry.InteractionInformation(
                                (level, pos, neighbor, state) -> !level.isClientSide && enabled(golden)
                                        && (level.getFluidState(neighbor).is(FluidTags.LAVA)
                                                || level.getFluidState(pos.below()).is(FluidTags.LAVA)),
                                (golden ? ModBlocks.COAGULATED_GOLDEN_BLOOD : ModBlocks.COAGULATED_BLOOD).get()
                                        .defaultBlockState()));
            }
            var behavior = DispenserBlock.DISPENSER_REGISTRY.get(Items.WATER_BUCKET);
            DispenserBlock.registerBehavior(ModItems.BLOOD_BUCKET.get(), behavior);
            DispenserBlock.registerBehavior(ModItems.GOLDEN_BUCKET.get(), behavior);
        });
    }

    private BloodInteractions()
    {
    }
}
