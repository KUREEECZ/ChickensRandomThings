package com.chicken.randomthings;

import com.chicken.randomthings.blood.BloodLogic;
import com.chicken.randomthings.registry.ModBlocks;
import com.chicken.randomthings.registry.ModFluids;
import com.chicken.randomthings.registry.ModItems;
import com.chicken.randomthings.registry.ModMobEffects;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Vindicator;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(ChickensRandomThings.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BloodGameTests
{

    @GameTest(template = "empty")
    public static void lavaCoagulatesBothBloodsOnEverySideInEitherPlacementOrder(GameTestHelper h)
    {
        var pos = new BlockPos(4, 3, 4);
        for (boolean gold : new boolean[] { false, true })
        {
            for (boolean flowing : new boolean[] { false, true })
            {
                for (boolean lavaFlowing : new boolean[] { false, true })
                {
                    for (boolean bloodFirst : new boolean[] { false, true })
                    {
                        for (var side : Direction.values())
                        {
                            for (int x = -1; x <= 1; x++)
                            {
                                for (int y = -1; y <= 1; y++)
                                {
                                    for (int z = -1; z <= 1; z++)
                                    {
                                        h.setBlock(pos.offset(x, y, z), Blocks.STONE);
                                    }
                                }
                            }
                            var other = pos.relative(side);
                            h.setBlock(pos, Blocks.AIR);
                            h.setBlock(other, Blocks.AIR);
                            var fluid = (gold ? ModFluids.GOLDEN : ModFluids.BLOOD).get();
                            var blood = (flowing ? fluid.getFlowing(5, false) : fluid.getSource(false))
                                    .createLegacyBlock();
                            var lava = (lavaFlowing ? Fluids.FLOWING_LAVA.getFlowing(4, false)
                                    : Fluids.LAVA.getSource(false)).createLegacyBlock();
                            if (bloodFirst)
                            {
                                h.setBlock(pos, blood);
                                h.setBlock(other, lava);
                            }
                            else
                            {
                                h.setBlock(other, lava);
                                h.setBlock(pos, blood);
                            }
                            h.assertBlockPresent(
                                    (gold ? ModBlocks.COAGULATED_GOLDEN_BLOOD : ModBlocks.COAGULATED_BLOOD).get(), pos);
                            h.assertTrue(h.getBlockState(other).equals(lava), "Coagulation consumed the lava: " + side);
                        }
                    }
                }
            }
        }
        for (var block : List.of(ModBlocks.COAGULATED_BLOOD.get(), ModBlocks.COAGULATED_GOLDEN_BLOOD.get()))
        {
            var drops = Block.getDrops(block.defaultBlockState(), h.getLevel(), h.absolutePos(pos), null, null,
                    new ItemStack(Items.IRON_PICKAXE));
            h.assertTrue(drops.size() == 1 && drops.getFirst().is(block.asItem()),
                    "Coagulated blood does not drop itself");
            h.assertTrue(block.defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE),
                    "Missing coagulated-blood tool tag");
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void waterDoesNotCoagulateBloodAndVanillaLavaInteractionsRemain(GameTestHelper h)
    {
        var pos = new BlockPos(4, 3, 4);
        for (boolean gold : new boolean[] { false, true })
        {
            h.setBlock(pos, Blocks.AIR);
            h.setBlock(pos.east(), Blocks.WATER);
            h.setBlock(pos, (gold ? ModBlocks.GOLDEN_BLOCK : ModBlocks.BLOOD_BLOCK).get());
            h.assertBlockPresent((gold ? ModBlocks.GOLDEN_BLOCK : ModBlocks.BLOOD_BLOCK).get(), pos);
        }
        h.setBlock(pos, Blocks.LAVA);
        h.assertBlockPresent(Blocks.OBSIDIAN, pos);
        h.setBlock(pos, Blocks.LAVA.defaultBlockState().setValue(LiquidBlock.LEVEL, 3));
        h.assertBlockPresent(Blocks.COBBLESTONE, pos);
        h.succeed();
    }

    private static Vindicator subject(GameTestHelper h, boolean gold)
    {
        for (int x = 2; x <= 6; x++)
        {
            for (int z = 2; z <= 6; z++)
            {
                h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
                for (int y = 1; y <= 3; y++)
                {
                    h.setBlock(new BlockPos(x, y, z), (gold ? ModBlocks.GOLDEN_BLOCK : ModBlocks.BLOOD_BLOCK).get());
                }
            }
        }
        var e = h.spawn(EntityType.VINDICATOR, new BlockPos(4, 1, 4));
        e.setNoAi(true);
        e.setNoGravity(true);
        return e;
    }

    private static void step(GameTestHelper h, Vindicator e, int ticks, boolean inside)
    {
        var p = h.absolutePos(new BlockPos(inside ? 4 : 9, 1, 4));
        for (int i = 0; i < ticks; i++)
        {
            e.setPos(p.getX() + .5, p.getY(), p.getZ() + .5);
            e.setDeltaMovement(Vec3.ZERO);
            e.tickCount++;
            e.tick();
            BloodLogic.update(e);
        }
    }

    @GameTest(template = "empty")
    public static void recipesAcceptMixedRawMeatAndDoNotDuplicateBuckets(GameTestHelper h)
    {
        var level = h.getLevel();
        var input = CraftingInput.of(2, 2, List.of(new ItemStack(Items.BUCKET), new ItemStack(Items.BEEF),
                new ItemStack(Items.CHICKEN), new ItemStack(Items.MUTTON)));
        var recipe = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level).orElseThrow().value();
        h.assertTrue(recipe.assemble(input, level.registryAccess()).is(ModItems.BLOOD_BUCKET.get()),
                "Mixed raw meats do not craft blood");
        var g = new ItemStack(Items.GOLD_INGOT);
        var golden = CraftingInput.of(3, 3,
                List.of(g, g, g, g, new ItemStack(ModItems.BLOOD_BUCKET.get()), g, g, g, g));
        var goldenRecipe = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, golden, level).orElseThrow()
                .value();
        h.assertTrue(
                goldenRecipe.assemble(golden, level.registryAccess()).is(ModItems.GOLDEN_BUCKET.get())
                        && goldenRecipe.getRemainingItems(golden).stream().allMatch(ItemStack::isEmpty),
                "Golden craft duplicates a bucket or has the wrong output");
        var cooked = CraftingInput.of(2, 2, List.of(new ItemStack(Items.BUCKET), new ItemStack(Items.COOKED_BEEF),
                new ItemStack(Items.CHICKEN), new ItemStack(Items.MUTTON)));
        h.assertTrue(level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, cooked, level).isEmpty(),
                "Cooked meat crafts blood");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void holyStagesTrackExposureWithoutIncreasingHealingAndMilkCuresWithdrawal(GameTestHelper h)
    {
        var e = subject(h, true);
        e.setHealth(1);
        step(h, e, 1, true);
        h.assertTrue(e.hasEffect(ModMobEffects.REGENERATION), "Golden fluid did not grant Holy Regeneration");
        for (int amp = 0; amp < 3; amp++)
        {
            var effect = e.getEffect(ModMobEffects.REGENERATION);
            h.assertTrue(effect != null && effect.getAmplifier() == amp, "Wrong holy exposure stage " + amp);
            float start = e.getHealth();
            step(h, e, 100, true);
            h.assertTrue(Math.abs(e.getHealth() - start - 2) < .01,
                    "Stage " + amp + " healed faster or slower than Regeneration I");
        }
        h.assertTrue(e.hasEffect(ModMobEffects.ADDICTION) && !e.hasEffect(ModMobEffects.REGENERATION),
                "Third stage did not transition to addiction");
        double baseSpeed = e.getAttributeValue(Attributes.MOVEMENT_SPEED);
        double baseAttack = e.getAttributeValue(Attributes.ATTACK_DAMAGE);
        step(h, e, 80, true);
        h.assertTrue(
                e.getEffect(ModMobEffects.ADDICTION).getDuration() >= 580
                        && e.getAttributeValue(Attributes.MOVEMENT_SPEED) == baseSpeed,
                "Addiction did not refresh or penalizes the healing tank");
        step(h, e, 2, false);
        h.assertTrue(
                e.getAttributeValue(Attributes.MOVEMENT_SPEED) < baseSpeed
                        && e.getAttributeValue(Attributes.ATTACK_DAMAGE) < baseAttack
                        && e.getEffect(ModMobEffects.ADDICTION).getDuration() >= 599,
                "Leaving did not start thirty-second withdrawal");
        step(h, e, 1, true);
        h.assertTrue(
                e.getAttributeValue(Attributes.MOVEMENT_SPEED) == baseSpeed
                        && e.getAttributeValue(Attributes.ATTACK_DAMAGE) == baseAttack,
                "Re-entry did not suppress withdrawal");
        step(h, e, 1, false);
        new ItemStack(Items.MILK_BUCKET).finishUsingItem(h.getLevel(), e);
        h.assertTrue(
                !e.hasEffect(ModMobEffects.ADDICTION) && e.getAttributeValue(Attributes.MOVEMENT_SPEED) == baseSpeed
                        && e.getAttributeValue(Attributes.ATTACK_DAMAGE) == baseAttack,
                "Milk left addiction or attribute modifiers behind");
        e.discard();
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void reentryDoesNotResetStageAndSavedEffectsResume(GameTestHelper h)
    {
        var e = subject(h, true);
        e.setHealth(2);
        step(h, e, 60, true);
        int before = e.getEffect(ModMobEffects.REGENERATION).getDuration();
        step(h, e, 5, false);
        step(h, e, 1, true);
        h.assertTrue(e.getEffect(ModMobEffects.REGENERATION).getDuration() < before,
                "Re-entry restarted the five-second timer");
        var tag = new CompoundTag();
        e.saveWithoutId(tag);
        var restored = EntityType.VINDICATOR.create(h.getLevel());
        restored.load(tag);
        h.assertTrue(restored.getEffect(ModMobEffects.REGENERATION).getDuration() == e
                .getEffect(ModMobEffects.REGENERATION).getDuration(), "Saved exposure timer was lost");
        step(h, e, 120, false);
        h.assertTrue(!e.hasEffect(ModMobEffects.REGENERATION) && !e.hasEffect(ModMobEffects.ADDICTION),
                "Leaving early escalates outside the fluid");
        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 800));
        double slowed = e.getAttributeValue(Attributes.MOVEMENT_SPEED);
        e.addEffect(new MobEffectInstance(ModMobEffects.ADDICTION, 600));
        step(h, e, 1, false);
        h.assertTrue(e.getAttributeValue(Attributes.MOVEMENT_SPEED) < slowed, "Withdrawal was not added");
        step(h, e, 1, true);
        h.assertTrue(Math.abs(e.getAttributeValue(Attributes.MOVEMENT_SPEED) - slowed) < .00001,
                "Suppressing withdrawal removed an unrelated slowness effect");
        step(h, e, 620, false);
        h.assertTrue(
                !e.hasEffect(ModMobEffects.ADDICTION)
                        && !e.getAttribute(Attributes.MOVEMENT_SPEED).hasModifier(BloodLogic.WITHDRAWAL),
                "Expired addiction left permanent withdrawal");
        e.discard();
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void bloodDrownsButGoldenBloodDoesNotAndNeitherBurns(GameTestHelper h)
    {
        var e = subject(h, false);
        float initial = e.getHealth();
        step(h, e, 40, true);
        h.assertTrue(!e.isOnFire() && e.getHealth() == initial && e.getAirSupply() < e.getMaxAirSupply(),
                "Blood burns, hurts without drowning or has no drowning");
        e.setAirSupply(1);
        step(h, e, 25, true);
        h.assertTrue(e.getHealth() < initial, "Blood did not cause drowning damage");
        e.discard();
        var g = subject(h, true);
        g.setAirSupply(0);
        step(h, g, 40, true);
        h.assertTrue(!g.isOnFire() && g.getAirSupply() > 0 && g.getHealth() == g.getMaxHealth(),
                "Golden blood drowns or burns");
        g.discard();
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 240)
    public static void flatFlowReachesFiveBlocksAndSourceCanBeBucketed(GameTestHelper h)
    {
        for (int x = 1; x <= 11; x++)
        {
            h.setBlock(new BlockPos(x, 0, 2), Blocks.STONE);
            h.setBlock(new BlockPos(x, 1, 2), Blocks.AIR);
            h.setBlock(new BlockPos(x, 1, 1), Blocks.STONE);
            h.setBlock(new BlockPos(x, 1, 3), Blocks.STONE);
        }
        h.setBlock(new BlockPos(1, 1, 2), Blocks.STONE);
        h.setBlock(new BlockPos(11, 1, 2), Blocks.STONE);
        var source = new BlockPos(2, 1, 2);
        h.setBlock(source, ModBlocks.BLOOD_BLOCK.get());
        h.runAfterDelay(190, () ->
        {
            h.assertTrue(
                    h.getLevel().getFluidState(h.absolutePos(source.east(5))).getType().isSame(ModFluids.BLOOD.get())
                            && h.getLevel().getFluidState(h.absolutePos(source.east(6))).isEmpty(),
                    "Blood spread must be five horizontal blocks");
            var bucket = ModBlocks.BLOOD_BLOCK.get().pickupBlock(null, h.getLevel(), h.absolutePos(source),
                    h.getBlockState(source));
            h.assertTrue(bucket.is(ModItems.BLOOD_BUCKET.get()) && h.getBlockState(source).isAir(),
                    "Source bucket pickup failed");
            h.succeed();
        });
    }
}
