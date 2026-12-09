package com.chicken.randomthings;

import com.chicken.randomthings.gate.GateGeometry;
import com.chicken.randomthings.gate.GateState;
import com.chicken.randomthings.gate.ModularGateBlock;
import com.chicken.randomthings.registry.ModBlocks;
import com.chicken.randomthings.registry.ModItems;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Real client ray selection, server interaction, walking collision, baked
 * models and reload.
 */
@EventBusSubscriber(modid = ChickensRandomThings.MOD_ID, value = Dist.CLIENT)
public final class ModularGateClientSmoke
{

    private static int ticks;
    private static int wait;
    private static volatile boolean reloaded;
    private static final List<BlockPos> RECTANGLE = new ArrayList<>();
    private static final List<BlockPos> IRREGULAR = new ArrayList<>();

    static
    {
        for (int x = -2; x <= 2; x++)
        {
            for (int y = 100; y <= 102; y++)
            {
                RECTANGLE.add(new BlockPos(x, y, 2));
            }
            IRREGULAR.add(new BlockPos(x, 100, 6));
        }
        for (int y = 101; y <= 104; y++)
        {
            IRREGULAR.add(new BlockPos(-2, y, 6));
        }
        for (int y = 101; y <= 103; y++)
        {
            IRREGULAR.add(new BlockPos(0, y, 6));
        }
        for (int y = 101; y <= 102; y++)
        {
            IRREGULAR.add(new BlockPos(2, y, 6));
        }
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event)
    {
        if (!Boolean.getBoolean("chickensrandomthings.gateSmoke"))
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
                for (int x = -6; x <= 6; x++)
                {
                    for (int z = -5; z <= 10; z++)
                    {
                        level.setBlock(new BlockPos(x, 99, z), Blocks.SMOOTH_STONE.defaultBlockState(), 3);
                        for (int y = 100; y <= 106; y++)
                        {
                            level.setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), 3);
                        }
                    }
                }
                for (var cells : List.of(RECTANGLE, IRREGULAR))
                {
                    for (var pos : cells)
                    {
                        level.setBlock(pos, style(pos).defaultBlockState(), 3);
                    }
                }
                server.getPlayerList().getPlayers().forEach(player ->
                {
                    player.setGameMode(GameType.SURVIVAL);
                    player.getInventory().clearContent();
                    player.getInventory().selected = 8;
                    player.getInventory().setItem(0, new ItemStack(ModBlocks.IRON_GATE.get(), 16));
                    player.teleportTo(level, .5, 100, -.5, 0, 0);
                });
            });
        }
        else if (ticks == 80)
        {
            assets(client);
            capture(client, "iron-gate-closed.png");
            client.options.keyUp.setDown(true);
        }
        else if (ticks == 130)
        {
            client.options.keyUp.setDown(false);
            require(client.player.getZ() > 1.8 && client.player.getZ() < 2.2,
                    "Closed gate did not stop walking: " + client.player.position());
        }
        else if (ticks == 140)
        {
            click(client, GateState.CLOSED);
        }
        else if (ticks == 160)
        {
            check(client, RECTANGLE, true, 102);
            capture(client, "iron-gate-open.png");
        }
        else if (ticks == 170)
        {
            client.options.keyUp.setDown(true);
        }
        else if (ticks == 200)
        {
            client.options.keyUp.setDown(false);
            require(client.player.getZ() > 3.2, "Open gate blocked passage: " + client.player.position());
            client.player.setYRot(180);
            client.player.setXRot(0);
        }
        else if (ticks == 220)
        {
            click(client, GateState.OPEN);
        }
        else if (ticks == 250)
        {
            check(client, RECTANGLE, false, 102);
            capture(client, "iron-gate-closed-from-behind.png");
        }
        else if (ticks == 270)
        {
            server.execute(() -> server.getPlayerList().getPlayers()
                    .forEach(player -> player.teleportTo(server.overworld(), .5, 100, 3, 0, -8)));
        }
        else if (ticks == 300)
        {
            click(client, GateState.CLOSED);
        }
        else if (ticks == 320)
        {
            check(client, IRREGULAR, true, 104);
            check(client, RECTANGLE, false, 102);
            capture(client, "iron-gate-irregular-open.png");
            client.reloadResourcePacks().thenRun(() -> reloaded = true);
        }
        else if (ticks == 380)
        {
            if (!reloaded)
            {
                require(++wait < 160, "Resource reload did not finish");
                ticks--;
                return;
            }
            assets(client);
            check(client, IRREGULAR, true, 104);
            capture(client, "iron-gate-reloaded.png");
            client.setScreen(new InventoryScreen(client.player));
        }
        else if (ticks == 400)
        {
            capture(client, "iron-gate-inventory.png");
        }
        else if (ticks == 420)
        {
            System.out.println("Modular gates connected-client smoke passed");
            client.stop();
        }
    }

    private static void click(Minecraft client, GateState expected)
    {
        var picked = client.player.pick(4.5, 1, false);
        require(picked instanceof BlockHitResult, "No gate selected by native ray cast");
        var hit = (BlockHitResult) picked;
        var state = client.level.getBlockState(hit.getBlockPos());
        require(state.getBlock() instanceof ModularGateBlock && state.getValue(ModularGateBlock.STATE) == expected,
                "Wrong ray target: " + state);
        require(client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND, hit).consumesAction(),
                "Gate interaction was not handled");
    }

    private static void check(Minecraft client, List<BlockPos> cells, boolean open, int top)
    {
        for (var pos : cells)
        {
            var state = client.level.getBlockState(pos);
            var phase = !open ? GateState.CLOSED : pos.getY() == top ? GateState.OPEN_TOP : GateState.OPEN;
            require(state.is(style(pos)) && state.getValue(ModularGateBlock.STATE) == phase,
                    "Gate did not synchronize at " + pos);
            require(state.getCollisionShape(client.level, pos).isEmpty() == open, "Wrong gate collision at " + pos);
            require(state.getRenderShape() == (phase == GateState.OPEN ? RenderShape.INVISIBLE : RenderShape.MODEL),
                    "Wrong gate visibility at " + pos);
        }
    }

    static void assets(Minecraft client)
    {
        for (var block : List.of(ModBlocks.IRON_GATE.get(), ModBlocks.FRAMED_IRON_GATE.get(),
                ModBlocks.WOODEN_GATE.get()))
        {
            for (var phase : GateState.values())
            {
                for (boolean bottom : new boolean[] { false, true })
                {
                    var state = block.defaultBlockState().setValue(ModularGateBlock.STATE, phase)
                            .setValue(ModularGateBlock.BOTTOM, bottom);
                    var model = client.getBlockRenderer().getBlockModel(state);
                    var quads = allQuads(model, state);
                    boolean wood = GateGeometry.wooden(block.texture());
                    boolean full = phase == GateState.CLOSED || phase == GateState.OPEN_PANEL;
                    require(quads.size() == (phase == GateState.OPEN ? 0 : wood ? 6 : full && !bottom ? 18 : 33),
                            "Gate cuboid model missing: " + phase);
                    if (phase != GateState.OPEN)
                    {
                        require(model.getQuads(state, Direction.UP, RandomSource.create(0)).size() == (wood ? 1 : 3),
                                "Gate top caps are not eligible for culling");
                        require(model.getQuads(state, Direction.DOWN, RandomSource.create(0))
                                .size() == (full ? (wood ? 1 : bottom ? 0 : 3) : 0),
                                "Raised tips or half caps have incorrect boundary culling");
                    }
                    for (var quad : quads)
                    {
                        var sprite = quad.getSprite();
                        require(sprite.contents().name().equals(block.texture()) && sprite.contents().width() == 16
                                && sprite.contents().height() == 32, "Gate sheet missing or incorrectly packed");
                        float centerU = 0;
                        float centerV = 0;
                        int[] pixels = quad.getVertices();
                        for (int i = 0; i < 4; i++)
                        {
                            centerU += Float.intBitsToFloat(pixels[i * (pixels.length / 4) + 4]) / 4;
                            centerV += Float.intBitsToFloat(pixels[i * (pixels.length / 4) + 5]) / 4;
                        }
                        opaque(sprite, centerU, centerV);
                        if (quad.getDirection() == Direction.NORTH || quad.getDirection() == Direction.SOUTH)
                        {
                            int[] data = quad.getVertices();
                            int stride = data.length / 4;
                            float lo = 1;
                            float hi = 0;
                            float minY = 1;
                            float maxY = 0;
                            for (int i = 0; i < 4; i++)
                            {
                                float v = Float.intBitsToFloat(data[i * stride + 5]);
                                lo = Math.min(lo, v);
                                hi = Math.max(hi, v);
                                float y = Float.intBitsToFloat(data[i * stride + 1]);
                                minY = Math.min(minY, y);
                                maxY = Math.max(maxY, y);
                            }
                            float start = phase == GateState.OPEN_TOP ? 16 : bottom ? 8 : 0;
                            float row = start + 16 - maxY * 16;
                            float end = start + 16 - minY * 16;
                            float middle = (row + end) / 2F;
                            float shrink = sprite.uvShrinkRatio();
                            require(Math.abs(lo - sprite.getV((row + (middle - row) * shrink) / 32F)) < 1E-6
                                    && Math.abs(hi - sprite.getV((end + (middle - end) * shrink) / 32F)) < 1E-6,
                                    "Wrong filler/bottom/open-top UV range");
                        }
                        if (phase == GateState.OPEN_TOP)
                        {
                            int[] data = quad.getVertices();
                            int stride = data.length / 4;
                            for (int i = 0; i < 4; i++)
                            {
                                float y = Float.intBitsToFloat(data[i * stride + 1]);
                                require(y >= .5F && y <= 1, "Cap geometry exceeds upper half");
                            }
                        }
                    }
                }
            }
        }
        var stack = new ItemStack(ModBlocks.IRON_GATE.get());
        require(allQuads(client.getItemRenderer().getModel(stack, client.level, client.player, 0), null).size() == 33,
                "Gate inventory cuboid model missing");
        var tool = new ItemStack(ModItems.GATE_TOOL.get());
        require(client.getItemRenderer().getModel(tool, client.level, client.player, 0)
                .getQuads(null, null, RandomSource.create(0)).stream().allMatch(
                        q -> q.getSprite().contents().name().toString().equals("chickensrandomthings:item/gate_tool")),
                "Authored Gate Tool texture missing");
    }

    static void opaque(TextureAtlasSprite sprite, float u, float v)
    {
        var image = sprite.contents().getOriginalImage();
        int x = Math.clamp((int) ((u - sprite.getU0()) / (sprite.getU1() - sprite.getU0()) * image.getWidth()), 0,
                image.getWidth() - 1);
        int y = Math.clamp((int) ((v - sprite.getV0()) / (sprite.getV1() - sprite.getV0()) * image.getHeight()), 0,
                image.getHeight() - 1);
        require((image.getPixelRGBA(x, y) >>> 24) > 127,
                "Cuboid face samples a transparent texel: " + sprite.contents().name() + " " + x + "," + y);
    }

    private static List<BakedQuad> allQuads(BakedModel model, BlockState state)
    {
        var quads = new ArrayList<>(model.getQuads(state, null, RandomSource.create(0)));
        for (var side : Direction.values())
        {
            quads.addAll(model.getQuads(state, side, RandomSource.create(0)));
        }
        return quads;
    }

    private static ModularGateBlock style(BlockPos pos)
    {
        return GateStyleGameTests.style(pos.getX() + pos.getY());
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
            throw new RuntimeException(exception);
        }
    }

    private static void require(boolean value, String message)
    {
        if (!value)
        {
            Minecraft.getInstance().options.keyUp.setDown(false);
            throw new IllegalStateException(message);
        }
    }
}
