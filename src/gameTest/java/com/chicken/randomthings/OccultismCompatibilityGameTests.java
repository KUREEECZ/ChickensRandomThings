package com.chicken.randomthings;

import com.chicken.randomthings.enchantment.ModEnchantments;
import java.lang.reflect.Field;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.IItemHandlerModifiable;

/**
 * Runs against the real optional mod without adding it to the release
 * dependencies.
 */
@GameTestHolder(ChickensRandomThings.MOD_ID)
@PrefixGameTestTemplate(false)
public final class OccultismCompatibilityGameTests
{
    @GameTest(template = "empty")
    public static void depletedFoliotStopsMiningAndRepairResumesProduction(GameTestHelper helper) throws Exception
    {
        if (!ModList.get().isLoaded("occultism"))
        {
            helper.succeed();
            return;
        }
        var pos = new BlockPos(3, 2, 3);
        helper.setBlock(pos, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("occultism:dimensional_mineshaft")));
        var entity = helper.getLevel().getBlockEntity(helper.absolutePos(pos));
        var type = entity.getClass();
        var input = (IItemHandlerModifiable) type.getField("inputHandler").get(entity);
        var output = (IItemHandler) type.getField("outputHandler").get(entity);
        var tick = type.getMethod("tick");
        Field miningTime = type.getField("miningTime");
        var miner = new ItemStack(
                BuiltInRegistries.ITEM.get(ResourceLocation.parse("occultism:miner_foliot_unspecialized")));
        miner.enchant(EnchantmentGameTests.enchantment(helper, ModEnchantments.UNUSING), 1);
        input.setStackInSlot(0, miner);

        tick.invoke(entity);
        miningTime.setInt(entity, 1);
        tick.invoke(entity);
        int produced = count(output);
        helper.assertTrue(produced > 0 && miner.getDamageValue() > 0, "Healthy foliot fixture did not mine loot");

        miner.setDamageValue(miner.getMaxDamage() - ModEnchantments.UNUSING_RESERVE);
        int damage = miner.getDamageValue();
        for (int i = 0; i < 30; i++)
        {
            miningTime.setInt(entity, 1);
            tick.invoke(entity);
        }
        helper.assertTrue(
                miningTime.getInt(entity) == 0 && miner.getDamageValue() == damage && count(output) == produced,
                "Depleted Unusing miner continued mining, changed durability or generated free loot");

        miner.setDamageValue(0);
        tick.invoke(entity);
        helper.assertTrue(miningTime.getInt(entity) > 0, "Repaired foliot did not restart");
        miningTime.setInt(entity, 1);
        tick.invoke(entity);
        helper.assertTrue(count(output) > produced && miner.getDamageValue() > 0,
                "Repaired foliot did not resume normal production");
        helper.succeed();
    }

    private static int count(IItemHandler inventory)
    {
        int count = 0;
        for (int slot = 0; slot < inventory.getSlots(); slot++)
        {
            count += inventory.getStackInSlot(slot).getCount();
        }
        return count;
    }
}
