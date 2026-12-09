package com.chicken.randomthings;

import com.chicken.randomthings.registry.ModBlocks;
import com.chicken.randomthings.registry.ModItems;
import com.chicken.randomthings.sign.SignStyle;
import com.chicken.randomthings.sign.StyledSignBlockEntity;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.FilteredText;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(ChickensRandomThings.MOD_ID)
@PrefixGameTestTemplate(false)
public final class StyledSignGameTests
{

    static Item item(SignStyle style)
    {
        return (style == SignStyle.FUTURISTIC ? ModItems.FUTURISTIC_SIGN_ITEM : ModItems.HOLOGRAM_SIGN_ITEM).get();
    }

    static Block standing(SignStyle style)
    {
        return (style == SignStyle.FUTURISTIC ? ModBlocks.FUTURISTIC_SIGN : ModBlocks.HOLOGRAM_SIGN).get();
    }

    static Block wall(SignStyle style)
    {
        return (style == SignStyle.FUTURISTIC ? ModBlocks.FUTURISTIC_WALL_SIGN : ModBlocks.HOLOGRAM_WALL_SIGN).get();
    }

    @GameTest(template = "empty")
    public static void realPlacementAndHorizontalChainsKeepNativeSignBehavior(GameTestHelper helper)
    {
        var local = new BlockPos(3, 1, 3);
        var absolute = helper.absolutePos(local);
        var level = helper.getLevel();
        var player = EnchantmentGameTests.player(helper);
        for (var style : SignStyle.values())
        {
            helper.setBlock(local.below(), Blocks.STONE);
            helper.setBlock(local, Blocks.WATER);
            helper.setBlock(local.north(), Blocks.AIR);
            helper.setBlock(local.north().below(), Blocks.AIR);
            player.setPos(absolute.getX() + .5, absolute.getY(), absolute.getZ() - 3);
            player.setYRot(37);
            player.setXRot(80);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item(style), 2));
            var support = absolute.below();
            var result = player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(support).add(0, .5, 0), Direction.UP, support, false)));
            var state = level.getBlockState(absolute);
            helper.assertTrue(result.consumesAction() && state.is(standing(style))
                    && state.getFluidState().getType() == Fluids.WATER
                    && state.getValue(StandingSignBlock.ROTATION) == 10
                    && level.getBlockEntity(absolute) instanceof StyledSignBlockEntity sign
                    && sign.getType() == style.entityType() && sign.getPlayerWhoMayEdit().equals(player.getUUID()),
                    "Native placement/editor failed: " + style);
            player.setYRot(0);
            player.setXRot(0);
            player.setShiftKeyDown(true);
            result = player.gameMode.useItemOn(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(absolute).add(0, 0, -.5), Direction.NORTH, absolute, false));
            var attached = helper.getBlockState(local.north());
            helper.assertTrue(result.consumesAction() && attached.is(wall(style))
                    && attached.getValue(WallSignBlock.FACING) == Direction.NORTH
                    && attached.getCollisionShape(level, absolute.north()).isEmpty()
                    && player.getMainHandItem().isEmpty(), "Horizontal chaining failed: " + style);
            helper.setBlock(local, Blocks.AIR);
            helper.assertBlockPresent(Blocks.AIR, local.north());
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void bothStylesPreserveTextPropertiesAcrossSavingAndApplicators(GameTestHelper helper)
    {
        var local = new BlockPos(2, 1, 2);
        var absolute = helper.absolutePos(local);
        var level = helper.getLevel();
        var player = EnchantmentGameTests.player(helper);
        player.setPos(absolute.getX() + .5, absolute.getY(), absolute.getZ() + 2);
        for (var style : SignStyle.values())
        {
            for (var block : List.of(standing(style), wall(style)))
            {
                helper.setBlock(local.below(), Blocks.STONE);
                helper.setBlock(local.south(), Blocks.STONE);
                helper.setBlock(local, block);
                var sign = (StyledSignBlockEntity) level.getBlockEntity(absolute);
                helper.assertTrue(
                        sign.getFrontText().hasGlowingText() == (style == SignStyle.HOLOGRAM) && sign.getFrontText()
                                .getColor() == (style == SignStyle.HOLOGRAM ? DyeColor.LIGHT_BLUE : DyeColor.BLACK),
                        "Wrong default text style");
                for (boolean front : new boolean[] { true, false })
                {
                    sign.setAllowedPlayerEditor(player.getUUID());
                    sign.updateSignText(player, front,
                            List.of(FilteredText.passThrough(front ? "Front" : "Back"),
                                    FilteredText.passThrough("Animated sign"), FilteredText.passThrough(""),
                                    FilteredText.passThrough("")));
                }
                boolean front = sign.isFacingFrontText(player);
                if (style == SignStyle.HOLOGRAM)
                {
                    apply(helper, player, absolute, Items.INK_SAC);
                    helper.assertTrue(!sign.getText(front).hasGlowingText(),
                            "Ink sac cannot disable hologram text glow");
                }
                apply(helper, player, absolute, Items.RED_DYE);
                apply(helper, player, absolute, Items.GLOW_INK_SAC);
                apply(helper, player, absolute, Items.HONEYCOMB);
                var saved = sign.saveWithFullMetadata(level.registryAccess());
                var restored = BlockEntity.loadStatic(absolute, level.getBlockState(absolute), saved,
                        level.registryAccess());
                helper.assertTrue(
                        restored instanceof StyledSignBlockEntity loaded && loaded.getType() == style.entityType()
                                && loaded.isWaxed() && loaded.getText(front).getColor() == DyeColor.RED
                                && loaded.getText(front).hasGlowingText()
                                && loaded.getFrontText().getMessage(0, false).getString().equals("Front")
                                && loaded.getBackText().getMessage(0, false).getString().equals("Back"),
                        "Sign save lost data: " + style);
            }
        }
        helper.succeed();
    }

    private static void apply(GameTestHelper helper, ServerPlayer player, BlockPos pos, Item item)
    {
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item, 2));
        helper.getLevel().getBlockState(pos).useItemOn(player.getMainHandItem(), helper.getLevel(), player,
                InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.SOUTH, pos, false));
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "Applicator not consumed once: " + item);
    }

    @GameTest(template = "empty")
    public static void recipesYieldSixAndBothMountsDropTheirOwnItem(GameTestHelper helper)
    {
        var level = helper.getLevel();
        for (var style : SignStyle.values())
        {
            var plate = new ItemStack(style == SignStyle.FUTURISTIC ? Items.IRON_INGOT : Items.GLASS);
            var corner = new ItemStack(style == SignStyle.FUTURISTIC ? Items.LAPIS_LAZULI : Items.AMETHYST_SHARD);
            var center = new ItemStack(style == SignStyle.FUTURISTIC ? Items.REDSTONE : Items.IRON_INGOT);
            var input = CraftingInput.of(3, 3,
                    List.of(plate, plate, plate, plate, plate, plate, corner, center, corner));
            var result = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level).orElseThrow().value()
                    .assemble(input, level.registryAccess());
            helper.assertTrue(result.is(item(style)) && result.getCount() == 6, "Wrong recipe output: " + style);
            for (var block : List.of(standing(style), wall(style)))
            {
                var state = block.defaultBlockState();
                var drops = Block.getDrops(state, level, helper.absolutePos(new BlockPos(2, 1, 2)), null, null,
                        ItemStack.EMPTY);
                helper.assertTrue(
                        drops.size() == 1 && drops.getFirst().is(item(style)) && drops.getFirst().getCount() == 1
                                && state.getTicker(level, style.entityType()) != null,
                        "Wrong sign drops or native editor ticker: " + style);
            }
        }
        helper.succeed();
    }
}
