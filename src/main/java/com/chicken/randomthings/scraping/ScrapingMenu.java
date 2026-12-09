package com.chicken.randomthings.scraping;

import com.chicken.randomthings.config.Feature;
import com.chicken.randomthings.registry.ModBlocks;
import com.chicken.randomthings.registry.ModMenuTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Four-slot workstation. Preview outputs become owned together on the first
 * successful pickup.
 */
public final class ScrapingMenu extends AbstractContainerMenu
{

    public static final int BOOK_RESULT = 2;
    public static final int ITEM_RESULT = 3;
    private final Player player;
    private final ContainerLevelAccess access;
    private boolean updating;
    private final SimpleContainer inputs = new SimpleContainer(2)
    {

        @Override
        public void setChanged()
        {
            super.setChanged();
            ScrapingMenu.this.slotsChanged(this);
        }
    };
    private final SimpleContainer outputs = new SimpleContainer(2);

    // Two 16-bit words keep large datapack costs intact across vanilla menu data
    // packets.
    private final ContainerData data = new SimpleContainerData(3);

    public ScrapingMenu(int id, Inventory inventory)
    {
        this(id, inventory, ContainerLevelAccess.NULL);
    }

    public ScrapingMenu(int id, Inventory inventory, ContainerLevelAccess access)
    {
        super(ModMenuTypes.SCRAPING_MENU.get(), id);
        this.player = inventory.player;
        this.access = access;
        addSlot(new Slot(inputs, 0, 20, 47)
        {

            @Override
            public boolean mayPlace(ItemStack stack)
            {
                return ScrapingLogic.canScrape(stack);
            }

            @Override
            public int getMaxStackSize()
            {
                return 1;
            }
        });
        addSlot(new Slot(inputs, 1, 60, 47)
        {

            @Override
            public boolean mayPlace(ItemStack stack)
            {
                return ScrapingLogic.plainBook(stack);
            }
        });
        addSlot(new OutputSlot(0, 124));
        addSlot(new OutputSlot(1, 164));
        for (int row = 0; row < 3; row++)
        {
            for (int col = 0; col < 9; col++)
            {
                addSlot(new Slot(inventory, col + row * 9 + 9, 20 + col * 18, 84 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++)
        {
            addSlot(new Slot(inventory, col, 20 + col * 18, 142));
        }
        addDataSlots(data);
    }

    public int cost()
    {
        return (data.get(0) & 65535) | (data.get(1) & 65535) << 16;
    }

    private void setCost(int cost)
    {
        data.set(0, cost & 65535);
        data.set(1, cost >>> 16);
    }

    public boolean paid()
    {
        return data.get(2) != 0;
    }

    public boolean affordable()
    {
        return player.getAbilities().instabuild || player.experienceLevel >= cost();
    }

    @Override
    public boolean stillValid(Player player)
    {
        return Feature.SCRAPING_TABLE.isEnabled() && stillValid(access, player, ModBlocks.SCRAPING_TABLE.get());
    }

    @Override
    public void slotsChanged(Container container)
    {
        if (container == inputs)
        {
            refresh();
        }
    }

    private void refresh()
    {
        if (updating || paid())
        {
            return;
        }
        outputs.clearContent();
        setCost(0);
        if (Feature.SCRAPING_TABLE.isEnabled())
        {
            var result = ScrapingLogic.create(inputs.getItem(0), inputs.getItem(1), player.registryAccess());
            if (result != null)
            {
                outputs.setItem(0, result.book());
                outputs.setItem(1, result.item());
                setCost(result.levels());
            }
        }
        broadcastChanges();
    }

    private boolean canTake()
    {
        if (paid())
        {
            return true;
        }
        if (player.isSpectator() || !stillValid(player) || cost() <= 0 || !affordable())
        {
            return false;
        }
        var result = ScrapingLogic.create(inputs.getItem(0), inputs.getItem(1), player.registryAccess());
        return result != null && cost() == result.levels() && ItemStack.matches(outputs.getItem(0), result.book())
                && ItemStack.matches(outputs.getItem(1), result.item());
    }

    private boolean commit()
    {
        if (paid())
        {
            return true;
        }
        if (!canTake())
        {
            refresh();
            return false;
        }
        var result = ScrapingLogic.create(inputs.getItem(0), inputs.getItem(1), player.registryAccess());
        updating = true;
        try
        {
            if (!player.getAbilities().instabuild)
            {
                player.giveExperienceLevels(-result.levels());
            }
            inputs.removeItem(0, 1);
            inputs.removeItem(1, 1);
            outputs.setItem(0, result.book());
            outputs.setItem(1, result.item());
            data.set(2, 1);
        }
        finally
        {
            updating = false;
        }
        access.execute((level, pos) -> level.playSound(null, pos, SoundEvents.AXE_SCRAPE, SoundSource.BLOCKS, 1, .9F));
        return true;
    }

    private final class OutputSlot extends Slot
    {

        private OutputSlot(int index, int x)
        {
            super(outputs, index, x, 47);
        }

        @Override
        public boolean mayPlace(ItemStack stack)
        {
            return false;
        }

        @Override
        public boolean mayPickup(Player actor)
        {
            return actor == player && hasItem() && canTake();
        }

        @Override
        public ItemStack remove(int count)
        {
            if (count <= 0 || !hasItem() || !commit())
            {
                return ItemStack.EMPTY;
            }
            return super.remove(count);
        }

        // Number-key pickup into an empty hotbar slot does not call Slot.remove.
        @Override
        protected void onSwapCraft(int count)
        {
            if (count > 0)
            {
                commit();
            }
        }

        @Override
        public void onTake(Player actor, ItemStack stack)
        {
            super.onTake(actor, stack);
            if (paid() && outputs.isEmpty())
            {
                data.set(2, 0);
                refresh();
            }
        }
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack stack, Slot slot)
    {
        return slot.container != outputs && super.canTakeItemForPickAll(stack, slot);
    }

    @Override
    public ItemStack quickMoveStack(Player actor, int index)
    {
        if (index < 0 || index >= slots.size())
        {
            return ItemStack.EMPTY;
        }
        Slot slot = slots.get(index);
        if (!slot.hasItem() || !slot.mayPickup(actor))
        {
            return ItemStack.EMPTY;
        }
        ItemStack original = slot.getItem().copy();
        if (index == BOOK_RESULT || index == ITEM_RESULT)
        {
            // Results are count-one stacks. Check space before committing or charging XP.
            boolean room = false;
            for (int i = 4; i < 40; i++)
            {
                Slot target = slots.get(i);
                var held = target.getItem();
                if (target.mayPlace(original) && (held.isEmpty() || ItemStack.isSameItemSameComponents(held, original)
                        && held.getCount() < target.getMaxStackSize(original)))
                {
                    room = true;
                    break;
                }
            }
            if (!room)
            {
                return ItemStack.EMPTY;
            }
            ItemStack taken = slot.safeTake(1, 1, actor);
            if (taken.isEmpty())
            {
                return ItemStack.EMPTY;
            }
            if (!moveItemStackTo(taken, 4, 40, true))
            {
                actor.getInventory().placeItemBackInInventory(taken);
            }
            return original;
        }
        var held = slot.getItem();
        boolean moved;
        if (index < 2)
        {
            moved = moveItemStackTo(held, 4, 40, false);
        }
        else if (ScrapingLogic.plainBook(held))
        {
            moved = moveItemStackTo(held, 1, 2, false);
        }
        else if (ScrapingLogic.canScrape(held))
        {
            moved = moveItemStackTo(held, 0, 1, false);
        }
        else
        {
            moved = index < 31 ? moveItemStackTo(held, 31, 40, false) : moveItemStackTo(held, 4, 31, false);
        }
        if (!moved)
        {
            return ItemStack.EMPTY;
        }
        if (held.isEmpty())
        {
            slot.setByPlayer(ItemStack.EMPTY);
        }
        else
        {
            slot.setChanged();
        }
        slot.onTake(actor, held);
        return original;
    }

    @Override
    public void removed(Player player)
    {
        super.removed(player);
        if (!player.level().isClientSide)
        {
            updating = true;
            try
            {
                clearContainer(player, inputs);
                if (paid())
                {
                    clearContainer(player, outputs);
                }
                else
                {
                    outputs.clearContent();
                }
                data.set(2, 0);
                setCost(0);
            }
            finally
            {
                updating = false;
            }
        }
    }
}
