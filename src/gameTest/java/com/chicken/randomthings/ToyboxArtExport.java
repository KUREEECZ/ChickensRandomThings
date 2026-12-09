package com.chicken.randomthings;

import com.chicken.randomthings.client.toybox.ToyboxArt;
import com.chicken.randomthings.client.toybox.ToyboxIcons;
import com.chicken.randomthings.registry.ModItems;
import com.chicken.randomthings.toybox.ToyboxSection;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexSorting;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;

/**
 * Development-only exports of the native game models and the screen's actual
 * blank artwork.
 */
public final class ToyboxArtExport
{

    public static void export()
    {
        String directory = System.getProperty("chickensrandomthings.toyboxArtOutput", "");
        if (directory.isBlank())
        {
            return;
        }
        var output = Path.of(directory);
        try
        {
            Files.createDirectories(output);
            for (var section : ToyboxSection.values())
            {
                render(output.resolve(section.id() + ".png"), 128, 128,
                        g -> ToyboxIcons.toy(g, section.icon(), 64, 64, 112, 0));
            }
            render(output.resolve("toybox-item.png"), 128, 128,
                    g -> ToyboxIcons.toy(g, new ItemStack(ModItems.TOYBOX.get()), 64, 64, 112, 0));
            render(output.resolve("guide-background.png"), 700, 430, g -> ToyboxArt.guide(g, 0, 0, 700, 430));
            render(output.resolve("toy-reference-sheet.png"), 512, 256, g ->
            {
                g.fill(0, 0, 512, 256, ToyboxArt.PAPER);
                var client = Minecraft.getInstance();
                for (var section : ToyboxSection.values())
                {
                    int x = 64 + section.ordinal() % 4 * 128;
                    int y = 58 + section.ordinal() / 4 * 128;
                    ToyboxIcons.toy(g, section.icon(), x, y, 88, 0);
                    g.drawString(client.font, section.title(), x - client.font.width(section.title()) / 2, y + 49,
                            0xFF24211D, false);
                }
            });
            System.out.println("Toybox paint-over references exported to " + output);
        }
        catch (IOException e)
        {
            throw new UncheckedIOException(e);
        }
    }

    private static void render(Path path, int width, int height, Consumer<GuiGraphics> draw) throws IOException
    {
        // Never repaint references the artist has already edited.
        if (Files.exists(path))
        {
            return;
        }
        var client = Minecraft.getInstance();
        var projection = new Matrix4f(RenderSystem.getProjectionMatrix());
        var modelView = RenderSystem.getModelViewStack();
        modelView.pushMatrix();
        var target = new TextureTarget(width, height, true, Minecraft.ON_OSX);
        try
        {
            target.setClearColor(0, 0, 0, 0);
            target.clear(Minecraft.ON_OSX);
            target.bindWrite(true);
            RenderSystem.setProjectionMatrix(new Matrix4f().setOrtho(0, width, height, 0, 1000, 21000),
                    VertexSorting.ORTHOGRAPHIC_Z);
            modelView.identity().translate(0, 0, -11000);
            RenderSystem.applyModelViewMatrix();
            RenderSystem.disableScissor();
            RenderSystem.setShaderColor(1, 1, 1, 1);
            var g = new GuiGraphics(client, client.renderBuffers().bufferSource());
            draw.accept(g);
            g.flush();
            // Screenshot.takeScreenshot makes alpha opaque. Preserve it for paint-over
            // sprites.
            try (var pixels = new NativeImage(width, height, false))
            {
                RenderSystem.bindTexture(target.getColorTextureId());
                pixels.downloadTexture(0, false);
                pixels.flipY();
                pixels.writeToFile(path);
            }
        }
        finally
        {
            target.destroyBuffers();
            client.getMainRenderTarget().bindWrite(true);
            modelView.popMatrix();
            RenderSystem.applyModelViewMatrix();
            RenderSystem.setProjectionMatrix(projection, VertexSorting.ORTHOGRAPHIC_Z);
            RenderSystem.setShaderColor(1, 1, 1, 1);
            RenderSystem.enableDepthTest();
        }
    }

    private ToyboxArtExport()
    {
    }
}
