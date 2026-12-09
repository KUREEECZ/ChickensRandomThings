package com.chicken.randomthings.client.scraping;

import com.chicken.randomthings.ChickensRandomThings;
import com.chicken.randomthings.registry.ModMenuTypes;
import com.chicken.randomthings.scraping.ScrapingMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

/**
 * Anvil-style four-slot screen, assembled from vanilla GUI pieces without a
 * rename field.
 */
public final class ScrapingScreen extends AbstractContainerScreen<ScrapingMenu>
{

    private static final ResourceLocation ANVIL = ResourceLocation
            .withDefaultNamespace("textures/gui/container/anvil.png");
    private static final ResourceLocation ERROR = ResourceLocation.withDefaultNamespace("container/anvil/error");
    private static final ResourceLocation CHISEL = ResourceLocation.fromNamespaceAndPath(ChickensRandomThings.MOD_ID,
            "textures/gui/scraping_chisel.png");
    private static final ResourceLocation BOOK_OUTLINE = ResourceLocation
            .fromNamespaceAndPath(ChickensRandomThings.MOD_ID, "textures/gui/scraping_book_outline.png");

    public ScrapingScreen(ScrapingMenu menu, Inventory inventory, Component title)
    {
        super(menu, inventory, title);
        imageWidth = 200;
        imageHeight = 166;
        titleLabelX = 52;
        inventoryLabelX = 20;
    }

    public static void register(RegisterMenuScreensEvent event)
    {
        event.register(ModMenuTypes.SCRAPING_MENU.get(), ScrapingScreen::new);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY)
    {
        int x = leftPos;
        int y = topPos;
        graphics.fill(x, y, x + imageWidth, y + imageHeight, 0xFF373737);
        graphics.fill(x, y, x + imageWidth - 2, y + imageHeight - 2, 0xFFFFFFFF);
        graphics.fill(x + 2, y + 2, x + imageWidth - 2, y + imageHeight - 2, 0xFFC6C6C6);
        // Vanilla player-inventory frames, followed by the four workstation frames.
        graphics.blit(ANVIL, x + 19, y + 83, 7, 83, 162, 76);
        for (int slotX : new int[] { 20, 60, 124, 164 })
        {
            graphics.blit(ANVIL, x + slotX - 1, y + 46, 26, 46, 18, 18);
        }
        if (!menu.getSlot(1).hasItem())
        {
            graphics.blit(BOOK_OUTLINE, x + 60, y + 47, 0, 0, 16, 16, 16, 16);
        }
        graphics.blit(ANVIL, x + 42, y + 49, 53, 49, 12, 12);
        graphics.blit(ANVIL, x + 146, y + 49, 53, 49, 12, 12);
        graphics.blit(ANVIL, x + 88, y + 46, 102, 46, 24, 18);
        graphics.blit(CHISEL, x + 16, y + 12, 32, 32, 0, 0, 16, 16, 16, 16);
        if (!menu.paid() && (menu.getSlot(0).hasItem() || menu.getSlot(1).hasItem()) && !menu.getSlot(2).hasItem())
        {
            graphics.blitSprite(ERROR, x + 86, y + 45, 28, 21);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY)
    {
        graphics.drawString(font, title, titleLabelX, titleLabelY, 0x404040, false);
        var enchantments = EnchantmentHelper
                .getEnchantmentsForCrafting(menu.getSlot(ScrapingMenu.BOOK_RESULT).getItem());
        if (!enchantments.isEmpty())
        {
            var enchantment = enchantments.keySet().iterator().next();
            graphics.drawString(font,
                    font.plainSubstrByWidth(
                            Enchantment.getFullname(enchantment, enchantments.getLevel(enchantment)).getString(), 136),
                    52, 25, 0x5C5C5C, false);
        }
        if (menu.cost() > 0)
        {
            Component text = menu.paid() ? Component.translatable("container.chickensrandomthings.scraping_paid")
                    : Component.translatable("container.repair.cost", menu.cost());
            int color = menu.paid() || menu.affordable() ? 0x80FF20 : 0xFF6060;
            int x = imageWidth - 20 - font.width(text);
            graphics.fill(x - 2, 67, imageWidth - 18, 79, 0x80000000);
            graphics.drawString(font, text, x, 69, color);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick)
    {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }
}
