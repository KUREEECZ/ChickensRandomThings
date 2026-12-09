package com.chicken.randomthings.enchantment;

import com.chicken.randomthings.ChickensRandomThings;
import com.chicken.randomthings.block.WindowBlock;
import com.chicken.randomthings.config.Feature;
import com.chicken.randomthings.config.FeatureAvailability;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.entity.player.UseItemOnBlockEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

@EventBusSubscriber(modid = ChickensRandomThings.MOD_ID)
public final class EnchantmentEvents
{

    private EnchantmentEvents()
    {
    }

    public static boolean blocksUse(Player player, ItemStack stack)
    {
        return (player == null || !player.hasInfiniteMaterials()) && ModEnchantments.isInactive(stack);
    }

    @SubscribeEvent
    public static void clonePlayer(PlayerEvent.Clone event)
    {
        Player original = event.getOriginal();
        if (!event.isWasDeath() || original.isSpectator()
                || original.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY))
        {
            return;
        }
        var oldInventory = original.getInventory();
        var inventory = event.getEntity().getInventory();
        for (int slot = 0; slot < oldInventory.getContainerSize(); slot++)
        {
            ItemStack stack = oldInventory.getItem(slot);
            if (!ModEnchantments.has(stack, ModEnchantments.SOULBOUND))
            {
                continue;
            }
            // Restore items already retained before a config change too. With Soulbound
            // disabled, normal deaths leave no retained items here. Move, rather than copy,
            // so repeated clone callbacks cannot duplicate retained items.
            oldInventory.setItem(slot, ItemStack.EMPTY);
            ItemStack displaced = inventory.getItem(slot);
            inventory.setItem(slot, stack);
            if (!displaced.isEmpty() && !inventory.add(displaced))
            {
                event.getEntity().drop(displaced, false);
            }
        }
    }

    @SubscribeEvent
    public static void attack(AttackEntityEvent event)
    {
        if (blocksUse(event.getEntity(), event.getEntity().getMainHandItem()))
        {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void startMining(PlayerInteractEvent.LeftClickBlock event)
    {
        if (blocksUse(event.getEntity(), event.getItemStack()))
        {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void breakBlock(BlockEvent.BreakEvent event)
    {
        if (blocksUse(event.getPlayer(), event.getPlayer().getMainHandItem()))
        {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void useOnBlock(UseItemOnBlockEvent event)
    {
        if (blocksUse(event.getPlayer(), event.getItemStack()))
        {
            // Allow ordinary empty-hand block interactions such as opening a chest.
            event.cancelWithResult(event.getUsePhase() == UseItemOnBlockEvent.UsePhase.BLOCK
                    ? ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION
                    : ItemInteractionResult.FAIL);
        }
    }

    @SubscribeEvent
    public static void interact(PlayerInteractEvent.EntityInteract event)
    {
        if (blocksUse(event.getEntity(), event.getItemStack()))
        {
            event.setCancellationResult(InteractionResult.FAIL);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void interactSpecific(PlayerInteractEvent.EntityInteractSpecific event)
    {
        if (blocksUse(event.getEntity(), event.getItemStack()))
        {
            event.setCancellationResult(InteractionResult.FAIL);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void startUsing(LivingEntityUseItemEvent.Start event)
    {
        if (!event.getEntity().hasInfiniteMaterials() && ModEnchantments.isInactive(event.getItem()))
        {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void continueUsing(LivingEntityUseItemEvent.Tick event)
    {
        if (!event.getEntity().hasInfiniteMaterials() && ModEnchantments.isInactive(event.getItem()))
        {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void attributes(ItemAttributeModifierEvent event)
    {
        if (!ModEnchantments.isInactive(event.getItemStack()))
        {
            return;
        }
        // Retain modifier IDs with neutral values: equipment-change removal must still
        // find the same IDs when a depleted item is repaired or unequipped.
        for (var entry : List.copyOf(event.getModifiers()))
        {
            event.replaceModifier(entry.attribute(),
                    new AttributeModifier(entry.modifier().id(), 0, entry.modifier().operation()), entry.slot());
        }
    }

    @SubscribeEvent
    public static void tooltip(ItemTooltipEvent event)
    {
        ItemStack stack = event.getItemStack();
        boolean alreadyExplained = stack.getItem() instanceof BlockItem item
                && item.getBlock() instanceof WindowBlock block && !Feature.forEffect(block.effect()).isEnabled();
        if (!alreadyExplained && (FeatureAvailability.isDisabledContent(stack)
                || !Feature.SOULBOUND.isEnabled() && ModEnchantments.has(stack, ModEnchantments.SOULBOUND)
                || !Feature.UNUSING.isEnabled() && ModEnchantments.has(stack, ModEnchantments.UNUSING)))
        {
            event.getToolTip().add(Component.translatable("tooltip.chickensrandomthings.feature_disabled")
                    .withStyle(ChatFormatting.RED));
        }
        if (ModEnchantments.isInactive(event.getItemStack()))
        {
            event.getToolTip().add(Component.translatable("tooltip.chickensrandomthings.unusing_inactive")
                    .withStyle(ChatFormatting.RED));
        }
    }
}
