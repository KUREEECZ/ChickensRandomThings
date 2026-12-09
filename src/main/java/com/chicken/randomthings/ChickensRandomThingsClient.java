package com.chicken.randomthings;

import com.chicken.randomthings.client.SkyCapture;
import com.chicken.randomthings.client.ColorCubeCapture;
import com.chicken.randomthings.client.SimpleLightColors;
import com.chicken.randomthings.client.ScrapingScreen;
import com.chicken.randomthings.client.MetalSignModel;
import com.chicken.randomthings.client.StyledSignModels;
import com.chicken.randomthings.client.WindowBlockRenderer;
import com.chicken.randomthings.client.WindowRenderTypes;
import com.chicken.randomthings.client.emitter.EmitterParticles;
import com.chicken.randomthings.client.emitter.EmitterScreen;
import com.chicken.randomthings.client.emitter.EmitterRenderer;
import com.chicken.randomthings.client.emitter.EmitterShaders;
import com.chicken.randomthings.emitter.EmitterBlockEntity;
import com.chicken.randomthings.emitter.EmitterNetwork;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = ChickensRandomThings.MODID, dist = Dist.CLIENT)
public class ChickensRandomThingsClient {
    public ChickensRandomThingsClient(IEventBus modEventBus) {
        modEventBus.addListener(com.chicken.randomthings.client.BloodClient::extensions);
        modEventBus.addListener(com.chicken.randomthings.client.BloodClient::setup);
        NeoForge.EVENT_BUS.addListener(com.chicken.randomthings.client.BloodClient::overlay);
        modEventBus.addListener(com.chicken.randomthings.client.toybox.ToyboxArt::registerShaders);
        com.chicken.randomthings.toybox.ToyboxNetwork.clientOpen = com.chicken.randomthings.client.toybox.ToyboxScreen::open;
        com.chicken.randomthings.toybox.ToyboxNetwork.clientProgress = com.chicken.randomthings.client.toybox.ToyboxScreen::progress;
        modEventBus.addListener(ScrapingScreen::register);
        modEventBus.addListener(MetalSignModel::register);
        modEventBus.addListener(StyledSignModels::register);
        modEventBus.addListener(StyledSignModels::setup);
        modEventBus.addListener(StyledSignModels::renderTypes);
        modEventBus.addListener(SimpleLightColors::blocks);
        modEventBus.addListener(SimpleLightColors::items);
        modEventBus.addListener(WindowBlockRenderer::register);
        modEventBus.addListener(EmitterRenderer::register);
        modEventBus.addListener(EmitterShaders::register);
        modEventBus.addListener(com.chicken.randomthings.client.GatePartRenderer::register);
        com.chicken.randomthings.gate.GateNetwork.clientOpener = com.chicken.randomthings.client.GateScreen::open;
        EmitterBlockEntity.clientTick = EmitterParticles::emit;
        EmitterNetwork.clientOpener = EmitterScreen::open;
        EmitterNetwork.clientResult = EmitterScreen::acknowledge;
        NeoForge.EVENT_BUS.addListener(EmitterParticles::onTick);
        NeoForge.EVENT_BUS.addListener(EmitterParticles::logout);
        modEventBus.addListener(WindowRenderTypes::registerShaders);
        modEventBus.addListener(ColorCubeCapture::registerShaders);
        NeoForge.EVENT_BUS.addListener(SkyCapture::afterSky);
        NeoForge.EVENT_BUS.addListener(WindowRenderTypes::updateWindowView);
        NeoForge.EVENT_BUS.addListener(ColorCubeCapture::afterSky);
        NeoForge.EVENT_BUS.addListener(SkyCapture::onLogout);
        NeoForge.EVENT_BUS.addListener(WindowRenderTypes::onLogout);
        NeoForge.EVENT_BUS.addListener(ColorCubeCapture::onLogout);
    }
}
