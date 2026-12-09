package com.chicken.randomthings.mixin.client;

import com.chicken.randomthings.client.sign.MetalSignModel;
import com.chicken.randomthings.client.sign.StyledSignModels;
import com.chicken.randomthings.sign.MetalSignBlock;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;
import net.minecraft.client.gui.screens.inventory.SignEditScreen;
import net.minecraft.world.level.block.state.properties.WoodType;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractSignEditScreen.class)
public abstract class MetalSignEditorMixin
{

    @Shadow
    @Final
    protected WoodType woodType;

    @Inject(method = "renderSignText", at = @At("HEAD"))
    private void offsetMetalEditorText(GuiGraphics graphics, CallbackInfo callback)
    {
        float depth = woodType == MetalSignBlock.MATERIAL ? MetalSignModel.EXTRA_DEPTH
                : StyledSignModels.extraDepth(woodType);
        if (depth != 0)
        {
            // The editor uses its own model scale and text plane, separate from the world
            // renderer.
            graphics.pose().translate(0, 0, depth * SignEditScreen.MAGIC_SCALE_NUMBER / 16);
        }
    }
}
