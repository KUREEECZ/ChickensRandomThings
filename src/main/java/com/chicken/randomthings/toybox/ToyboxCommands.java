package com.chicken.randomthings.toybox;

import com.chicken.randomthings.ChickensRandomThings;
import com.chicken.randomthings.config.Feature;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

@EventBusSubscriber(modid = ChickensRandomThings.MOD_ID)
public final class ToyboxCommands
{

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event)
    {
        // Only changes the caller's guide progress; no operator permission or target
        // selector.
        event.getDispatcher().register(Commands.literal("toybox").requires(source -> Feature.TOYBOX.isEnabled())
                .then(Commands.literal("shuffle").executes(context ->
                {
                    var player = context.getSource().getPlayerOrException();
                    ToyboxNetwork.shuffle(player);
                    context.getSource().sendSuccess(() -> Component.translatable("toybox.shuffled"), false);
                    return 1;
                })));
    }
}
