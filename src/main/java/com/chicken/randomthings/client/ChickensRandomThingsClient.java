package com.chicken.randomthings.client;

import com.chicken.randomthings.ChickensRandomThings;
import com.chicken.randomthings.client.blood.BloodClient;
import com.chicken.randomthings.client.emitter.EmitterParticles;
import com.chicken.randomthings.client.emitter.EmitterRenderer;
import com.chicken.randomthings.client.emitter.EmitterScreen;
import com.chicken.randomthings.client.emitter.EmitterShaders;
import com.chicken.randomthings.client.gate.GatePartRenderer;
import com.chicken.randomthings.client.gate.GateScreen;
import com.chicken.randomthings.client.light.SimpleLightColors;
import com.chicken.randomthings.client.scraping.ScrapingScreen;
import com.chicken.randomthings.client.sign.MetalSignModel;
import com.chicken.randomthings.client.sign.StyledSignModels;
import com.chicken.randomthings.client.toybox.ToyboxArt;
import com.chicken.randomthings.client.toybox.ToyboxScreen;
import com.chicken.randomthings.client.window.ColorCubeCapture;
import com.chicken.randomthings.client.window.SkyCapture;
import com.chicken.randomthings.client.window.ShaderPackWindowRenderer;
import com.chicken.randomthings.client.window.WindowBlockRenderer;
import com.chicken.randomthings.client.window.WindowRenderTypes;
import com.chicken.randomthings.emitter.EmitterBlockEntity;
import com.chicken.randomthings.emitter.EmitterNetwork;
import com.chicken.randomthings.gate.GateNetwork;
import com.chicken.randomthings.toybox.ToyboxNetwork;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = ChickensRandomThings.MOD_ID, dist = Dist.CLIENT)
public class ChickensRandomThingsClient
{

    public ChickensRandomThingsClient(IEventBus modEventBus)
    {
        modEventBus.addListener(BloodClient::extensions);
        modEventBus.addListener(BloodClient::setup);
        NeoForge.EVENT_BUS.addListener(BloodClient::overlay);
        modEventBus.addListener(ToyboxArt::registerShaders);
        ToyboxNetwork.clientOpen = ToyboxScreen::open;
        ToyboxNetwork.clientProgress = ToyboxScreen::progress;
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
        modEventBus.addListener(GatePartRenderer::register);
        GateNetwork.clientOpener = GateScreen::open;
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
        NeoForge.EVENT_BUS.addListener(SkyCapture::afterLevel);
        NeoForge.EVENT_BUS.addListener(ShaderPackWindowRenderer::afterLevel);
        NeoForge.EVENT_BUS.addListener(SkyCapture::onLogout);
        NeoForge.EVENT_BUS.addListener(WindowRenderTypes::onLogout);
        NeoForge.EVENT_BUS.addListener(ColorCubeCapture::onLogout);
        NeoForge.EVENT_BUS.addListener(ShaderPackWindowRenderer::onLogout);
    }
}
