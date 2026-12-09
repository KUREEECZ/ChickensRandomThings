package com.chicken.randomthings.compat;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameRules;
import net.neoforged.fml.ModList;

/** Keeps optional inventory APIs out of classes loaded without those mods. */
public final class SoulboundAccessories
{
    private SoulboundAccessories()
    {
    }

    public static void duringDeath(ServerPlayer player, Runnable death)
    {
        if (ModList.get().isLoaded("curios"))
        {
            CuriosSoulbound.duringDeath(player, death);
        }
        else
        {
            death.run();
        }
    }

    public static void afterClone(ServerPlayer player, ServerPlayer original, boolean keepEverything)
    {
        if (ModList.get().isLoaded("curios") && !keepEverything && !original.isSpectator()
                && !original.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY))
        {
            // Finish after every Clone listener, including grave inventory restores.
            CuriosSoulbound.finishClone(original, player);
        }
    }
}
