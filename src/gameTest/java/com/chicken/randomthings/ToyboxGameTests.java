package com.chicken.randomthings;

import com.chicken.randomthings.registry.ModItems;
import com.chicken.randomthings.toybox.ToyboxNetwork;
import com.chicken.randomthings.toybox.ToyboxProgress;
import com.chicken.randomthings.toybox.ToyboxSection;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(ChickensRandomThings.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ToyboxGameTests
{

    @GameTest(template = "empty")
    public static void shuffleCommandResetsOnlyTheCallerAndInvalidatesOldSessions(GameTestHelper h)
            throws CommandSyntaxException
    {
        var player = EnchantmentGameTests.player(h);
        var other = UUID.randomUUID();
        var data = ToyboxProgress.get(h.getLevel().getServer());
        data.arrange(player.getUUID());
        data.arrange(other);
        long token = ToyboxNetwork.begin(player);
        int result = h.getLevel().getServer().getCommands().getDispatcher().execute("toybox shuffle",
                player.createCommandSourceStack().withPermission(0));
        h.assertTrue(result == 1 && data.mask(player.getUUID()) == 0 && data.mask(other) == ToyboxSection.allMask(),
                "Shuffle changes another player or needs operator permission");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.TOYBOX.get()));
        h.assertTrue(!ToyboxNetwork.place(player, token, "gates"), "A stale screen can restore progress after shuffle");
        var loaded = ToyboxProgress.load(data.save(new CompoundTag(), h.getLevel().registryAccess()),
                h.getLevel().registryAccess());
        h.assertTrue(loaded.mask(player.getUUID()) == 0 && loaded.mask(other) == ToyboxSection.allMask(),
                "Reset was not saved");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void sortingSurvivesSavingAndIsIsolatedPerPlayer(GameTestHelper h)
    {
        var a = UUID.randomUUID();
        var b = UUID.randomUUID();
        var data = new ToyboxProgress();
        h.assertTrue(data.mask(a) == 0 && !data.place(a, "unknown"), "New or unknown toys change progress");
        h.assertTrue(data.place(a, "dimensions") && !data.place(a, "dimensions"), "Placement is not idempotent");
        data.place(b, "gates");
        var saved = data.save(new CompoundTag(), h.getLevel().registryAccess());
        var loaded = ToyboxProgress.load(saved, h.getLevel().registryAccess());
        h.assertTrue(loaded.mask(a) == ToyboxSection.DIMENSIONS.bit() && loaded.mask(b) == ToyboxSection.GATES.bit(),
                "Progress lost or leaked between players on reload");
        loaded.arrange(a);
        h.assertTrue(loaded.mask(a) == ToyboxSection.allMask() && loaded.mask(b) == ToyboxSection.GATES.bit(),
                "Arrange changes another player's progress");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void sessionsRequireTheHeldToyboxAndCannotEditOtherPlayers(GameTestHelper h)
    {
        var player = EnchantmentGameTests.player(h);
        var other = EnchantmentGameTests.player(h);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.TOYBOX.get()));
        other.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.TOYBOX.get()));
        long old = ToyboxNetwork.begin(player);
        long token = ToyboxNetwork.begin(player);
        h.assertTrue(
                !ToyboxNetwork.place(player, old, "dimensions") && !ToyboxNetwork.place(other, token, "dimensions"),
                "Stale or another player's token accepted");
        h.assertTrue(
                !ToyboxNetwork.place(player, token, "not_a_toy") && ToyboxNetwork.place(player, token, "dimensions"),
                "Valid toy rejected or unknown ID accepted");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        h.assertTrue(!ToyboxNetwork.arrange(player, token), "A request without the toybox is accepted");
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ModItems.TOYBOX.get()));
        h.assertTrue(ToyboxNetwork.place(player, token, "gates"), "Offhand toybox cannot be used");
        var data = ToyboxProgress.get(h.getLevel().getServer());
        h.assertTrue(data.mask(player.getUUID()) == (ToyboxSection.DIMENSIONS.bit() | ToyboxSection.GATES.bit())
                && data.mask(other.getUUID()) == 0, "Server used the wrong player's progress");
        // A replacement player object with the same UUID reads the same world data
        // without copying an item.
        var replacement = new ServerPlayer(h.getLevel().getServer(), h.getLevel(), player.getGameProfile(),
                ClientInformation.createDefault());
        h.assertTrue(data.mask(replacement.getUUID()) == data.mask(player.getUUID()), "Respawn identity lost progress");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void guideRecipeAndStableSectionIds(GameTestHelper h)
    {
        var input = CraftingInput.of(2, 1, List.of(new ItemStack(Items.BOOK), new ItemStack(Items.CHEST)));
        var recipe = h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, h.getLevel());
        h.assertTrue(recipe.isPresent()
                && recipe.get().value().assemble(input, h.getLevel().registryAccess()).is(ModItems.TOYBOX.get()),
                "Chest and book do not craft a toybox");
        var ids = new HashSet<String>();
        for (var section : ToyboxSection.values())
        {
            h.assertTrue(ids.add(section.id()) && ToyboxSection.byId(section.id()) == section,
                    "Unstable or duplicate section ID");
        }
        h.assertTrue(new ItemStack(ModItems.TOYBOX.get()).getMaxStackSize() == 1, "Toybox stack limit changed");
        h.succeed();
    }
}
