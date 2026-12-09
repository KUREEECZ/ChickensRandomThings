package com.chicken.randomthings.config;

import com.chicken.randomthings.ChickensRandomThings;
import com.chicken.randomthings.block.ScrapingTableBlock;
import com.chicken.randomthings.block.SimpleLightBlock;
import com.chicken.randomthings.block.WindowBlock;
import com.chicken.randomthings.blood.BloodBucketItem;
import com.chicken.randomthings.blood.BloodInteractions;
import com.chicken.randomthings.emitter.EmitterBlock;
import com.chicken.randomthings.gate.GateToolItem;
import com.chicken.randomthings.gate.ModularGateBlock;
import com.chicken.randomthings.registry.ModBlocks;
import com.chicken.randomthings.sign.MetalSignBlock;
import com.chicken.randomthings.sign.MetalWallSignBlock;
import com.chicken.randomthings.sign.StyledSign;
import com.chicken.randomthings.toybox.ToyboxItem;
import java.util.HashMap;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;

@EventBusSubscriber(modid = ChickensRandomThings.MOD_ID)
public final class FeatureAvailability
{

    private FeatureAvailability()
    {
    }

    public static boolean isDisabledContent(ItemStack stack)
    {
        if (stack.getItem() instanceof BloodBucketItem bucket)
        {
            return !BloodInteractions.enabled(bucket.golden);
        }
        if (stack.is(ModBlocks.COAGULATED_BLOOD.get().asItem()))
        {
            return !Feature.BLOOD.isEnabled();
        }
        if (stack.is(ModBlocks.COAGULATED_GOLDEN_BLOOD.get().asItem()))
        {
            return !Feature.GOLDEN_BLOOD.isEnabled();
        }
        if (stack.getItem() instanceof ToyboxItem)
        {
            return !Feature.TOYBOX.isEnabled();
        }
        if (stack.getItem() instanceof GateToolItem)
        {
            return !Feature.MODULAR_GATES.isEnabled();
        }
        if (stack.getItem() instanceof BlockItem item && item.getBlock() instanceof ModularGateBlock)
        {
            return !Feature.MODULAR_GATES.isEnabled();
        }
        if (stack.getItem() instanceof BlockItem item && item.getBlock() instanceof StyledSign sign)
        {
            return !sign.style().feature().isEnabled();
        }
        if (stack.getItem() instanceof BlockItem item
                && (item.getBlock() instanceof MetalSignBlock || item.getBlock() instanceof MetalWallSignBlock))
        {
            return !Feature.METAL_SIGNS.isEnabled();
        }
        if (stack.getItem() instanceof BlockItem item && item.getBlock() instanceof ScrapingTableBlock)
        {
            return !Feature.SCRAPING_TABLE.isEnabled();
        }
        if (stack.getItem() instanceof BlockItem item && item.getBlock() instanceof SimpleLightBlock)
        {
            return !Feature.SIMPLE_LIGHTS.isEnabled();
        }
        if (stack.getItem() instanceof BlockItem item && item.getBlock() instanceof EmitterBlock)
        {
            return !Feature.PARTICLE_EMITTER.isEnabled();
        }
        if (stack.getItem() instanceof BlockItem item && item.getBlock() instanceof WindowBlock block)
        {
            return !Feature.forEffect(block.effect()).isEnabled();
        }
        for (var entry : stack.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY).entrySet())
        {
            if (!FeatureConfig.isEnchantmentEnabled(entry.getKey()))
            {
                return true;
            }
        }
        return false;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void serverStarting(ServerAboutToStartEvent event)
    {
        // SERVER config loads after initial datapack parsing, so applying recipe JSON
        // conditions during parsing would read the wrong configuration on first
        // startup.
        apply(event.getServer());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void synchronizeDatapacks(OnDatapackSyncEvent event)
    {
        // Runs after /reload and before tags/recipes go to joining or existing clients.
        apply(event.getPlayerList().getServer());
    }

    private static void apply(MinecraftServer server)
    {
        var recipes = server.getRecipeManager();
        var allowed = recipes.getRecipes().stream()
                .filter(recipe -> !isDisabledContent(recipe.value().getResultItem(server.registryAccess()))).toList();
        if (allowed.size() != recipes.getRecipes().size())
        {
            recipes.replaceRecipes(allowed);
        }
        if (!Feature.SOULBOUND.isEnabled() || !Feature.UNUSING.isEnabled())
        {
            var enchantments = server.registryAccess().registryOrThrow(Registries.ENCHANTMENT);
            var tags = new HashMap<TagKey<Enchantment>, List<Holder<Enchantment>>>();
            enchantments.getTags().forEach(pair -> tags.put(pair.getFirst(),
                    pair.getSecond().stream().filter(FeatureConfig::isEnchantmentEnabled).toList()));
            // Keep the enchantment registry entries for saved stacks; remove them from
            // acquisition tags, including custom pack tags and the experimental trades.
            enchantments.bindTags(tags);
        }
    }

    @SubscribeEvent
    public static void existingTrades(PlayerInteractEvent.EntityInteract event)
    {
        if (!event.getLevel().isClientSide && event.getTarget() instanceof AbstractVillager merchant)
        {
            merchant.getOffers().removeIf(offer -> isDisabledContent(offer.getResult()));
        }
    }
}
