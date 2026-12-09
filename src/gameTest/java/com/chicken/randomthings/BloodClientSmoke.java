package com.chicken.randomthings;

import com.chicken.randomthings.blood.BloodLogic;
import com.chicken.randomthings.registry.ModBlocks;
import com.chicken.randomthings.registry.ModFluids;
import com.chicken.randomthings.registry.ModItems;
import com.chicken.randomthings.registry.ModMobEffects;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;

/**
 * Real bucket use, synced stages/withdrawal, milk drinking, underwater fog and
 * animation assets.
 */
@EventBusSubscriber(modid = ChickensRandomThings.MOD_ID, value = Dist.CLIENT)
public final class BloodClientSmoke
{

    private static int ticks;
    private static BlockPos placed;
    private static float health;

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event)
    {
        if (!Boolean.getBoolean("chickensrandomthings.bloodSmoke"))
        {
            return;
        }
        var c = Minecraft.getInstance();
        var server = c.getSingleplayerServer();
        if (c.level == null || c.player == null || server == null)
        {
            return;
        }
        ticks++;
        if (ticks == 40)
        {
            c.options.hideGui = false;
            c.options.pauseOnLostFocus = false;
            c.setScreen(null);
            c.getTutorial().setStep(TutorialSteps.NONE);
            server.execute(() ->
            {
                var level = server.overworld();
                level.setDayTime(6000);
                level.setWeatherParameters(6000, 0, false, false);
                level.getGameRules().getRule(GameRules.RULE_NATURAL_REGENERATION).set(false, server);
                for (int x = -7; x <= 14; x++)
                {
                    for (int z = -7; z <= 9; z++)
                    {
                        level.setBlock(new BlockPos(x, 99, z), Blocks.SMOOTH_STONE.defaultBlockState(), 3);
                        for (int y = 100; y <= 106; y++)
                        {
                            level.setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), 3);
                        }
                    }
                }
                for (boolean gold : new boolean[] { false, true })
                {
                    int start = gold ? 4 : -5;
                    for (int x = start; x <= start + 5; x++)
                    {
                        for (int z = 2; z <= 7; z++)
                        {
                            for (int y = 100; y <= 103; y++)
                            {
                                boolean edge = x == start || x == start + 5 || z == 2 || z == 7;
                                level.setBlock(new BlockPos(x, y, z), (edge ? Blocks.GLASS
                                        : y <= 102 ? (gold ? ModBlocks.GOLDEN_BLOCK.get() : ModBlocks.BLOOD_BLOCK.get())
                                                : Blocks.AIR)
                                        .defaultBlockState(), 3);
                            }
                        }
                    }
                }
                server.getPlayerList().getPlayers().forEach(p ->
                {
                    p.removeAllEffects();
                    BloodLogic.clearWithdrawal(p.getAttributes());
                    p.setGameMode(GameType.SURVIVAL);
                    p.setHealth(p.getMaxHealth());
                    p.getFoodData().setFoodLevel(0);
                    p.setAirSupply(300);
                    p.getInventory().clearContent();
                    p.getInventory().selected = 0;
                    p.getInventory().setItem(0, new ItemStack(ModItems.BLOOD_BUCKET.get()));
                    p.getInventory().setItem(1, new ItemStack(ModItems.GOLDEN_BUCKET.get()));
                    p.getInventory().setItem(3, new ItemStack(Items.MILK_BUCKET));
                    p.inventoryMenu.broadcastChanges();
                    p.teleportTo(level, 12.5, 100, -.5, 0, 60);
                });
            });
        }
        else if (ticks == 80)
        {
            c.player.getInventory().selected = 0;
            var hit = c.player.pick(4.5, 1, false);
            require(hit instanceof BlockHitResult, "Bucket placement ray missed the floor");
            var b = (BlockHitResult) hit;
            placed = b.getBlockPos().relative(b.getDirection());
            c.gameMode.useItem(c.player, InteractionHand.MAIN_HAND);
        }
        else if (ticks == 100)
        {
            require(c.player.getMainHandItem().is(Items.BUCKET) && c.level.getFluidState(placed).isSource(),
                    "Survival bucket did not place a source and return an empty bucket");
            c.gameMode.useItem(c.player, InteractionHand.MAIN_HAND);
        }
        else if (ticks == 120)
        {
            require(c.player.getMainHandItem().is(ModItems.BLOOD_BUCKET.get())
                    && c.level.getFluidState(placed).isEmpty(), "Native empty bucket did not collect blood");
            assets(c);
            server.execute(() -> server.getPlayerList().getPlayers()
                    .forEach(p -> p.teleportTo(server.overworld(), .5, 104, -3.5, 0, 35)));
        }
        else if (ticks == 140)
        {
            c.player.setYRot(0);
            c.player.setXRot(35);
        }
        else if (ticks == 145)
        {
            capture(c, "blood-pools.png");
        }
        else if (ticks == 175)
        {
            capture(c, "blood-pools-animated.png");
        }
        else if (ticks == 200)
        {
            server.execute(() -> server.getPlayerList().getPlayers()
                    .forEach(p -> p.teleportTo(server.overworld(), 6.5, 100, 4.5, 0, 0)));
        }
        else if (ticks == 230)
        {
            stage(c, 0);
            require(c.player.getAirSupply() > 0, "Golden blood consumes air");
            capture(c, "golden-blood-stage-I.png");
        }
        else if (ticks == 315)
        {
            stage(c, 1);
            capture(c, "golden-blood-stage-II.png");
        }
        else if (ticks == 415)
        {
            stage(c, 2);
            capture(c, "golden-blood-stage-III.png");
        }
        else if (ticks == 515)
        {
            require(c.player.hasEffect(ModMobEffects.ADDICTION) && !c.player.hasEffect(ModMobEffects.REGENERATION),
                    "Golden immersion did not become addiction");
            require(!c.player.getAttribute(Attributes.MOVEMENT_SPEED).hasModifier(BloodLogic.WITHDRAWAL),
                    "Addiction penalizes the healing tank");
            capture(c, "golden-blood-addicted-inside.png");
        }
        else if (ticks == 540)
        {
            server.execute(() -> server.getPlayerList().getPlayers()
                    .forEach(p -> p.teleportTo(server.overworld(), .5, 100, -2.5, 0, 0)));
        }
        else if (ticks == 560)
        {
            require(c.player.hasEffect(ModMobEffects.ADDICTION)
                    && c.player.getAttribute(Attributes.MOVEMENT_SPEED).hasModifier(BloodLogic.WITHDRAWAL)
                    && c.player.getAttribute(Attributes.ATTACK_DAMAGE).hasModifier(BloodLogic.WITHDRAWAL),
                    "Withdrawal effects were not synchronized: effect=" + c.player.hasEffect(ModMobEffects.ADDICTION)
                            + ", inside=" + BloodLogic.inGolden(c.player) + ", speed="
                            + c.player.getAttributeValue(Attributes.MOVEMENT_SPEED) + ", attack="
                            + c.player.getAttributeValue(Attributes.ATTACK_DAMAGE));
            capture(c, "golden-blood-withdrawal.png");
        }
        else if (ticks == 570)
        {
            c.player.getInventory().selected = 3;
            c.options.keyUse.setDown(true);
            c.gameMode.useItem(c.player, InteractionHand.MAIN_HAND);
        }
        else if (ticks == 620)
        {
            c.options.keyUse.setDown(false);
            require(!c.player.hasEffect(ModMobEffects.ADDICTION)
                    && !c.player.getAttribute(Attributes.MOVEMENT_SPEED).hasModifier(BloodLogic.WITHDRAWAL)
                    && !c.player.getAttribute(Attributes.ATTACK_DAMAGE).hasModifier(BloodLogic.WITHDRAWAL),
                    "Real milk drinking left withdrawal behind");
            capture(c, "golden-blood-milk-cured.png");
        }
        else if (ticks == 635)
        {
            health = c.player.getHealth();
            server.execute(() -> server.getPlayerList().getPlayers().forEach(p ->
            {
                p.teleportTo(server.overworld(), -2.5, 100, 4.5, 0, 0);
                p.setAirSupply(1);
            }));
        }
        else if (ticks == 665)
        {
            require(!c.player.isOnFire() && c.player.getHealth() < health, "Blood does not drown, or it burns");
            capture(c, "blood-underwater.png");
            server.execute(() -> server.getPlayerList().getPlayers()
                    .forEach(p -> p.teleportTo(server.overworld(), .5, 104, -3.5, 0, 35)));
        }
        else if (ticks == 690)
        {
            capture(c, "blood-finished.png");
            System.out.println("Blood connected-client smoke passed");
            c.stop();
        }
    }

    private static void stage(Minecraft c, int amp)
    {
        var e = c.player.getEffect(ModMobEffects.REGENERATION);
        require(e != null && e.getAmplifier() == amp, "Wrong synced holy stage: " + amp);
    }

    private static void assets(Minecraft c)
    {
        for (var type : List.of(ModFluids.BLOOD_TYPE.get(), ModFluids.GOLDEN_TYPE.get()))
        {
            var ext = IClientFluidTypeExtensions.of(type);
            for (var id : List.of(ext.getStillTexture(), ext.getFlowingTexture()))
            {
                var sprite = c.getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply(id);
                require(sprite.contents().name().equals(id) && sprite.contents().getUniqueFrames().count() == 16,
                        "Missing or nonanimated fluid sprite: " + id);
                int size = id.equals(ext.getStillTexture()) ? 16 : 32;
                require(sprite.contents().width() == size && sprite.contents().height() == size,
                        "Fluid pixel density must match vanilla: " + id);
            }
        }
        for (var item : List.of(ModItems.BLOOD_BUCKET.get(), ModItems.GOLDEN_BUCKET.get(),
                ModBlocks.COAGULATED_BLOOD.get().asItem(), ModBlocks.COAGULATED_GOLDEN_BLOOD.get().asItem()))
        {
            require(c.getItemRenderer().getModel(new ItemStack(item), c.level, c.player, 0) != c.getModelManager()
                    .getMissingModel(), "Missing blood bucket model");
        }
    }

    private static void capture(Minecraft c, String name)
    {
        try
        {
            var p = c.gameDirectory.toPath().resolve("screenshots").resolve(name);
            Files.createDirectories(p.getParent());
            try (var image = Screenshot.takeScreenshot(c.getMainRenderTarget()))
            {
                image.writeToFile(p);
            }
        }
        catch (IOException e)
        {
            throw new UncheckedIOException(e);
        }
    }

    private static void require(boolean value, String message)
    {
        if (!value)
        {
            Minecraft.getInstance().options.keyUse.setDown(false);
            throw new IllegalStateException(message);
        }
    }
}
