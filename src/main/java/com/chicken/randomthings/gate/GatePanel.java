package com.chicken.randomthings.gate;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;

/**
 * One clipped piece of a turned panel, entirely within its owning block cell.
 */
public record GatePanel(AABB box, boolean alongX, float u0, float u1, ResourceLocation texture, float v0, float v1)
{

    public GatePanel(AABB box, boolean alongX, float u0, float u1)
    {
        this(box, alongX, u0, u1, ResourceLocation.withDefaultNamespace("block/iron_bars"), 0, 32);
    }

    public CompoundTag save()
    {
        var tag = new CompoundTag();
        tag.putDouble("x0", box.minX);
        tag.putDouble("y0", box.minY);
        tag.putDouble("z0", box.minZ);
        tag.putDouble("x1", box.maxX);
        tag.putDouble("y1", box.maxY);
        tag.putDouble("z1", box.maxZ);
        tag.putBoolean("x", alongX);
        tag.putFloat("u0", u0);
        tag.putFloat("u1", u1);
        tag.putString("Texture", texture.toString());
        tag.putFloat("v0", v0);
        tag.putFloat("v1", v1);
        return tag;
    }

    public static GatePanel load(CompoundTag tag)
    {
        String saved = tag.getString("Texture");
        var texture = saved.isEmpty() ? null : ResourceLocation.tryParse(saved);
        boolean legacy = texture == null;
        return new GatePanel(
                new AABB(tag.getDouble("x0"), tag.getDouble("y0"), tag.getDouble("z0"), tag.getDouble("x1"),
                        tag.getDouble("y1"), tag.getDouble("z1")),
                tag.getBoolean("x"), tag.getFloat("u0"), tag.getFloat("u1"),
                legacy ? ResourceLocation.withDefaultNamespace("block/iron_bars") : texture,
                legacy ? 0 : tag.getFloat("v0"), legacy ? 32 : tag.getFloat("v1"));
    }
}
