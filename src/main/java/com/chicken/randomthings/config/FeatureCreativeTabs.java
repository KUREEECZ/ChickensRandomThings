package com.chicken.randomthings.config;

import java.util.ArrayList;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;

public final class FeatureCreativeTabs
{

    private FeatureCreativeTabs()
    {
    }

    public static void filter(BuildCreativeModeTabContentsEvent event)
    {
        // Vanilla's Ingredients tab also lists enchanted books from the entire
        // registry.
        var entries = new ArrayList<ItemStack>(event.getParentEntries());
        entries.addAll(event.getSearchEntries());
        for (ItemStack entry : entries)
        {
            if (FeatureAvailability.isDisabledContent(entry))
            {
                event.remove(entry, CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
            }
        }
    }
}
