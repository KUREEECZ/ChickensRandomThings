package com.chicken.randomthings;

import com.chicken.randomthings.blood.BloodInteractions;
import com.chicken.randomthings.config.FeatureConfig;
import com.chicken.randomthings.config.FeatureCreativeTabs;
import com.chicken.randomthings.emitter.EmitterNetwork;
import com.chicken.randomthings.gate.GateNetwork;
import com.chicken.randomthings.registry.ModBlockEntities;
import com.chicken.randomthings.registry.ModBlocks;
import com.chicken.randomthings.registry.ModCreativeTabs;
import com.chicken.randomthings.registry.ModFluids;
import com.chicken.randomthings.registry.ModItems;
import com.chicken.randomthings.registry.ModMenuTypes;
import com.chicken.randomthings.registry.ModMobEffects;
import com.chicken.randomthings.toybox.ToyboxNetwork;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;

@Mod(ChickensRandomThings.MOD_ID)
public class ChickensRandomThings
{

    public static final String MOD_ID = "chickensrandomthings";

    public ChickensRandomThings(IEventBus modEventBus, ModContainer container)
    {
        container.registerConfig(ModConfig.Type.SERVER, FeatureConfig.SPEC, FeatureConfig.FILE_NAME);
        ModBlocks.BLOCKS.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        ModMenuTypes.MENUS.register(modEventBus);
        ModCreativeTabs.CREATIVE_TABS.register(modEventBus);
        ModFluids.TYPES.register(modEventBus);
        ModFluids.FLUIDS.register(modEventBus);
        ModMobEffects.EFFECTS.register(modEventBus);
        BloodInteractions.register(modEventBus);
        modEventBus.addListener(EventPriority.LOWEST, FeatureCreativeTabs::filter);
        modEventBus.addListener(EmitterNetwork::register);
        modEventBus.addListener(GateNetwork::register);
        modEventBus.addListener(ToyboxNetwork::register);
    }
}
