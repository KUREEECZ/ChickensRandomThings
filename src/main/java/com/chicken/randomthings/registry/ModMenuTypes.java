package com.chicken.randomthings.registry;

import com.chicken.randomthings.ChickensRandomThings;
import com.chicken.randomthings.scraping.ScrapingMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Deferred registration of the mod's menu types.
 */
public final class ModMenuTypes
{

    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU,
            ChickensRandomThings.MOD_ID);
    public static final DeferredHolder<MenuType<?>, MenuType<ScrapingMenu>> SCRAPING_MENU = MENUS
            .register("scraping_table", () -> new MenuType<>(ScrapingMenu::new, FeatureFlags.DEFAULT_FLAGS));

    private ModMenuTypes()
    {
    }
}
