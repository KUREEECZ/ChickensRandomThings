package com.chicken.randomthings.mixin.client;

import com.chicken.randomthings.client.sign.HologramSignModel;
import com.chicken.randomthings.sign.SignStyle;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;
import net.minecraft.client.gui.screens.inventory.SignEditScreen;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SignEditScreen.class)
public abstract class HologramSignEditorScanMixin extends AbstractSignEditScreen
{

    protected HologramSignEditorScanMixin(SignBlockEntity sign, boolean front, boolean filtered)
    {
        super(sign, front, filtered);
    }

    @Inject(method = "renderSignBackground", at = @At("TAIL"))
    private void hologramEditorScan(GuiGraphics graphics, BlockState state, CallbackInfo callback)
    {
        if (woodType == SignStyle.HOLOGRAM.material())
        {
            HologramSignModel.renderScan(graphics.pose(), graphics.bufferSource());
        }
    }
}
