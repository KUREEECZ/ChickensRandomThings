package com.chicken.randomthings;

import com.chicken.randomthings.enchantment.ModEnchantments;
import com.chicken.randomthings.registry.ModBlocks;
import com.chicken.randomthings.scraping.ScrapingLogic;
import com.chicken.randomthings.scraping.ScrapingMenu;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(ChickensRandomThings.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ScrapingGameTests
{

    private static ItemStack tool(GameTestHelper helper)
    {
        var tool = new ItemStack(Items.DIAMOND_PICKAXE);
        tool.setDamageValue(123);
        tool.set(DataComponents.CUSTOM_NAME, Component.literal("Keep this name"));
        tool.set(DataComponents.REPAIR_COST, 19);
        var tag = new CompoundTag();
        tag.putString("preserve", "custom metadata");
        tool.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        tool.enchant(EnchantmentGameTests.enchantment(helper, Enchantments.MENDING), 1);
        tool.enchant(EnchantmentGameTests.enchantment(helper, Enchantments.UNBREAKING), 3);
        return tool;
    }

    private static ScrapingMenu menu(GameTestHelper helper, Player player, ItemStack source, int books)
    {
        var menu = new ScrapingMenu(1, player.getInventory());
        menu.getSlot(0).set(source);
        menu.getSlot(1).set(new ItemStack(Items.BOOK, books));
        return menu;
    }

    private static int count(Player player, Item item)
    {
        return player.getInventory().items.stream().filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    @GameTest(template = "empty")
    public static void firstTooltipEnchantmentPreservesDataAndChargesOnlyOnce(GameTestHelper helper)
    {
        var player = EnchantmentGameTests.player(helper);
        player.giveExperienceLevels(20);
        ItemStack original = tool(helper);
        var menu = menu(helper, player, original.copy(), 5);
        var unbreaking = EnchantmentGameTests.enchantment(helper, Enchantments.UNBREAKING);
        var mending = EnchantmentGameTests.enchantment(helper, Enchantments.MENDING);
        helper.assertTrue(menu.cost() == 3 && player.experienceLevel == 20 && menu.getSlot(1).getItem().getCount() == 5,
                "Preview charged levels or consumed books, or used the wrong anvil-book multiplier");
        var result = EnchantmentHelper.getEnchantmentsForCrafting(menu.getSlot(2).getItem());
        helper.assertTrue(result.size() == 1 && result.getLevel(unbreaking) == 3,
                "First extraction does not match vanilla tooltip order");
        menu.clicked(2, 0, ClickType.PICKUP, player);
        helper.assertTrue(
                player.experienceLevel == 17 && menu.paid() && menu.getSlot(0).getItem().isEmpty()
                        && menu.getSlot(1).getItem().getCount() == 4,
                "First pickup did not commit exactly one extraction");
        ItemStack remainder = menu.getSlot(3).getItem();
        var expected = original.copy();
        EnchantmentHelper.updateEnchantments(expected, enchantments -> enchantments.set(unbreaking, 0));
        helper.assertTrue(
                ItemStack.matches(expected, remainder)
                        && EnchantmentHelper.getEnchantmentsForCrafting(remainder).getLevel(mending) == 1,
                "Durability, name, repair cost, custom data, or other enchantments changed");
        // Put the extracted book in the inventory.
        menu.clicked(4, 0, ClickType.PICKUP, player);
        menu.clicked(3, 0, ClickType.PICKUP, player);
        helper.assertTrue(player.experienceLevel == 17 && !menu.paid(), "Second output charged XP again");
        menu.removed(player);
        helper.assertTrue(count(player, Items.DIAMOND_PICKAXE) == 1 && count(player, Items.ENCHANTED_BOOK) == 1
                && count(player, Items.BOOK) == 4, "Collecting both outputs duplicated or lost an item");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void closingReturnsInputsOrPaidOutputWithoutCreatingPreviewItems(GameTestHelper helper)
    {
        var previewPlayer = EnchantmentGameTests.player(helper);
        previewPlayer.giveExperienceLevels(20);
        var preview = menu(helper, previewPlayer, tool(helper), 5);
        preview.removed(previewPlayer);
        helper.assertTrue(
                previewPlayer.experienceLevel == 20 && count(previewPlayer, Items.ENCHANTED_BOOK) == 0
                        && count(previewPlayer, Items.DIAMOND_PICKAXE) == 1 && count(previewPlayer, Items.BOOK) == 5,
                "Closing claimed unpurchased previews");
        for (int first : new int[] { 2, 3 })
        {
            var player = EnchantmentGameTests.player(helper);
            player.giveExperienceLevels(20);
            var menu = menu(helper, player, tool(helper), 5);
            menu.quickMoveStack(player, first);
            menu.removed(player);
            helper.assertTrue(
                    player.experienceLevel == 17 && count(player, Items.ENCHANTED_BOOK) == 1
                            && count(player, Items.DIAMOND_PICKAXE) == 1 && count(player, Items.BOOK) == 4,
                    "Closing after one paid output lost or duplicated the other");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hotbarPickupAndFullInventoryShiftClickAreSafe(GameTestHelper helper)
    {
        var player = EnchantmentGameTests.player(helper);
        player.giveExperienceLevels(20);
        var menu = menu(helper, player, tool(helper), 2);
        menu.clicked(2, 0, ClickType.SWAP, player);
        helper.assertTrue(
                player.getInventory().getItem(0).is(Items.ENCHANTED_BOOK) && player.experienceLevel == 17 && menu.paid()
                        && menu.getSlot(0).getItem().isEmpty() && menu.getSlot(2).getItem().isEmpty(),
                "Number-key pickup bypassed payment or consumption");
        menu.quickMoveStack(player, 3);
        menu.removed(player);
        helper.assertTrue(count(player, Items.ENCHANTED_BOOK) == 1 && count(player, Items.DIAMOND_PICKAXE) == 1,
                "Hotbar pickup duplicated an output");
        var full = EnchantmentGameTests.player(helper);
        full.giveExperienceLevels(20);
        for (int i = 0; i < 36; i++)
        {
            full.getInventory().setItem(i, new ItemStack(Items.STONE, 64));
        }
        var blocked = menu(helper, full, tool(helper), 2);
        helper.assertTrue(
                blocked.quickMoveStack(full, 2).isEmpty() && full.experienceLevel == 20 && !blocked.paid()
                        && blocked.getSlot(0).hasItem() && blocked.getSlot(1).getItem().getCount() == 2,
                "Full inventory shift-click consumed resources");
        blocked.clicked(2, 0, ClickType.CLONE, full);
        helper.assertTrue(blocked.getCarried().isEmpty() && full.experienceLevel == 20,
                "Survival can clone preview books");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void repeatedScrapingExtractsEachEnchantmentExactlyOnce(GameTestHelper helper)
    {
        var player = EnchantmentGameTests.player(helper);
        player.giveExperienceLevels(20);
        var menu = menu(helper, player, tool(helper), 4);
        menu.quickMoveStack(player, 3);
        menu.quickMoveStack(player, 2);
        int sourceSlot = -1;
        for (int i = 4; i < 40; i++)
        {
            if (menu.getSlot(i).getItem().is(Items.DIAMOND_PICKAXE))
            {
                sourceSlot = i;
                break;
            }
        }
        helper.assertTrue(sourceSlot >= 0, "Retained item was not delivered");
        menu.quickMoveStack(player, sourceSlot);
        helper.assertTrue(menu.cost() == 2, "Second extraction must use Mending's book cost");
        menu.quickMoveStack(player, 2);
        menu.quickMoveStack(player, 3);
        menu.removed(player);
        helper.assertTrue(
                player.experienceLevel == 15 && count(player, Items.ENCHANTED_BOOK) == 2
                        && count(player, Items.DIAMOND_PICKAXE) == 1 && count(player, Items.BOOK) == 2,
                "Repeated extraction duplicated books or lost the item");
        helper.assertTrue(player.getInventory().items.stream().filter(stack -> stack.is(Items.DIAMOND_PICKAXE))
                .noneMatch(ScrapingLogic::enchanted), "Tool retained extracted enchantments");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void stackableSoulboundAndCursedOrStoredEnchantmentsWork(GameTestHelper helper)
    {
        var player = EnchantmentGameTests.player(helper);
        player.giveExperienceLevels(100);
        var dirt = new ItemStack(Items.DIRT, 64);
        dirt.enchant(EnchantmentGameTests.enchantment(helper, ModEnchantments.SOULBOUND), 1);
        player.getInventory().setItem(0, dirt);
        var menu = new ScrapingMenu(1, player.getInventory());
        menu.getSlot(1).set(new ItemStack(Items.BOOK, 2));
        menu.quickMoveStack(player, 31);
        helper.assertTrue(
                menu.getSlot(0).getItem().getCount() == 1 && player.getInventory().getItem(0).getCount() == 63,
                "Stackable source input did not split off one item");
        menu.quickMoveStack(player, 2);
        menu.quickMoveStack(player, 3);
        menu.removed(player);
        helper.assertTrue(
                count(player, Items.ENCHANTED_BOOK) == 1 && player.getInventory().getItem(0).getCount() == 63
                        && ScrapingLogic.enchanted(player.getInventory().getItem(0)),
                "Stacked Soulbound made multiple books or changed the rest of the stack");
        var stored = new ItemStack(Items.ENCHANTED_BOOK);
        stored.enchant(EnchantmentGameTests.enchantment(helper, Enchantments.MENDING), 1);
        stored.enchant(EnchantmentGameTests.enchantment(helper, Enchantments.UNBREAKING), 3);
        var extracted = ScrapingLogic.create(stored, new ItemStack(Items.BOOK), helper.getLevel().registryAccess());
        helper.assertTrue(
                extracted != null && extracted.item().is(Items.ENCHANTED_BOOK)
                        && EnchantmentHelper.getEnchantmentsForCrafting(extracted.item()).size() == 1
                        && EnchantmentHelper.getEnchantmentsForCrafting(extracted.item())
                                .getLevel(EnchantmentGameTests.enchantment(helper, Enchantments.MENDING)) == 1,
                "Splitting a multi-enchantment book did not retain its other enchantment");
        var cursed = new ItemStack(Items.DIAMOND_HELMET);
        cursed.enchant(EnchantmentGameTests.enchantment(helper, Enchantments.BINDING_CURSE), 1);
        helper.assertTrue(
                ScrapingLogic.create(cursed, new ItemStack(Items.BOOK), helper.getLevel().registryAccess()) != null,
                "Curses cannot be extracted");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void singleEnchantmentBooksCannotBeInsertedOrScraped(GameTestHelper helper)
    {
        var player = EnchantmentGameTests.player(helper);
        player.giveExperienceLevels(20);
        var single = new ItemStack(Items.ENCHANTED_BOOK);
        single.enchant(EnchantmentGameTests.enchantment(helper, Enchantments.MENDING), 1);
        var menu = new ScrapingMenu(1, player.getInventory());
        menu.getSlot(1).set(new ItemStack(Items.BOOK, 2));
        helper.assertTrue(!menu.getSlot(0).mayPlace(single)
                && ScrapingLogic.create(single, new ItemStack(Items.BOOK), helper.getLevel().registryAccess()) == null,
                "Single-enchantment book accepted by input slot or extraction logic");
        menu.setCarried(single.copy());
        menu.clicked(0, 0, ClickType.PICKUP, player);
        helper.assertTrue(!menu.getSlot(0).hasItem() && ItemStack.matches(menu.getCarried(), single),
                "Manual insertion accepted a single-enchantment book");
        menu.setCarried(ItemStack.EMPTY);
        player.getInventory().setItem(0, single.copy());
        menu.quickMoveStack(player, 31);
        helper.assertTrue(!menu.getSlot(0).hasItem(), "Shift-click inserted a single-enchantment book");
        // Even a direct input replacement cannot produce or purchase a useless
        // extraction.
        menu.getSlot(0).set(single.copy());
        menu.clicked(2, 0, ClickType.PICKUP, player);
        helper.assertTrue(
                menu.cost() == 0 && !menu.getSlot(2).hasItem() && !menu.getSlot(3).hasItem()
                        && menu.getCarried().isEmpty() && player.experienceLevel == 20
                        && menu.getSlot(1).getItem().getCount() == 2,
                "Rejected book produced outputs or consumed XP/books");
        var multi = single.copy();
        multi.enchant(EnchantmentGameTests.enchantment(helper, Enchantments.UNBREAKING), 3);
        helper.assertTrue(menu.getSlot(0).mayPlace(multi), "Multi-enchantment book cannot be inserted");
        menu.getSlot(0).set(multi);
        menu.clicked(3, 0, ClickType.PICKUP, player);
        helper.assertTrue(
                menu.paid() && player.experienceLevel == 17 && ItemStack.matches(menu.getCarried(), single)
                        && !menu.getSlot(0).mayPlace(menu.getCarried()),
                "Split book's single-enchantment remainder can be scraped again");
        var tool = new ItemStack(Items.DIAMOND_PICKAXE);
        tool.enchant(EnchantmentGameTests.enchantment(helper, Enchantments.MENDING), 1);
        helper.assertTrue(menu.getSlot(0).mayPlace(tool)
                && ScrapingLogic.create(tool, new ItemStack(Items.BOOK), helper.getLevel().registryAccess()) != null,
                "Single-enchantment tools should remain scrapable");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void insufficientLevelsInvalidStacksAndCostsAboveFortyAreHandled(GameTestHelper helper)
    {
        var player = EnchantmentGameTests.player(helper);
        var menu = menu(helper, player, tool(helper), 2);
        menu.clicked(2, 0, ClickType.PICKUP, player);
        helper.assertTrue(
                menu.getCarried().isEmpty() && menu.getSlot(0).hasItem() && menu.getSlot(1).getItem().getCount() == 2,
                "Unaffordable output was claimable");
        var large = new ItemStack(Items.DIAMOND_PICKAXE);
        large.enchant(EnchantmentGameTests.enchantment(helper, Enchantments.UNBREAKING), 255);
        menu.getSlot(0).set(large);
        player.giveExperienceLevels(300);
        helper.assertTrue(menu.cost() == 255, "Large cost was truncated or capped at 40");
        menu.quickMoveStack(player, 2);
        helper.assertTrue(player.experienceLevel == 45 && menu.paid(), "High-cost extraction did not charge correctly");
        menu.quickMoveStack(player, 3);
        var invalid = new ItemStack(Items.DIRT, 2);
        invalid.enchant(EnchantmentGameTests.enchantment(helper, ModEnchantments.SOULBOUND), 1);
        menu.getSlot(0).set(invalid);
        helper.assertTrue(!menu.getSlot(2).hasItem(), "Malformed source stack can create bulk results");
        menu.getSlot(0).set(tool(helper));
        menu.getSlot(1).set(new ItemStack(Items.ENCHANTED_BOOK));
        helper.assertTrue(!menu.getSlot(2).hasItem(), "Enchanted book accepted in blank-book slot");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void enchantingTableHeightRecipeAndDistanceValidity(GameTestHelper helper)
    {
        BlockPos pos = new BlockPos(3, 1, 4);
        var block = ModBlocks.SCRAPING_TABLE.get();
        helper.setBlock(pos, block);
        var player = EnchantmentGameTests.player(helper);
        var state = helper.getBlockState(pos);
        var vanilla = Blocks.ENCHANTING_TABLE.defaultBlockState();
        var level = helper.getLevel();
        var absolute = helper.absolutePos(pos);
        helper.assertTrue(
                !Shapes.joinIsNotEmpty(state.getShape(level, absolute), vanilla.getShape(level, absolute),
                        BooleanOp.NOT_SAME)
                        && !Shapes.joinIsNotEmpty(state.getCollisionShape(level, absolute),
                                vanilla.getCollisionShape(level, absolute), BooleanOp.NOT_SAME),
                "Scraping table selection and collision must match the enchanting table's height and footprint");
        helper.assertTrue(level.getBlockEntity(absolute) == null, "Scraping table should not need a block entity");
        var menu = new ScrapingMenu(1, player.getInventory(),
                ContainerLevelAccess.create(helper.getLevel(), helper.absolutePos(pos)));
        helper.assertTrue(menu.stillValid(player), "Nearby table not usable");
        helper.setBlock(pos, Blocks.AIR);
        helper.assertTrue(!menu.stillValid(player), "Removed table still usable");
        for (var log : List.of(Items.OAK_LOG, Items.STRIPPED_BIRCH_LOG, Items.WARPED_STEM, Items.DARK_OAK_WOOD))
        {
            var iron = new ItemStack(Items.IRON_INGOT);
            var input = CraftingInput.of(3, 3,
                    List.of(iron, iron, iron, new ItemStack(log), new ItemStack(Items.CRAFTING_TABLE),
                            new ItemStack(Items.SPRUCE_LOG), new ItemStack(Items.ACACIA_LOG), ItemStack.EMPTY,
                            new ItemStack(log)));
            var result = helper.getLevel().getRecipeManager()
                    .getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel()).orElseThrow().value()
                    .assemble(input, helper.getLevel().registryAccess());
            helper.assertTrue(result.is(block.asItem()) && result.getCount() == 1,
                    "Table recipe must accept mixed log types: " + log);
        }
        helper.succeed();
    }
}
