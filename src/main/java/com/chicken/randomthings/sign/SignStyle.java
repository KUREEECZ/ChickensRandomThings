package com.chicken.randomthings.sign;

import com.chicken.randomthings.ChickensRandomThings;
import com.chicken.randomthings.config.Feature;
import com.chicken.randomthings.registry.ModBlockEntities;
import com.mojang.serialization.Codec;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;

public enum SignStyle implements StringRepresentable
{

    FUTURISTIC("futuristic", Feature.FUTURISTIC_SIGNS), HOLOGRAM("hologram", Feature.HOLOGRAM_SIGNS);

    public static final Codec<SignStyle> CODEC = StringRepresentable.fromEnum(SignStyle::values);
    private final String id;
    private final Feature feature;
    private final WoodType material;

    SignStyle(String id, Feature feature)
    {
        this.id = id;
        this.feature = feature;
        material = WoodType.register(new WoodType(ChickensRandomThings.MOD_ID + ":" + id, BlockSetType.IRON,
                SoundType.METAL, SoundType.METAL, SoundEvents.IRON_DOOR_CLOSE, SoundEvents.IRON_DOOR_OPEN));
    }

    @Override
    public String getSerializedName()
    {
        return id;
    }

    public Feature feature()
    {
        return feature;
    }

    public WoodType material()
    {
        return material;
    }

    public BlockEntityType<StyledSignBlockEntity> entityType()
    {
        return (this == FUTURISTIC ? ModBlockEntities.FUTURISTIC_SIGN_BLOCK_ENTITY
                : ModBlockEntities.HOLOGRAM_SIGN_BLOCK_ENTITY).get();
    }
}
