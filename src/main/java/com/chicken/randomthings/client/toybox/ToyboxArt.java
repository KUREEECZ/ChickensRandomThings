package com.chicken.randomthings.client.toybox;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import java.io.IOException;
import java.io.UncheckedIOException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;

/**
 * Authored box with a stretchable floor; floor bounds also drive toys, slots
 * and clipping.
 */
public final class ToyboxArt
{

    public static final int PAPER = 0xFFBA844C;
    public static final int FRAME = 48;
    public static final int IMAGE_W = 700;
    public static final int IMAGE_H = 430;
    public static final int FLOOR_X = 160;
    public static final int FLOOR_Y = 122;
    public static final int FLOOR_W = 380;
    public static final int FLOOR_H = 186;
    public static final ResourceLocation BOX = ResourceLocation.fromNamespaceAndPath("chickensrandomthings",
            "textures/gui/toybox/box-background.png");
    private static ShaderInstance outlineShader;

    public static ShaderInstance outlineShader()
    {
        return outlineShader;
    }

    public static void registerShaders(RegisterShadersEvent event)
    {
        try
        {
            event.registerShader(new ShaderInstance(event.getResourceProvider(),
                    ResourceLocation.fromNamespaceAndPath("chickensrandomthings", "toybox_outline"),
                    DefaultVertexFormat.POSITION_TEX_COLOR), shader -> outlineShader = shader);
        }
        catch (IOException e)
        {
            throw new UncheckedIOException(e);
        }
    }

    public static void box(GuiGraphics g, int left, int top, int width, int height)
    {
        int[] sx = { 0, FLOOR_X, FLOOR_X + FLOOR_W, IMAGE_W };
        int[] sy = { 0, FLOOR_Y, FLOOR_Y + FLOOR_H, IMAGE_H };
        int[] dx = { left, left + FRAME, left + width - FRAME, left + width };
        int[] dy = { top, top + FRAME, top + height - FRAME, top + height };
        g.flush();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        for (int row = 0; row < 3; row++)
        {
            for (int column = 0; column < 3; column++)
            {
                g.blit(BOX, dx[column], dy[row], dx[column + 1] - dx[column], dy[row + 1] - dy[row], sx[column],
                        sy[row], sx[column + 1] - sx[column], sy[row + 1] - sy[row], IMAGE_W, IMAGE_H);
            }
        }
        RenderSystem.disableBlend();
        // The silhouette's inner pass restores the exact painted floor, including
        // seams.
        if (outlineShader != null)
        {
            var client = Minecraft.getInstance();
            float scale = (float) client.getWindow().getGuiScale();
            outlineShader.safeGetUniform("FloorRect").set((left + FRAME) * scale / client.getWindow().getWidth(),
                    (top + FRAME) * scale / client.getWindow().getHeight(),
                    (width - FRAME * 2) * scale / client.getWindow().getWidth(),
                    (height - FRAME * 2) * scale / client.getWindow().getHeight());
            outlineShader.safeGetUniform("FloorUVRect").set(FLOOR_X / (float) IMAGE_W, FLOOR_Y / (float) IMAGE_H,
                    FLOOR_W / (float) IMAGE_W, FLOOR_H / (float) IMAGE_H);
            RenderSystem.setShaderTexture(1, BOX);
        }
    }

    public static void guide(GuiGraphics g, int left, int top, int width, int height)
    {
        g.fill(left - 2, top + 3, left + width + 3, top + height + 3, 0x75000000);
        g.fill(left, top, left + width, top + height, 0xFFF2E5C9);
        g.renderOutline(left, top, width, height, 0xFF8F6A42);
    }

    private ToyboxArt()
    {
    }
}
