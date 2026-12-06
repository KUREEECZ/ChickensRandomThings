package com.chicken.randomthings.client;

import com.chicken.randomthings.ChickensRandomThings;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

public final class SimpleLightColors {
    private SimpleLightColors() {}
    public static void blocks(RegisterColorHandlersEvent.Block event) {
        ChickensRandomThings.SIMPLE_LIGHTS.forEach((color, block) -> event.register(
                (state, level, pos, tint) -> color.getTextureDiffuseColor(), block.get()));
    }
    public static void items(RegisterColorHandlersEvent.Item event) {
        ChickensRandomThings.SIMPLE_LIGHTS.forEach((color, block) -> event.register(
                (stack, tint) -> color.getTextureDiffuseColor(), block.get()));
    }
}
