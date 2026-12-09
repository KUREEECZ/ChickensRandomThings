package com.chicken.randomthings;

import com.chicken.randomthings.emitter.EmitterBlockEntity;
import com.chicken.randomthings.emitter.EmitterNetwork;
import com.chicken.randomthings.emitter.EmitterSettings;
import com.chicken.randomthings.registry.ModBlocks;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(ChickensRandomThings.MOD_ID)
@PrefixGameTestTemplate(false)
public final class EmitterGameTests
{

    @GameTest(template = "empty")
    public static void settingsValidateAndSupportAllRedstoneModes(GameTestHelper helper)
    {
        CompoundTag tag = EmitterSettings.DEFAULT.save();
        tag.putDouble("count", 1e15);
        tag.putDouble("gravity", Double.NaN);
        tag.putDouble("drag", -100);
        tag.putDouble("lifeMin", 5000);
        tag.putDouble("lifeMax", -40);
        tag.putString("colorStart", "broken");
        tag.putString("shape", "invalid");
        EmitterSettings settings = new EmitterSettings(tag);
        helper.assertTrue(
                settings.integer("count") == 128 && settings.number("gravity") == 0 && settings.number("drag") == 0,
                "Unsafe settings must be bounded and finite");
        helper.assertTrue(settings.integer("lifeMin") == 1200 && settings.integer("lifeMax") == 1200,
                "Lifetime ordering/bounds failed");
        helper.assertTrue(settings.text("colorStart").equals("FFFFFF") && settings.text("shape").equals("POINT"),
                "Bad enum/color fallback");
        helper.assertTrue(new EmitterSettings(settings.save()).save().equals(settings.save()),
                "Validated settings do not round trip");
        for (String mode : List.of("ALWAYS", "POWERED", "UNPOWERED", "PULSE"))
        {
            tag = EmitterSettings.DEFAULT.save();
            tag.putString("redstone", mode);
            settings = new EmitterSettings(tag);
            helper.assertTrue(settings.runs(false, false) == (mode.equals("ALWAYS") || mode.equals("UNPOWERED")),
                    "Unpowered mode incorrect");
            helper.assertTrue(settings.runs(true, false) == (mode.equals("ALWAYS") || mode.equals("POWERED")),
                    "Steady powered mode incorrect");
            helper.assertTrue(settings.runs(true, true) != mode.equals("UNPOWERED"), "Rising-edge mode incorrect");
            tag.putBoolean("enabled", false);
            helper.assertTrue(!new EmitterSettings(tag).runs(true, true), "Disabled emission must suppress every mode");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void blockSavesAndSeparatesModelCollisionAndSelection(GameTestHelper helper)
    {
        BlockPos pos = new BlockPos(3, 1, 3);
        helper.setBlock(pos, ModBlocks.PARTICLE_EMITTER.get());
        var emitter = (EmitterBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(pos));
        CompoundTag tag = EmitterSettings.DEFAULT.save();
        tag.putBoolean("visible", false);
        tag.putBoolean("solid", false);
        tag.putDouble("count", 17);
        tag.putBoolean("tint", true);
        tag.putString("colorStart", "33CCFF");
        emitter.configure(new EmitterSettings(tag));
        var state = helper.getBlockState(pos);
        helper.assertTrue(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) == emitter,
                "Configuring replaced the block entity");
        helper.assertTrue(state.getRenderShape() == RenderShape.INVISIBLE, "Hidden model still renders");
        helper.assertTrue(state.getCollisionShape(helper.getLevel(), helper.absolutePos(pos)).isEmpty(),
                "Collision toggle failed");
        helper.assertTrue(!state.getShape(helper.getLevel(), helper.absolutePos(pos)).isEmpty(),
                "Hidden non-solid block must remain selectable");
        var saved = emitter.saveWithFullMetadata(helper.getLevel().registryAccess());
        var loaded = (EmitterBlockEntity) BlockEntity.loadStatic(helper.absolutePos(pos), state, saved,
                helper.getLevel().registryAccess());
        helper.assertTrue(loaded != null && loaded.settings().save().equals(emitter.settings().save()),
                "Emitter settings were lost on save/load");
        helper.assertTrue(emitter.getUpdateTag(helper.getLevel().registryAccess()).getCompound("Emitter")
                .equals(emitter.settings().save()), "Client update omits settings");
        var drops = Block.getDrops(state, helper.getLevel(), helper.absolutePos(pos), emitter, null,
                new ItemStack(Items.DIAMOND_PICKAXE));
        helper.assertTrue(
                drops.size() == 1 && drops.getFirst().getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)
                        .copyTag().getCompound("Emitter").equals(emitter.settings().save()),
                "Mining must preserve emitter settings on the dropped item");
        BlockPos second = new BlockPos(5, 1, 3);
        helper.setBlock(second.below(), Blocks.STONE);
        var player = EnchantmentGameTests.player(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, drops.getFirst());
        BlockPos support = helper.absolutePos(second.below());
        drops.getFirst().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(support).add(0, .5, 0), Direction.UP, support, false)));
        var placed = (EmitterBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(second));
        helper.assertTrue(placed != null && placed.settings().save().equals(emitter.settings().save()),
                "Placing a mined emitter lost its settings");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void emitterRecipeAndEditPermissions(GameTestHelper helper)
    {
        var grid = new ArrayList<ItemStack>();
        for (var item : List.of(Items.OBSIDIAN, Items.GLASS, Items.OBSIDIAN, Items.REDSTONE, Items.OBSERVER,
                Items.REDSTONE, Items.OBSIDIAN, Items.SMOOTH_STONE, Items.OBSIDIAN))
        {
            grid.add(new ItemStack(item));
        }
        var input = CraftingInput.of(3, 3, grid);
        var recipe = helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
                .orElseThrow();
        helper.assertTrue(recipe.value().assemble(input, helper.getLevel().registryAccess())
                .is(ModBlocks.PARTICLE_EMITTER.asItem()), "Wrong emitter recipe output");
        var player = EnchantmentGameTests.player(helper);
        BlockPos pos = helper.absolutePos(new BlockPos(3, 1, 3));
        helper.getLevel().setBlock(pos, ModBlocks.PARTICLE_EMITTER.get().defaultBlockState(), 3);
        helper.assertTrue(EmitterNetwork.canEdit(player, pos), "Nearby builder cannot edit");
        player.setPos(pos.getX() + 100, pos.getY(), pos.getZ());
        helper.assertTrue(!EmitterNetwork.canEdit(player, pos), "Remote packet can edit emitter");
        helper.assertTrue(!EmitterNetwork.canEdit(player, new BlockPos(30000000, 50, 30000000)),
                "Unloaded chunks accepted");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void particleDataRequiresValidRegisteredOptions(GameTestHelper helper)
    {
        EmitterSettings.DEFAULT.particle(helper.getLevel().registryAccess());
        var tag = EmitterSettings.DEFAULT.save();
        tag.putString("particle", "{\"type\":\"minecraft:dust\",\"color\":[1.0,0.2,0.1],\"scale\":1.0}");
        new EmitterSettings(tag).particle(helper.getLevel().registryAccess());
        tag.putString("particle", "{\"type\":\"minecraft:does_not_exist\"}");
        boolean rejected = false;
        try
        {
            new EmitterSettings(tag).particle(helper.getLevel().registryAccess());
        }
        catch (RuntimeException exception)
        {
            rejected = true;
        }
        helper.assertTrue(rejected, "Unregistered particle options accepted");
        tag.putString("particle", "{\"type\":\"minecraft:dust\"}");
        rejected = false;
        try
        {
            new EmitterSettings(tag).particle(helper.getLevel().registryAccess());
        }
        catch (RuntimeException exception)
        {
            rejected = true;
        }
        helper.assertTrue(rejected, "Missing required particle options accepted");
        helper.succeed();
    }
}
