package com.chicken.randomthings;

import com.chicken.randomthings.client.sign.HologramSignModel;
import com.chicken.randomthings.registry.ModBlocks;
import com.chicken.randomthings.registry.ModItems;
import com.chicken.randomthings.sign.SignStyle;
import com.chicken.randomthings.sign.StyledSignBlockEntity;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.inventory.SignEditScreen;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.SignRenderer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;

/**
 * Native sign packets/editor, visible glyphs, animated GPU atlas pixels, alpha,
 * items and reload.
 */
@EventBusSubscriber(modid = ChickensRandomThings.MOD_ID, value = Dist.CLIENT)
public final class StyledSignClientSmoke
{

    private static final BlockPos FUTURE = new BlockPos(-2, 100, 2);
    private static final BlockPos HOLO = new BlockPos(2, 100, 2);
    private static int ticks;
    private static int wait;
    private static int futureRow;
    private static int holoRow;
    private static volatile boolean reloaded;

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event)
    {
        if (!Boolean.getBoolean("chickensrandomthings.styledSignSmoke"))
        {
            return;
        }
        var client = Minecraft.getInstance();
        var server = client.getSingleplayerServer();
        if (client.level == null || client.player == null || server == null)
        {
            return;
        }
        ticks++;
        if (ticks == 40)
        {
            client.options.hideGui = false;
            client.options.pauseOnLostFocus = false;
            server.execute(() ->
            {
                var level = server.overworld();
                level.setDayTime(6000);
                level.setWeatherParameters(6000, 0, false, false);
                for (int x = -7; x <= 7; x++)
                {
                    for (int z = -4; z <= 8; z++)
                    {
                        level.setBlock(new BlockPos(x, 99, z), Blocks.SMOOTH_STONE.defaultBlockState(), 3);
                        for (int y = 100; y <= 104; y++)
                        {
                            level.setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), 3);
                        }
                    }
                }
                for (int x = -4; x <= 4; x++)
                {
                    for (int y = 100; y <= 103; y++)
                    {
                        level.setBlock(new BlockPos(x, y, 4),
                                ((x + y) % 2 == 0 ? Blocks.WHITE_CONCRETE : Blocks.RED_CONCRETE).defaultBlockState(),
                                3);
                    }
                }
                var wall = new BlockPos(0, 101, 3);
                level.setBlock(wall, ModBlocks.FUTURISTIC_WALL_SIGN.get().defaultBlockState()
                        .setValue(WallSignBlock.FACING, Direction.NORTH), 3);
                ((StyledSignBlockEntity) level.getBlockEntity(wall))
                        .setText(new SignText().setMessage(1, Component.literal("Wall mount")), true);
                server.getPlayerList().getPlayers().forEach(player ->
                {
                    player.setGameMode(GameType.SURVIVAL);
                    player.getInventory().clearContent();
                    player.getInventory().selected = 0;
                    player.teleportTo(level, -1.5, 100, -.5, 0, 15);
                    player.getInventory().setItem(0, new ItemStack(ModItems.FUTURISTIC_SIGN_ITEM.get(), 2));
                    player.getInventory().setItem(1, new ItemStack(ModItems.HOLOGRAM_SIGN_ITEM.get(), 2));
                });
            });
        }
        else if (ticks == 80)
        {
            place(client, FUTURE, 0);
        }
        else if (ticks == 100)
        {
            editor(client);
            assets(client);
            type(client, "Future", "Animated box", "Four lines", "Front");
        }
        else if (ticks == 120)
        {
            textVisible(client, FUTURE, true);
            capture(client, "futuristic-editor.png");
            client.screen.onClose();
        }
        else if (ticks == 150)
        {
            require(sign(client, FUTURE).getFrontText().getMessage(0, false).getString().equals("Future"),
                    "Future front text did not synchronize");
            client.player.getInventory().selected = 8;
            capture(client, "futuristic-front.png");
            teleport(client, FUTURE, true);
        }
        else if (ticks == 180)
        {
            use(client, FUTURE, Direction.SOUTH);
        }
        else if (ticks == 200)
        {
            editor(client);
            type(client, "Back side", "Future", "Four lines", "Back");
        }
        else if (ticks == 220)
        {
            textVisible(client, FUTURE, false);
            capture(client, "futuristic-back-editor.png");
            client.screen.onClose();
        }
        else if (ticks == 250)
        {
            require(sign(client, FUTURE).getBackText().getMessage(0, false).getString().equals("Back side"),
                    "Future back text did not synchronize");
            capture(client, "futuristic-back.png");
            teleport(client, HOLO, false);
        }
        else if (ticks == 280)
        {
            place(client, HOLO, 1);
        }
        else if (ticks == 300)
        {
            editor(client);
            type(client, "Hologram", "See through", "Four lines", "Front");
        }
        else if (ticks == 320)
        {
            textVisible(client, HOLO, true);
            capture(client, "hologram-editor.png");
            client.screen.onClose();
        }
        else if (ticks == 350)
        {
            require(sign(client, HOLO).getFrontText().getMessage(0, false).getString().equals("Hologram"),
                    "Hologram front text did not synchronize");
            client.player.getInventory().selected = 8;
            capture(client, "hologram-front.png");
            teleport(client, HOLO, true);
        }
        else if (ticks == 380)
        {
            use(client, HOLO, Direction.SOUTH);
        }
        else if (ticks == 400)
        {
            editor(client);
            type(client, "Back side", "Hologram", "See through", "Back");
        }
        else if (ticks == 420)
        {
            textVisible(client, HOLO, false);
            capture(client, "hologram-back-editor.png");
            client.screen.onClose();
        }
        else if (ticks == 450)
        {
            require(sign(client, HOLO).getBackText().getMessage(0, false).getString().equals("Back side"),
                    "Hologram back text did not synchronize");
            capture(client, "hologram-back.png");
            futureRow = scanRow(client, SignStyle.FUTURISTIC);
            holoRow = scanRow(client, SignStyle.HOLOGRAM);
        }
        else if (ticks == 460)
        {
            require(futureRow != scanRow(client, SignStyle.FUTURISTIC)
                    && holoRow != scanRow(client, SignStyle.HOLOGRAM), "Native atlas animation did not advance");
            client.reloadResourcePacks().thenRun(() -> reloaded = true);
        }
        else if (ticks == 520)
        {
            if (!reloaded)
            {
                require(++wait < 160, "Texture reload did not finish");
                ticks--;
                return;
            }
            assets(client);
            scanRow(client, SignStyle.FUTURISTIC);
            scanRow(client, SignStyle.HOLOGRAM);
            server.execute(() -> server.getPlayerList().getPlayers()
                    .forEach(player -> player.teleportTo(server.overworld(), .5, 100, -2.5, 0, 8)));
        }
        else if (ticks == 560)
        {
            capture(client, "styled-signs-gallery.png");
            client.setScreen(new InventoryScreen(client.player));
        }
        else if (ticks == 580)
        {
            capture(client, "styled-signs-inventory.png");
        }
        else if (ticks == 600)
        {
            System.out.println("Styled signs connected-client smoke passed");
            client.stop();
        }
    }

    private static void editor(Minecraft client)
    {
        require(client.screen instanceof SignEditScreen, "Native sign editor did not open");
    }

    private static StyledSignBlockEntity sign(Minecraft client, BlockPos pos)
    {
        return (StyledSignBlockEntity) client.level.getBlockEntity(pos);
    }

    private static void place(Minecraft client, BlockPos pos, int slot)
    {
        client.player.getInventory().selected = slot;
        var support = pos.below();
        client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(support).add(0, .5, 0), Direction.UP, support, false));
    }

    private static void use(Minecraft client, BlockPos pos, Direction side)
    {
        client.player.getInventory().selected = 8;
        client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos), side, pos, false));
    }

    private static void teleport(Minecraft client, BlockPos pos, boolean back)
    {
        var server = client.getSingleplayerServer();
        server.execute(() -> server.getPlayerList().getPlayers().forEach(player -> player.teleportTo(server.overworld(),
                pos.getX() + .5, 100, back ? 3.5 : -.5, back ? 180 : 0, 15)));
    }

    private static void type(Minecraft client, String... lines)
    {
        for (String line : lines)
        {
            for (char c : line.toCharArray())
            {
                client.screen.charTyped(c, 0);
            }
            client.screen.keyPressed(257, 0, 0);
        }
    }

    private static void assets(Minecraft client)
    {
        for (var style : SignStyle.values())
        {
            var material = Sheets.getSignMaterial(style.material());
            var contents = material.sprite().contents();
            require(material.renderType(RenderType::entityCutoutNoCull) == RenderType
                    .entityTranslucent(Sheets.SIGN_SHEET), "Sign material does not blend authored alpha: " + style);
            int size = style == SignStyle.FUTURISTIC ? 64 : 128;
            require(contents.name()
                    .equals(ResourceLocation.fromNamespaceAndPath(ChickensRandomThings.MOD_ID,
                            "entity/signs/" + style.getSerializedName()))
                    && contents.width() == size && contents.height() == size
                    && contents.getUniqueFrames().count() == (style == SignStyle.FUTURISTIC ? 14 : 1),
                    "Authored sprite did not load correctly: " + style);
            var stack = new ItemStack(StyledSignGameTests.item(style));
            var item = client.getItemRenderer().getModel(stack, client.level, client.player, 0);
            var quads = item.getQuads(null, null, RandomSource.create(0));
            require(quads.stream().filter(quad -> quad.getSprite().contents().name().equals(contents.name()))
                    .count() == (style == SignStyle.FUTURISTIC ? 12 : 24), "Inventory texture/model missing: " + style);
            for (boolean fabulous : new boolean[] { false, true })
            {
                require(item.getRenderTypes(stack, fabulous).stream()
                        .allMatch(type -> type == RenderType.entityTranslucent(TextureAtlas.LOCATION_BLOCKS)),
                        "Item faces are culled: " + style);
            }
        }
        var scan = HologramSignModel.scanMaterial().sprite().contents();
        require(scan.width() == 32 && scan.height() == 16 && scan.getUniqueFrames().count() == 16,
                "Plate scan animation missing");
        var hologram = client.getItemRenderer().getModel(new ItemStack(StyledSignGameTests.item(SignStyle.HOLOGRAM)),
                client.level, client.player, 0);
        require(hologram.getQuads(null, null, RandomSource.create(0)).stream()
                .filter(quad -> quad.getSprite().contents().name().equals(scan.name())).count() == 2,
                "Inventory plate scan is missing a face");
        require(Sheets.getSignMaterial(SignStyle.HOLOGRAM.material())
                .renderType(RenderType::entityCutoutNoCull) == RenderType.entityTranslucent(Sheets.SIGN_SHEET),
                "Hologram material does not blend alpha");
    }

    private static int scanRow(Minecraft client, SignStyle style)
    {
        var sprite = style == SignStyle.FUTURISTIC ? Sheets.getSignMaterial(style.material()).sprite()
                : HologramSignModel.scanMaterial().sprite();
        int previousUnit = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        RenderSystem.activeTexture(GL13.GL_TEXTURE0);
        int previousTexture = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        try
        {
            client.getTextureManager().getTexture(Sheets.SIGN_SHEET).bind();
            int width = GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_WIDTH);
            int height = GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_HEIGHT);
            try (var image = new NativeImage(width, height, false))
            {
                image.downloadTexture(0, false);
                if (style == SignStyle.HOLOGRAM)
                {
                    var plate = Sheets.getSignMaterial(style.material()).sprite();
                    int alpha = image.getPixelRGBA(plate.getX() + 40, plate.getY() + 8) >>> 24;
                    require(alpha > 0 && alpha < 180, "Hologram panel lost its partial alpha");
                }
                int found = -1;
                for (int row = 0; row < (style == SignStyle.FUTURISTIC ? 14 : 16); row++)
                {
                    int color = image.getPixelRGBA(sprite.getX() + (style == SignStyle.FUTURISTIC ? 11 : 16),
                            sprite.getY() + (style == SignStyle.FUTURISTIC ? 24 : 0) + row);
                    if ((color & 255) < 80 && (color >>> 8 & 255) > 140 && (color >>> 16 & 255) > 200
                            && color >>> 24 > 64)
                    {
                        found = row;
                    }
                    else if (style == SignStyle.FUTURISTIC)
                    {
                        require(color >>> 24 < 255, "Scan-only stand still has opaque casing pixels");
                    }
                }
                if (found >= 0)
                {
                    return found;
                }
            }
            throw new IllegalStateException("Animated blue scan line is missing from GPU atlas: " + style);
        }
        finally
        {
            RenderSystem.bindTexture(previousTexture);
            RenderSystem.activeTexture(previousUnit);
        }
    }

    private static void textVisible(Minecraft client, BlockPos pos, boolean front)
    {
        var text = sign(client, pos).getText(front);
        int rgb = text.hasGlowingText() ? text.getColor().getTextColor() : SignRenderer.getDarkColor(text);
        double scale = client.getWindow().getGuiScale();
        double textScale = SignEditScreen.MAGIC_TEXT_SCALE;
        int left = (int) ((client.screen.width / 2.0 - 43) * scale);
        int right = (int) ((client.screen.width / 2.0 + 43) * scale);
        try (var image = Screenshot.takeScreenshot(client.getMainRenderTarget()))
        {
            for (int line = 0; line < 4; line++)
            {
                double top = (90 + (line * 10 - 20) * textScale) * scale;
                int count = 0;
                for (int y = (int) top; y < (int) (top + 9 * textScale * scale); y++)
                {
                    for (int x = left; x < right; x++)
                    {
                        int pixel = image.getPixelRGBA(x, y);
                        if (Math.abs((pixel & 255) - (rgb >>> 16 & 255)) <= 2
                                && Math.abs((pixel >>> 8 & 255) - (rgb >>> 8 & 255)) <= 2
                                && Math.abs((pixel >>> 16 & 255) - (rgb & 255)) <= 2)
                        {
                            count++;
                        }
                    }
                }
                require(count > 24 * scale * scale, "Editor line " + (line + 1) + " is hidden");
            }
        }
    }

    private static void capture(Minecraft client, String name)
    {
        try
        {
            var path = client.gameDirectory.toPath().resolve("screenshots").resolve(name);
            Files.createDirectories(path.getParent());
            try (var image = Screenshot.takeScreenshot(client.getMainRenderTarget()))
            {
                image.writeToFile(path);
            }
        }
        catch (IOException exception)
        {
            throw new UncheckedIOException(exception);
        }
    }

    private static void require(boolean passed, String message)
    {
        if (!passed)
        {
            throw new IllegalStateException(message);
        }
    }
}
