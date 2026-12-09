package com.chicken.randomthings;

import com.chicken.randomthings.block.WindowBlock;
import com.chicken.randomthings.block.WindowBlockEntity;
import com.chicken.randomthings.blood.BloodLogic;
import com.chicken.randomthings.config.Feature;
import com.chicken.randomthings.config.FeatureAvailability;
import com.chicken.randomthings.emitter.EmitterBlock;
import com.chicken.randomthings.emitter.EmitterNetwork;
import com.chicken.randomthings.enchantment.ModEnchantments;
import com.chicken.randomthings.gate.GateController;
import com.chicken.randomthings.gate.GateRedstone;
import com.chicken.randomthings.gate.GateState;
import com.chicken.randomthings.gate.ModularGateBlock;
import com.chicken.randomthings.registry.ModBlocks;
import com.chicken.randomthings.registry.ModItems;
import com.chicken.randomthings.registry.ModMobEffects;
import com.chicken.randomthings.scraping.ScrapingLogic;
import com.chicken.randomthings.scraping.ScrapingMenu;
import com.chicken.randomthings.toybox.ToyboxNetwork;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Isolated fresh-process suite: gradlew runGameTestServer -PfeatureConfigSmoke.
 */
@GameTestHolder("chickensrandomthings_config")
@PrefixGameTestTemplate(false)
public final class FeatureConfigGameTests
{

    @GameTest(template = "empty")
    public static void disabledContentStaysLoadableButUnavailable(GameTestHelper helper)
    {
        for (Feature feature : Feature.values())
        {
            helper.assertTrue(!feature.isEnabled(), "Config file was not loaded: " + feature);
        }
        verifyAcquisition(helper);
        var player = EnchantmentGameTests.player(helper);
        for (var bucket : List.of(ModItems.BLOOD_BUCKET.get(), ModItems.GOLDEN_BUCKET.get()))
        {
            helper.assertTrue(
                    FeatureAvailability.isDisabledContent(new ItemStack(bucket)) && !bucket.emptyContents(player,
                            helper.getLevel(), helper.absolutePos(new BlockPos(2, 1, 2)), null, new ItemStack(bucket)),
                    "Disabled blood bucket places fluid");
        }
        var reactionPos = new BlockPos(4, 3, 4);
        for (boolean gold : new boolean[] { false, true })
        {
            var blood = (gold ? ModBlocks.GOLDEN_BLOCK : ModBlocks.BLOOD_BLOCK).get();
            var solid = (gold ? ModBlocks.COAGULATED_GOLDEN_BLOOD : ModBlocks.COAGULATED_BLOOD).get();
            helper.assertTrue(FeatureAvailability.isDisabledContent(new ItemStack(solid)),
                    "Disabled coagulated block remains available");
            helper.setBlock(reactionPos, Blocks.AIR);
            helper.setBlock(reactionPos.east(), Blocks.LAVA);
            helper.setBlock(reactionPos, blood);
            helper.assertBlockPresent(blood, reactionPos);
            helper.setBlock(reactionPos, Blocks.AIR);
            helper.setBlock(reactionPos.east(), Blocks.AIR);
        }
        player.addEffect(new MobEffectInstance(ModMobEffects.ADDICTION, 600));
        BloodLogic.update(player);
        helper.assertTrue(!player.hasEffect(ModMobEffects.ADDICTION), "Disabled golden blood keeps addiction active");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.TOYBOX.get()));
        helper.assertTrue(
                FeatureAvailability.isDisabledContent(player.getMainHandItem())
                        && !ToyboxNetwork.arrange(player, ToyboxNetwork.begin(player)),
                "Disabled toybox is still available or interactive");
        helper.assertTrue(FeatureAvailability.isDisabledContent(new ItemStack(ModItems.GATE_TOOL.get())),
                "Disabled gate tool remains available");
        var gatePos = new BlockPos(2, 1, 2);
        helper.setBlock(gatePos.below(), Blocks.STONE);
        helper.setBlock(gatePos, Blocks.AIR);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModBlocks.IRON_GATE.get()));
        var gateSupport = helper.absolutePos(gatePos.below());
        player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(gateSupport).add(0, .5, 0), Direction.UP, gateSupport, false)));
        helper.assertBlockPresent(Blocks.AIR, gatePos);
        helper.setBlock(gatePos, ModBlocks.IRON_GATE.get());
        helper.assertTrue(
                !GateController.toggle(helper.getLevel(), helper.absolutePos(gatePos), player)
                        && helper.getBlockState(gatePos).getValue(ModularGateBlock.STATE) == GateState.CLOSED,
                "Disabled gate still operates");
        helper.setBlock(gatePos.east(), Blocks.REDSTONE_BLOCK);
        GateRedstone.tick(helper.getLevel(), helper.absolutePos(gatePos));
        helper.assertTrue(
                helper.getBlockState(gatePos).getValue(ModularGateBlock.STATE) == GateState.CLOSED
                        && !helper.getBlockState(gatePos).getValue(ModularGateBlock.POWERED),
                "Disabled gate reacts to redstone");
        helper.setBlock(gatePos.east(), Blocks.AIR);
        helper.setBlock(gatePos, Blocks.AIR);
        var signPos = new BlockPos(2, 1, 2);
        var signAbsolute = helper.absolutePos(signPos);
        helper.setBlock(signPos.below(), Blocks.STONE);
        helper.setBlock(signPos, Blocks.AIR);
        var signSupport = signAbsolute.below();
        for (var item : List.of(ModItems.METAL_SIGN_ITEM.get(), ModItems.FUTURISTIC_SIGN_ITEM.get(),
                ModItems.HOLOGRAM_SIGN_ITEM.get()))
        {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
            player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(signSupport).add(0, .5, 0), Direction.UP, signSupport, false)));
            helper.assertBlockPresent(Blocks.AIR, signPos);
        }
        for (var block : List.of(ModBlocks.METAL_SIGN.get(), ModBlocks.METAL_WALL_SIGN.get(),
                ModBlocks.FUTURISTIC_SIGN.get(), ModBlocks.FUTURISTIC_WALL_SIGN.get(), ModBlocks.HOLOGRAM_SIGN.get(),
                ModBlocks.HOLOGRAM_WALL_SIGN.get()))
        {
            helper.setBlock(signPos, block);
            var sign = (SignBlockEntity) helper.getLevel().getBlockEntity(signAbsolute);
            var beforeFront = sign.getFrontText();
            var beforeBack = sign.getBackText();
            block.openTextEdit(player, sign, true);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BLUE_DYE));
            helper.getBlockState(signPos).useItemOn(player.getMainHandItem(), helper.getLevel(), player,
                    InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(signAbsolute), Direction.NORTH, signAbsolute, false));
            helper.assertTrue(
                    sign.getPlayerWhoMayEdit() == null && sign.getFrontText() == beforeFront
                            && sign.getBackText() == beforeBack && player.getMainHandItem().getCount() == 1,
                    "Disabled sign can still be edited or dyed");
        }
        helper.setBlock(signPos, Blocks.AIR);
        for (WindowBlock block : List.of(ModBlocks.SKY_BLOCK.get(), ModBlocks.INVERTED_SKY_BLOCK.get(),
                ModBlocks.VOID_BLOCK.get(), ModBlocks.INVERTED_VOID_BLOCK.get(), ModBlocks.OCEAN_BLOCK.get(),
                ModBlocks.INVERTED_OCEAN_BLOCK.get(), ModBlocks.COLOR_BLOCK.get(),
                ModBlocks.INVERTED_COLOR_BLOCK.get()))
        {
            BlockPos pos = new BlockPos(2, 1, 2);
            for (boolean powered : new boolean[] { false, true })
            {
                var state = block.defaultBlockState().setValue(WindowBlock.POWERED, powered);
                helper.setBlock(pos, state);
                helper.assertTrue(!block.isWindow(state) && state.getRenderShape() == RenderShape.MODEL,
                        "Existing disabled blocks must become ordinary textured cubes");
            }
            helper.setBlock(pos, Blocks.AIR);
            helper.setBlock(pos.below(), Blocks.STONE);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(block));
            BlockPos support = helper.absolutePos(pos.below());
            block.asItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(support).add(0, .5, 0), Direction.UP, support, false)));
            helper.assertBlockPresent(Blocks.AIR, pos);
        }
        CreativeModeTabs.tryRebuildTabContents(helper.getLevel().enabledFeatures(), true,
                helper.getLevel().registryAccess());
        for (var tab : CreativeModeTabs.tabs())
        {
            helper.assertTrue(tab.getDisplayItems().stream().noneMatch(FeatureAvailability::isDisabledContent),
                    "Disabled content remains in a creative tab: " + tab.getDisplayName());
            helper.assertTrue(tab.getSearchTabDisplayItems().stream().noneMatch(FeatureAvailability::isDisabledContent),
                    "Disabled content remains in creative search");
        }
        player.giveExperienceLevels(100);
        var scrapingPos = new BlockPos(2, 1, 2);
        helper.setBlock(scrapingPos, ModBlocks.SCRAPING_TABLE.get());
        helper.assertTrue(helper.getBlockState(scrapingPos).getMenuProvider(helper.getLevel(),
                helper.absolutePos(scrapingPos)) == null, "Disabled Scraping Table still opens its menu");
        var scraping = new ScrapingMenu(1, player.getInventory());
        var enchanted = new ItemStack(Items.DIAMOND_PICKAXE);
        enchanted.enchant(EnchantmentGameTests.enchantment(helper, Enchantments.UNBREAKING), 3);
        scraping.getSlot(0).set(enchanted);
        scraping.getSlot(1).set(new ItemStack(Items.BOOK));
        helper.assertTrue(scraping.getSlot(2).getItem().isEmpty() && !scraping.stillValid(player),
                "Disabled table still extracts enchantments");
        var disabledEnchantment = new ItemStack(Items.DIRT);
        disabledEnchantment.enchant(EnchantmentGameTests.enchantment(helper, ModEnchantments.SOULBOUND), 1);
        helper.assertTrue(ScrapingLogic.create(disabledEnchantment, new ItemStack(Items.BOOK),
                helper.getLevel().registryAccess()) == null, "Scraping can acquire a disabled enchantment");
        helper.setBlock(scrapingPos, Blocks.AIR);
        helper.setBlock(scrapingPos.below(), Blocks.STONE);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModBlocks.SCRAPING_TABLE.get()));
        var scrapingSupport = helper.absolutePos(scrapingPos.below());
        ModBlocks.SCRAPING_TABLE.asItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(
                Vec3.atCenterOf(scrapingSupport).add(0, .5, 0), Direction.UP, scrapingSupport, false)));
        helper.assertBlockPresent(Blocks.AIR, scrapingPos);
        for (var entry : ModBlocks.SIMPLE_LIGHTS.values())
        {
            var block = entry.get();
            var local = new BlockPos(2, 1, 2);
            var absolute = helper.absolutePos(local);
            helper.setBlock(local, block);
            var state = helper.getBlockState(local);
            helper.assertTrue(
                    state.getLightEmission(helper.getLevel(), absolute) == 0
                            && !state.emissiveRendering(helper.getLevel(), absolute),
                    "Disabled light still emits or renders emissively");
            helper.setBlock(local, Blocks.AIR);
            helper.setBlock(local.below(), Blocks.STONE);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(block));
            var support = absolute.below();
            block.asItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(support).add(0, .5, 0), Direction.UP, support, false)));
            helper.assertBlockPresent(Blocks.AIR, local);
        }
        var colorPos = new BlockPos(2, 1, 2);
        helper.setBlock(colorPos, ModBlocks.INVERTED_COLOR_BLOCK.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.RED_DYE));
        helper.getBlockState(colorPos).useItemOn(player.getMainHandItem(), helper.getLevel(), player,
                InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(helper.absolutePos(colorPos)),
                        Direction.UP, helper.absolutePos(colorPos), false));
        helper.assertTrue(((WindowBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(colorPos)))
                .color() == DyeColor.WHITE, "Disabled color windows still accept dye");
        var emitterPos = new BlockPos(2, 1, 2);
        helper.setBlock(emitterPos,
                ModBlocks.PARTICLE_EMITTER.get().defaultBlockState().setValue(EmitterBlock.VISIBLE, false));
        helper.assertTrue(helper.getBlockState(emitterPos).getRenderShape() == RenderShape.MODEL,
                "Disabled hidden emitters must remain visible as inert saved blocks");
        helper.assertTrue(!EmitterNetwork.canEdit(player, helper.absolutePos(emitterPos)),
                "Disabled emitter still accepts edit packets");
        for (var key : List.of(ModEnchantments.SOULBOUND, ModEnchantments.UNUSING))
        {
            AnvilMenu menu = new AnvilMenu(1, player.getInventory(), ContainerLevelAccess.NULL);
            menu.getSlot(0).set(new ItemStack(Items.DIAMOND_PICKAXE));
            menu.getSlot(1).set(EnchantedBookItem
                    .createForEnchantment(new EnchantmentInstance(EnchantmentGameTests.enchantment(helper, key), 1)));
            menu.createResult();
            helper.assertTrue(menu.getSlot(2).getItem().isEmpty(), "Disabled enchantment can still be applied");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void disabledEnchantmentsAreInertAndRetainedSavesAreSafe(GameTestHelper helper)
    {
        var player = EnchantmentGameTests.player(helper);
        ItemStack pickaxe = new ItemStack(Items.DIAMOND_PICKAXE);
        pickaxe.enchant(EnchantmentGameTests.enchantment(helper, ModEnchantments.UNUSING), 1);
        pickaxe.setDamageValue(pickaxe.getMaxDamage() - 1);
        player.setItemInHand(InteractionHand.MAIN_HAND, pickaxe);
        helper.setBlock(new BlockPos(2, 1, 2), Blocks.STONE);
        helper.assertTrue(player.gameMode.destroyBlock(helper.absolutePos(new BlockPos(2, 1, 2))) && pickaxe.isEmpty(),
                "Disabled Unusing still stops normal mining or breakage");
        ItemStack armor = new ItemStack(Items.DIAMOND_CHESTPLATE);
        armor.enchant(EnchantmentGameTests.enchantment(helper, ModEnchantments.UNUSING), 1);
        armor.setDamageValue(armor.getMaxDamage() - 1);
        player.setItemSlot(EquipmentSlot.CHEST, armor);
        player.doTick();
        helper.assertTrue(player.getArmorValue() == 8, "Disabled Unusing still removes armor protection");
        var rule = helper.getLevel().getGameRules().getRule(GameRules.RULE_KEEPINVENTORY);
        boolean previous = rule.get();
        rule.set(false, helper.getLevel().getServer());
        try
        {
            // A dead save may already contain items retained before the pack disabled
            // Soulbound. Finish that respawn safely; future deaths use normal drops.
            var old = EnchantmentGameTests.player(helper);
            ItemStack dirt = new ItemStack(Items.DIRT, 17);
            dirt.enchant(EnchantmentGameTests.enchantment(helper, ModEnchantments.SOULBOUND), 1);
            old.getInventory().setItem(7, dirt);
            old.setHealth(0);
            var respawned = EnchantmentGameTests.player(helper);
            respawned.restoreFrom(old, false);
            helper.assertTrue(ItemStack.matches(respawned.getInventory().getItem(7), dirt),
                    "Retained save lost its items after disabling");
            respawned.setHealth(0);
            respawned.die(respawned.damageSources().generic());
            helper.assertTrue(respawned.getInventory().isEmpty(),
                    "Disabled Soulbound still retains new death inventories");
        }
        finally
        {
            rule.set(previous, helper.getLevel().getServer());
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void datapackReloadKeepsDisabledFeaturesUnavailable(GameTestHelper helper)
    {
        var server = helper.getLevel().getServer();
        server.reloadResources(server.getPackRepository().getSelectedIds()).join();
        verifyAcquisition(helper);
        helper.succeed();
    }

    private static void verifyAcquisition(GameTestHelper helper)
    {
        var recipes = helper.getLevel().getRecipeManager();
        helper.assertTrue(
                recipes.getRecipes().stream()
                        .noneMatch(recipe -> FeatureAvailability
                                .isDisabledContent(recipe.value().getResultItem(helper.getLevel().registryAccess()))),
                "Disabled recipes are still available");
        helper.assertTrue(recipes.byKey(ResourceLocation.withDefaultNamespace("oak_planks")).isPresent(),
                "Vanilla recipes were affected");
        for (var key : List.of(ModEnchantments.SOULBOUND, ModEnchantments.UNUSING))
        {
            var enchantment = EnchantmentGameTests.enchantment(helper, key);
            helper.assertTrue(
                    !enchantment.is(EnchantmentTags.TRADEABLE) && !enchantment.is(EnchantmentTags.ON_RANDOM_LOOT)
                            && !enchantment.is(EnchantmentTags.TREASURE),
                    "Disabled enchantment remains in acquisition pools");
        }
    }
}
