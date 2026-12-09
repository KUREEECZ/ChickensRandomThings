package com.chicken.randomthings;

import com.chicken.randomthings.client.gate.GatePartRenderer;
import com.chicken.randomthings.client.gate.GateScreen;
import com.chicken.randomthings.gate.GateGeometry;
import com.chicken.randomthings.gate.GateOpening;
import com.chicken.randomthings.gate.GatePanelMesh;
import com.chicken.randomthings.gate.GatePartBlock;
import com.chicken.randomthings.gate.GatePartBlockEntity;
import com.chicken.randomthings.gate.GateState;
import com.chicken.randomthings.gate.ModularGateBlock;
import com.chicken.randomthings.registry.ModBlocks;
import com.chicken.randomthings.registry.ModItems;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Native tool packets and buttons, visible panels, passage, both sides, odd
 * split and reload.
 */
@EventBusSubscriber(modid = ChickensRandomThings.MOD_ID, value = Dist.CLIENT)
public final class GateToolClientSmoke
{

    private static int ticks;
    private static int wait;
    private static volatile boolean reloaded;
    private static Vec3 beforeFloor;
    private static final List<BlockPos> CELLS = new ArrayList<>();

    static
    {
        for (int x = -2; x <= 2; x++)
        {
            for (int y = 100; y <= 102; y++)
            {
                CELLS.add(new BlockPos(x, y, 2));
            }
        }
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event)
    {
        if (!Boolean.getBoolean("chickensrandomthings.gateToolSmoke"))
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
                for (int x = -8; x <= 8; x++)
                {
                    for (int z = -8; z <= 10; z++)
                    {
                        level.setBlock(new BlockPos(x, 99, z), Blocks.SMOOTH_STONE.defaultBlockState(), 3);
                        for (int y = 100; y <= 106; y++)
                        {
                            level.setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), 3);
                        }
                    }
                }
                for (var pos : CELLS)
                {
                    level.setBlock(pos, style(pos).defaultBlockState(), 3);
                }
                server.getPlayerList().getPlayers().forEach(p ->
                {
                    p.setGameMode(GameType.SURVIVAL);
                    p.getInventory().clearContent();
                    p.getInventory().selected = 0;
                    p.getInventory().setItem(0, new ItemStack(ModItems.GATE_TOOL.get()));
                    p.getInventory().setItem(1, new ItemStack(ModBlocks.WOODEN_GATE.get(), 8));
                    p.teleportTo(level, .5, 100, -.5, 0, 0);
                });
            });
        }
        else if (ticks == 75)
        {
            capture(client, "gate-closed-culled.png");
        }
        else if (ticks == 80)
        {
            ModularGateClientSmoke.assets(client);
            use(client, 0);
        }
        else if (ticks == 100)
        {
            editor(client);
            client.screen.children().stream().filter(c -> c instanceof EditBox).map(c -> (EditBox) c).findFirst()
                    .orElseThrow().setValue("2");
            capture(client, "gate-tool-upward.png");
            button(client, 0).onPress();
        }
        else if (ticks == 120)
        {
            editor(client);
            require(buttons(client).size() == 4, "Single door has no hinge selector");
            capture(client, "gate-tool-door-west.png");
            done(client);
        }
        else if (ticks == 140)
        {
            closed(client, GateOpening.DOOR, false);
        }
        else if (ticks == 150)
        {
            use(client, 8);
        }
        else if (ticks == 170)
        {
            opened(client, false, 1);
            surfaces(client);
            capture(client, "gate-door-west-open.png");
            client.options.keyUp.setDown(true);
        }
        else if (ticks == 205)
        {
            client.options.keyUp.setDown(false);
            require(client.player.getZ() > 2.9, "Hinged door blocked passage");
            client.player.setYRot(90);
            client.player.setXRot(0);
        }
        else if (// Pick the actual swung panel, off the old footprint.
        ticks == 220)
        {
            // Pick the actual swung panel, off the old footprint.
            use(client, 0);
        }
        else if (ticks == 240)
        {
            editor(client);
            require(button(client, 1).getMessage().getString().contains("West"), "Hinge was not saved");
            button(client, 1).onPress();
            done(client);
        }
        else if (ticks == 270)
        {
            closed(client, GateOpening.DOOR, true);
            client.player.setYRot(180);
            client.player.setXRot(0);
        }
        else if (ticks == 280)
        {
            use(client, 8);
        }
        else if (ticks == 300)
        {
            opened(client, true, -1);
            surfaces(client);
            capture(client, "gate-door-east-open-from-south.png");
            beforeFloor = client.player.position();
            server.execute(() -> server.getPlayerList().getPlayers()
                    .forEach(p -> p.teleportTo(server.overworld(), 2.2, 100, 1.7, -90, 55)));
        }
        else if (ticks == 305)
        {
            capture(client, "gate-open-floor-contact.png");
        }
        else if (ticks == 306)
        {
            server.execute(() -> server.getPlayerList().getPlayers().forEach(
                    p -> p.teleportTo(server.overworld(), beforeFloor.x, beforeFloor.y, beforeFloor.z, 180, 0)));
        }
        else if (// Invisible original section.
        // Invisible original section.
        ticks == 310)
        {
            client.player.setYRot(180);
            client.player.setXRot(0);
            use(client, 0);
        }
        else if (ticks == 340)
        {
            editor(client);
            button(client, 0).onPress();
            require(buttons(client).size() == 3, "Double door has a hinge selector");
            capture(client, "gate-tool-double-door.png");
            done(client);
        }
        else if (ticks == 360)
        {
            closed(client, GateOpening.DOUBLE_DOOR, false);
        }
        else if (ticks == 370)
        {
            use(client, 8);
        }
        else if (ticks == 390)
        {
            openedDouble(client);
            surfaces(client);
            capture(client, "gate-double-door-open.png");
            client.reloadResourcePacks().thenRun(() -> reloaded = true);
        }
        else if (ticks == 450)
        {
            if (!reloaded)
            {
                require(++wait < 160, "Resource reload did not finish");
                ticks--;
                return;
            }
            openedDouble(client);
            surfaces(client);
            capture(client, "gate-double-door-reloaded.png");
        }
        else if (ticks == 470)
        {
            use(client, 0);
        }
        else if (ticks == 490)
        {
            editor(client);
            button(client, 0).onPress();
            require(client.screen.children().stream()
                    .anyMatch(c -> c instanceof EditBox box && box.getValue().equals("2")),
                    "Visual height did not survive hinged modes and settings packets");
            done(client);
        }
        else if (ticks == 510)
        {
            closed(client, GateOpening.UP, false);
        }
        else if (ticks == 520)
        {
            use(client, 8);
        }
        else if (ticks == 540)
        {
            limited(client, false);
            server.execute(() -> server.getPlayerList().getPlayers()
                    .forEach(p -> p.teleportTo(server.overworld(), 2.5, 100, .9, 0, -29)));
        }
        else if (ticks == 550)
        {
            capture(client, "gate-retracted-wood-underside.png");
            client.setScreen(new InventoryScreen(client.player));
        }
        else if (ticks == 560)
        {
            capture(client, "gate-tool-inventory.png");
            client.screen.onClose();
        }
        else if (ticks == 575)
        {
            use(client, 8);
        }
        else if (ticks == 590)
        {
            closed(client, GateOpening.UP, false);
            server.execute(() -> server.overworld().setBlock(new BlockPos(3, 100, 2),
                    Blocks.REDSTONE_BLOCK.defaultBlockState(), 3));
        }
        else if (ticks == 610)
        {
            limited(client, true);
            capture(client, "gate-redstone-visual-height.png");
            use(client, 8);
        }
        else if (ticks == 640)
        {
            closed(client, GateOpening.UP, false);
        }
        else if (ticks == 650)
        {
            server.execute(
                    () -> server.overworld().setBlock(new BlockPos(3, 100, 2), Blocks.AIR.defaultBlockState(), 3));
        }
        else if (ticks == 670)
        {
            closed(client, GateOpening.UP, false);
            server.execute(() -> server.overworld().setBlock(new BlockPos(3, 100, 2),
                    Blocks.REDSTONE_BLOCK.defaultBlockState(), 3));
        }
        else if (ticks == 690)
        {
            limited(client, true);
            server.execute(
                    () -> server.overworld().setBlock(new BlockPos(3, 100, 2), Blocks.AIR.defaultBlockState(), 3));
        }
        else if (ticks == 710)
        {
            closed(client, GateOpening.UP, false);
            System.out.println("Gate tool connected-client smoke passed");
            client.stop();
        }
    }

    private static List<Button> buttons(Minecraft client)
    {
        return client.screen.children().stream().filter(c -> c instanceof Button).map(c -> (Button) c).toList();
    }

    private static Button button(Minecraft client, int index)
    {
        return buttons(client).get(index);
    }

    private static void editor(Minecraft client)
    {
        require(client.screen instanceof GateScreen, "Gate Tool did not open settings");
    }

    private static void done(Minecraft client)
    {
        buttons(client).stream().filter(b -> b.getMessage().equals(Component.translatable("gui.done"))).findFirst()
                .orElseThrow().onPress();
    }

    private static void use(Minecraft client, int slot)
    {
        client.player.getInventory().selected = slot;
        var hit = client.player.pick(4.5, 1, false);
        require(hit instanceof BlockHitResult && (client.level.getBlockState(((BlockHitResult) hit).getBlockPos())
                .getBlock() instanceof ModularGateBlock
                || client.level.getBlockState(((BlockHitResult) hit).getBlockPos())
                        .getBlock() instanceof GatePartBlock),
                "Native ray did not select gate: " + hit);
        client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND, (BlockHitResult) hit);
    }

    private static void closed(Minecraft client, GateOpening mode, boolean high)
    {
        for (var pos : CELLS)
        {
            var state = client.level.getBlockState(pos);
            require(state.is(style(pos)) && state.getValue(ModularGateBlock.STATE) == GateState.CLOSED
                    && state.getValue(ModularGateBlock.OPENING) == mode
                    && state.getValue(ModularGateBlock.HIGH_HINGE) == high, "Settings did not synchronize: " + state);
        }
    }

    private static void limited(Minecraft client, boolean powered)
    {
        for (var pos : CELLS)
        {
            var state = client.level.getBlockState(pos);
            require(state.getValue(ModularGateBlock.STATE) == (pos.getY() == 102 ? GateState.OPEN_PANEL
                    : pos.getY() == 101 ? GateState.OPEN_TOP : GateState.OPEN), "Wrong visual height");
            require(state.getCollisionShape(client.level, pos).isEmpty(), "Retained rows have collision");
            require(state.getValue(ModularGateBlock.POWERED) == powered, "Redstone latch did not synchronize");
        }
    }

    private static List<GatePartBlockEntity> parts(Minecraft client)
    {
        var parts = new ArrayList<GatePartBlockEntity>();
        for (int x = -3; x <= 3; x++)
        {
            for (int z = -4; z <= 8; z++)
            {
                for (int y = 100; y <= 102; y++)
                {
                    if (client.level.getBlockEntity(new BlockPos(x, y, z)) instanceof GatePartBlockEntity part)
                    {
                        parts.add(part);
                    }
                }
            }
        }
        require(!parts.isEmpty(), "Open gate parts missing");
        var textures = new HashSet<ResourceLocation>();
        for (var part : parts)
        {
            for (var panel : part.panels)
            {
                textures.add(panel.texture());
                require(panel.v0() == (part.getBlockPos().getY() == 100 ? 8 : 0) && panel.v1() == panel.v0() + 16,
                        "Turned texture rows changed");
            }
        }
        require(textures.equals(Set.of(ModBlocks.IRON_GATE.get().texture(), ModBlocks.WOODEN_GATE.get().texture())),
                "Mixed gate lost its materials");
        return parts;
    }

    private static ModularGateBlock style(BlockPos pos)
    {
        return GateStyleGameTests.style(pos.getX() + pos.getY());
    }

    private static void opened(Minecraft client, boolean high, int away)
    {
        double area = 0;
        for (var part : parts(client))
        {
            for (var panel : part.panels)
            {
                var box = panel.box().move(part.getBlockPos());
                require(Math.abs(box.getCenter().x - (high ? 2.9375 : -1.9375)) < 1E-6, "Wrong hinge side");
                require(away > 0 ? box.minZ >= 2.4375 : box.maxZ <= 2.5625, "Door did not push away from player");
                area += box.getZsize() * box.getYsize();
            }
        }
        require(Math.abs(area - 15) < 1E-6, "Single-door visible area missing");
    }

    private static void openedDouble(Minecraft client)
    {
        double left = 0;
        double right = 0;
        for (var part : parts(client))
        {
            for (var panel : part.panels)
            {
                var box = panel.box().move(part.getBlockPos());
                double area = box.getZsize() * box.getYsize();
                if (box.getCenter().x < .5)
                {
                    left += area;
                }
                else
                {
                    right += area;
                }
            }
        }
        require(Math.abs(left - 7.5) < 1E-6 && Math.abs(right - 7.5) < 1E-6, "Odd-width door did not split equally");
    }

    private static void surfaces(Minecraft client)
    {
        var renderer = new GatePartRenderer();
        int before = 0;
        int after = 0;
        for (var part : parts(client))
        {
            before += GateGeometry.renderPanels(part.panels).size() * 6;
            var capture = new Vertices();
            renderer.render(part, 0, new PoseStack(), type ->
            {
                require(type == RenderType.entityCutout(TextureAtlas.LOCATION_BLOCKS),
                        "Hinged faces render without back-face culling");
                return capture;
            }, 0xF000F0, OverlayTexture.NO_OVERLAY);
            require(capture.positions.size() % 4 == 0, "Incomplete rendered quad");
            after += capture.positions.size() / 4;
            for (int i = 0; i < capture.positions.size(); i += 4)
            {
                var a = capture.positions.get(i);
                var b = capture.positions.get(i + 1);
                var c = capture.positions.get(i + 2);
                var normal = capture.normals.get(i);
                require(b.subtract(a).cross(c.subtract(a)).dot(normal) > 1E-8, "Rendered gate face has inward winding");
                if (part.getBlockPos().getY() == 100 && normal.y < 0)
                {
                    require(a.y > 1E-7, "Bottom face remains coplanar with the floor");
                }
                var face = GatePanelMesh.faces(part).get(i / 4);
                var sprite = client.getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply(face.panel().texture());
                float u = 0;
                float v = 0;
                for (int j = 0; j < 4; j++)
                {
                    u += capture.uvs.get(i + j)[0] / 4;
                    v += capture.uvs.get(i + j)[1] / 4;
                }
                ModularGateClientSmoke.opaque(sprite, u, v);
            }
        }
        require(after > 0 && after < before, "Shared panel faces were not culled");
    }

    private static final class Vertices implements VertexConsumer
    {

        final List<Vec3> positions = new ArrayList<>();
        final List<Vec3> normals = new ArrayList<>();
        final List<float[]> uvs = new ArrayList<>();

        @Override
        public Vertices addVertex(float x, float y, float z)
        {
            positions.add(new Vec3(x, y, z));
            normals.add(Vec3.ZERO);
            return this;
        }

        @Override
        public Vertices setNormal(float x, float y, float z)
        {
            normals.set(normals.size() - 1, new Vec3(x, y, z));
            return this;
        }

        @Override
        public Vertices setColor(int r, int g, int b, int a)
        {
            return this;
        }

        @Override
        public Vertices setUv(float u, float v)
        {
            require(Float.isFinite(u) && Float.isFinite(v) && u >= 0 && u <= 1 && v >= 0 && v <= 1,
                    "Invalid clipped texture coordinate");
            uvs.add(new float[] { u, v });
            return this;
        }

        @Override
        public Vertices setUv1(int u, int v)
        {
            return this;
        }

        @Override
        public Vertices setUv2(int u, int v)
        {
            return this;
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
        catch (IOException e)
        {
            throw new RuntimeException(e);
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
