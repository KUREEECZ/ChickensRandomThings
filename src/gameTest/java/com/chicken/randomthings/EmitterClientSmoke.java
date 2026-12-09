package com.chicken.randomthings;

import com.chicken.randomthings.client.emitter.EmitterParticles;
import com.chicken.randomthings.client.emitter.EmitterScreen;
import com.chicken.randomthings.client.emitter.ManagedParticle;
import com.chicken.randomthings.client.emitter.ParticleAccess;
import com.chicken.randomthings.client.emitter.ParticleCatalog;
import com.chicken.randomthings.config.FeatureConfig;
import com.chicken.randomthings.emitter.EmitterBlockEntity;
import com.chicken.randomthings.emitter.EmitterNetwork;
import com.chicken.randomthings.emitter.EmitterSettings;
import com.chicken.randomthings.mixin.client.EmitterEngineAccessor;
import com.chicken.randomthings.mixin.client.EmitterQuadAccessor;
import com.chicken.randomthings.registry.ModBlocks;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = ChickensRandomThings.MOD_ID, value = Dist.CLIENT)
public final class EmitterClientSmoke
{

    private static final BlockPos POS = new BlockPos(0, 100, 4);
    private static int ticks;
    private static boolean reloaded;

    private EmitterClientSmoke()
    {
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event)
    {
        if (!Boolean.getBoolean("chickensrandomthings.emitterSmoke"))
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
                for (var player : server.getPlayerList().getPlayers())
                {
                    player.setGameMode(GameType.CREATIVE);
                    player.setHealth(player.getMaxHealth());
                    player.teleportTo(player.serverLevel(), .5, 100, .5, 0, 5);
                    for (int x = -6; x <= 6; x++)
                    {
                        for (int z = -3; z <= 9; z++)
                        {
                            player.serverLevel().setBlock(new BlockPos(x, 99, z),
                                    Blocks.SMOOTH_STONE.defaultBlockState(), 3);
                            for (int y = 100; y <= 104; y++)
                            {
                                player.serverLevel().setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), 3);
                            }
                        }
                    }
                    player.serverLevel().setBlock(POS, ModBlocks.PARTICLE_EMITTER.get().defaultBlockState(), 3);
                    player.getInventory().selected = 0;
                    player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModBlocks.PARTICLE_EMITTER.asItem()));
                    player.setGameMode(GameType.SURVIVAL);
                }
            });
        }
        else if (ticks == 80)
        {
            checkParticleControls(client);
            for (var id : ParticleCatalog.all())
            {
                if (!id.getNamespace().equals("minecraft"))
                {
                    continue;
                }
                var tag = EmitterSettings.DEFAULT.save();
                tag.putString("particle", ParticleCatalog.defaults(id));
                new EmitterSettings(tag).particle(client.level.registryAccess());
            }
            require(EmitterParticles.liveCount() > 0, "Emitter did not generate particles");
            client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(POS), Direction.NORTH, POS, false));
        }
        else if (ticks == 120)
        {
            require(client.screen instanceof EmitterScreen, "Right click did not open emitter editor over the network");
            capture(client, "emitter-browser.png");
            checkEditor(client);
            edit(client, "Search particles", "flame");
        }
        else if (ticks == 130)
        {
            capture(client, "emitter-move.png");
            press(client, "Emit");
            press(client, "Life override:");
            edit(client, "Lifetime min (ticks)", "40");
            edit(client, "Lifetime max (ticks)", "60");
        }
        else if (ticks == 140)
        {
            capture(client, "emitter-emit.png");
            press(client, "Look");
            edit(client, "Start size multiplier", "2");
            edit(client, "End size multiplier", "0.3");
            press(client, "Tint:");
            press(client, "Opacity:");
            var tint = button(client, "Tint:");
            client.screen.mouseScrolled(tint.getX() + 2, tint.getY() + 2, 0, -20);
            click(client, button(client, "Start color preset: Cyan"));
            click(client, button(client, "End color preset: Orange"));
            require(field(client, "Start color (hex)").getValue().equals("33CCFF")
                    && field(client, "End color (hex)").getValue().equals("FF8833"),
                    "Color presets did not update hex fields");
            click(client, button(client, "End color: copy other endpoint"));
            require(field(client, "End color (hex)").getValue().equals("33CCFF"), "Color endpoint copy failed");
            click(client, button(client, "End color preset: Orange"));
        }
        else if (ticks == 160)
        {
            capture(client, "emitter-appearance.png");
            press(client, "Apply");
        }
        else if (ticks == 200)
        {
            require(emitter(client).settings().flag("tint") && emitter(client).settings().number("sizeStart") == 2,
                    "Apply did not update/synchronize emitter settings");
            var bad = emitter(client).settings().save();
            bad.putString("particle", "{\"type\":\"minecraft:not_real\"}");
            PacketDistributor.sendToServer(new EmitterNetwork.Apply(POS, new EmitterSettings(bad).save().toString()));
        }
        else if (ticks == 220)
        {
            require(!emitter(client).settings().text("particle").contains("not_real"),
                    "Server accepted invalid particle data");
            client.setScreen(null);
        }
        else if (ticks == 240)
        {
            capture(client, "emitter-colored-world.png");
            var tag = emitter(client).settings().save();
            tag.putBoolean("visible", false);
            tag.putBoolean("solid", false);
            send(tag);
        }
        else if (ticks == 280)
        {
            var state = client.level.getBlockState(POS);
            require(state.getRenderShape() == RenderShape.INVISIBLE
                    && state.getCollisionShape(client.level, POS).isEmpty()
                    && !state.getShape(client.level, POS).isEmpty(), "Hidden/collision/selection settings failed");
            capture(client, "emitter-hidden-revealed.png");
            server.execute(() -> server.getPlayerList().getPlayers()
                    .forEach(player -> player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY)));
        }
        else if (ticks == 320)
        {
            capture(client, "emitter-hidden.png");
            var tag = emitter(client).settings().save();
            tag.putString("redstone", "POWERED");
            tag.putDouble("lifeMin", 10);
            tag.putDouble("lifeMax", 10);
            send(tag);
        }
        else if (ticks == 420)
        {
            require(EmitterParticles.liveCount() == 0, "Unpowered mode still emits or removed particles leaked budget");
            server.execute(() -> server.overworld().setBlock(POS.east(), Blocks.REDSTONE_BLOCK.defaultBlockState(), 3));
        }
        else if (ticks == 460)
        {
            require(EmitterParticles.liveCount() > 0, "Redstone did not start emission");
            server.execute(() -> server.overworld().setBlock(POS.east(), Blocks.AIR.defaultBlockState(), 3));
        }
        else if (ticks == 500)
        {
            require(EmitterParticles.liveCount() == 0, "Removing redstone did not stop emission");
            var tag = emitter(client).settings().save();
            tag.putString("redstone", "ALWAYS");
            tag.putString("particle", "{\"type\":\"minecraft:explosion_emitter\"}");
            tag.putDouble("count", 128);
            tag.putDouble("interval", 1);
            tag.putBoolean("lifetime", false);
            send(tag);
        }
        else if (ticks == 520)
        {
            client.reloadResourcePacks().thenRun(() -> reloaded = true);
        }
        else if (ticks == 600)
        {
            require(reloaded, "Resource reload did not complete");
            require(EmitterParticles.liveCount() > 0
                    && EmitterParticles.liveCount() <= FeatureConfig.EMITTER_PARTICLES.get(),
                    "Secondary effects exceeded per-emitter limit");
            capture(client, "emitter-budget.png");
            var tag = emitter(client).settings().save();
            tag.putBoolean("enabled", false);
            send(tag);
        }
        else if (ticks == 680)
        {
            require(EmitterParticles.liveCount() == 0, "Particles/child budgets did not clear after disabling");
            System.out.println("Particle emitter connected-client smoke passed");
            client.stop();
        }
    }

    private static void checkEditor(Minecraft client)
    {
        var editor = client.screen;
        require(ParticleCatalog.name(ResourceLocation.withDefaultNamespace("soul_fire_flame")).getString()
                .equals("Soul Fire Flame"), "Particle readable name fallback failed");
        edit(client, "Search particles", "soul fire flame");
        var previous = button(client, "<");
        var next = button(client, ">");
        require(!previous.active && !next.active, "Name search did not find exactly one particle page");
        edit(client, "Search particles", "");
        require(!previous.active && next.active, "Search did not reset to first page");
        editor.mouseScrolled(previous.getX() + 2, previous.getY() - 30, 0, 1);
        require(!previous.active, "Mouse wheel wrapped before first page");
        int pages = 0;
        while (next.active && pages++ < ParticleCatalog.all().size())
        {
            next.onPress();
        }
        require(!next.active && previous.active, "Last page was not reached");
        editor.mouseScrolled(previous.getX() + 2, previous.getY() - 30, 0, -1);
        require(!next.active, "Mouse wheel wrapped after last page");
        next.onPress();
        require(!next.active, "Next-page action wrapped after last page");
        edit(client, "Search particles", "flame");
        press(client, "Move");
        for (String axis : new String[] { "X", "Y", "Z" })
        {
            var velocity = field(client, "Velocity " + axis);
            var random = field(client, "Random velocity " + axis);
            require(velocity.getY() == random.getY() && velocity.getX() < random.getX(),
                    "Motion controls are not paired by axis " + axis);
        }
        require(editor.children().stream().noneMatch(
                child -> child instanceof EditBox box && box.getMessage().getString().startsWith("Lifetime")),
                "Lifetime remained on Move");
        for (var entry : EmitterSettings.FIELDS)
        {
            boolean timing = entry.key().equals("interval") || entry.key().startsWith("life");
            require(entry.help().contains("20 ticks") == timing,
                    "Time conversion appears on an unrelated tooltip: " + entry.key());
        }
        var state = client.level.getBlockState(POS);
        require(state.getShape(client.level, POS).toAabbs().size() == 1
                && state.getShape(client.level, POS).bounds().getXsize() == 1
                && state.getCollisionShape(client.level, POS).bounds().getYsize() == 1,
                "Emitter hitbox is not a full cube");
    }

    private static void checkParticleControls(Minecraft client)
    {
        EmitterParticles.preview(() ->
        {
            var p = ((EmitterEngineAccessor) client.particleEngine).emitter$make(ParticleTypes.FLAME,
                    client.player.getX(), client.player.getY() + 2, client.player.getZ(), 0, 0, 0);
            p.setParticleSpeed(.1, .2, 0);
            float initialSize = ((EmitterQuadAccessor) p).emitter$getQuadSize();
            var tag = EmitterSettings.DEFAULT.save();
            tag.putDouble("gravity", .5);
            tag.putDouble("drag", 1);
            tag.putBoolean("tint", true);
            tag.putString("colorStart", "FF0000");
            tag.putString("colorEnd", "0000FF");
            tag.putBoolean("lifetime", true);
            tag.putDouble("lifeMin", 10);
            tag.putDouble("lifeMax", 10);
            tag.putDouble("sizeStart", 2);
            tag.putDouble("sizeEnd", 4);
            var state = new ManagedParticle(p, new EmitterSettings(tag), null, 0, RandomSource.create(1));
            var access = (ParticleAccess) p;
            double x = access.emitter$getx();
            double y = access.emitter$gety();
            state.before(p);
            p.tick();
            state.after(p);
            require(Math.abs(access.emitter$getx() - x - .1) < .000001
                    && Math.abs(access.emitter$gety() - y - .18) < .000001,
                    "Controlled velocity/gravity were overwritten by native tick");
            require(Math.abs(access.emitter$getRed() - .9) < .00001 && Math.abs(access.emitter$getBlue() - .1) < .00001,
                    "Color over lifetime failed");
            require(Math.abs(((EmitterQuadAccessor) p).emitter$getQuadSize() - initialSize * 2.2) < .00001,
                    "Size over lifetime failed");
            for (int i = 1; i < 10; i++)
            {
                state.before(p);
                p.tick();
                state.after(p);
            }
            require(!p.isAlive(), "Lifetime override did not expire");
            return null;
        });
    }

    private static EmitterBlockEntity emitter(Minecraft client)
    {
        return (EmitterBlockEntity) client.level.getBlockEntity(POS);
    }

    private static void send(CompoundTag tag)
    {
        PacketDistributor.sendToServer(new EmitterNetwork.Apply(POS, new EmitterSettings(tag).save().toString()));
    }

    private static void edit(Minecraft client, String label, String value)
    {
        field(client, label).setValue(value);
    }

    private static EditBox field(Minecraft client, String label)
    {
        for (var child : client.screen.children())
        {
            if (child instanceof EditBox box && box.getMessage().getString().equals(label))
            {
                return box;
            }
        }
        throw new IllegalStateException("Missing editor field: " + label);
    }

    private static void press(Minecraft client, String label)
    {
        button(client, label).onPress();
    }

    private static Button button(Minecraft client, String label)
    {
        for (var child : client.screen.children())
        {
            if (child instanceof Button button && button.getMessage().getString().startsWith(label))
            {
                return button;
            }
        }
        throw new IllegalStateException("Missing editor button: " + label);
    }

    private static void click(Minecraft client, Button button)
    {
        require(button.visible, "Button is outside the scroll viewport: " + button.getMessage().getString());
        double x = button.getX() + button.getWidth() / 2.0;
        double y = button.getY() + button.getHeight() / 2.0;
        require(client.screen.mouseClicked(x, y, 0), "Editor ignored button click");
        client.screen.mouseReleased(x, y, 0);
    }

    private static void require(boolean value, String message)
    {
        if (!value)
        {
            throw new IllegalStateException(message);
        }
    }

    private static void capture(Minecraft client, String filename)
    {
        try
        {
            var path = client.gameDirectory.toPath().resolve("screenshots").resolve(filename);
            Files.createDirectories(path.getParent());
            try (var screenshot = Screenshot.takeScreenshot(client.getMainRenderTarget()))
            {
                screenshot.writeToFile(path);
            }
        }
        catch (IOException exception)
        {
            throw new UncheckedIOException(exception);
        }
    }
}
