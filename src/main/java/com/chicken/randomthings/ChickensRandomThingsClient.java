package com.chicken.randomthings;

import com.chicken.randomthings.client.SkyCapture;
import com.chicken.randomthings.client.WindowBlockRenderer;
import com.chicken.randomthings.client.WindowRenderTypes;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = ChickensRandomThings.MODID, dist = Dist.CLIENT)
public class ChickensRandomThingsClient {
    public ChickensRandomThingsClient(IEventBus modEventBus) {
        modEventBus.addListener(WindowBlockRenderer::register);
        modEventBus.addListener(WindowRenderTypes::registerShaders);
        NeoForge.EVENT_BUS.addListener(SkyCapture::afterSky);
        NeoForge.EVENT_BUS.addListener(WindowRenderTypes::updateOceanView);
        NeoForge.EVENT_BUS.addListener(SkyCapture::onLogout);
        NeoForge.EVENT_BUS.addListener(WindowRenderTypes::onLogout);
    }
}
