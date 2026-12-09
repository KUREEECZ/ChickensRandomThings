package com.chicken.randomthings.toybox;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * World-owned, UUID-keyed progress survives death, item changes, dimension
 * travel and logout.
 */
public final class ToyboxProgress extends SavedData
{

    public static final String FILE = "chickensrandomthings_toybox";
    public static final Factory<ToyboxProgress> FACTORY = new Factory<>(ToyboxProgress::new, ToyboxProgress::load);
    private final Map<UUID, Set<String>> players = new HashMap<>();

    public static ToyboxProgress get(MinecraftServer server)
    {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, FILE);
    }

    public int mask(UUID player)
    {
        var saved = players.getOrDefault(player, Set.of());
        int mask = 0;
        for (var section : ToyboxSection.values())
        {
            if (saved.contains(section.id()))
            {
                mask |= section.bit();
            }
        }
        return mask;
    }

    public boolean place(UUID player, String id)
    {
        if (ToyboxSection.byId(id) == null)
        {
            return false;
        }
        boolean added = players.computeIfAbsent(player, unused -> new HashSet<>()).add(id);
        if (added)
        {
            setDirty();
        }
        return added;
    }

    public void arrange(UUID player)
    {
        for (var section : ToyboxSection.values())
        {
            place(player, section.id());
        }
    }

    public void reset(UUID player)
    {
        if (players.remove(player) != null)
        {
            setDirty();
        }
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries)
    {
        var records = new ListTag();
        players.forEach((uuid, placed) ->
        {
            var record = new CompoundTag();
            record.putUUID("Player", uuid);
            var sections = new ListTag();
            placed.stream().sorted().forEach(id -> sections.add(StringTag.valueOf(id)));
            record.put("Placed", sections);
            records.add(record);
        });
        tag.put("Players", records);
        return tag;
    }

    public static ToyboxProgress load(CompoundTag tag, HolderLookup.Provider registries)
    {
        var data = new ToyboxProgress();
        for (var entry : tag.getList("Players", Tag.TAG_COMPOUND))
        {
            var record = (CompoundTag) entry;
            if (!record.hasUUID("Player"))
            {
                continue;
            }
            var saved = new HashSet<String>();
            var list = record.getList("Placed", Tag.TAG_STRING);
            for (int i = 0; i < list.size(); i++)
            {
                saved.add(list.getString(i));
            }
            data.players.put(record.getUUID("Player"), saved);
        }
        return data;
    }
}
