package com.chicken.randomthings.registry;

import com.chicken.randomthings.ChickensRandomThings;
import com.chicken.randomthings.block.WindowBlockEntity;
import com.chicken.randomthings.emitter.EmitterBlockEntity;
import com.chicken.randomthings.gate.GateBlockEntity;
import com.chicken.randomthings.gate.GatePartBlockEntity;
import com.chicken.randomthings.sign.MetalSignBlockEntity;
import com.chicken.randomthings.sign.StyledSignBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Deferred registration of the mod's block entity types.
 */
public final class ModBlockEntities
{

    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister
            .create(Registries.BLOCK_ENTITY_TYPE, ChickensRandomThings.MOD_ID);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GateBlockEntity>> GATE_SETTINGS_ENTITY = BLOCK_ENTITIES
            .register("gate_settings", () -> BlockEntityType.Builder.of(GateBlockEntity::new, ModBlocks.IRON_GATE.get(),
                    ModBlocks.FRAMED_IRON_GATE.get(), ModBlocks.WOODEN_GATE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GatePartBlockEntity>> GATE_PART_ENTITY = BLOCK_ENTITIES
            .register("open_gate_part",
                    () -> BlockEntityType.Builder.of(GatePartBlockEntity::new, ModBlocks.GATE_PART.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MetalSignBlockEntity>> METAL_SIGN_BLOCK_ENTITY = BLOCK_ENTITIES
            .register("metal_sign",
                    () -> BlockEntityType.Builder
                            .of(MetalSignBlockEntity::new, ModBlocks.METAL_SIGN.get(), ModBlocks.METAL_WALL_SIGN.get())
                            .build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<StyledSignBlockEntity>> FUTURISTIC_SIGN_BLOCK_ENTITY = BLOCK_ENTITIES
            .register("futuristic_sign", () -> BlockEntityType.Builder.of(StyledSignBlockEntity::new,
                    ModBlocks.FUTURISTIC_SIGN.get(), ModBlocks.FUTURISTIC_WALL_SIGN.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<StyledSignBlockEntity>> HOLOGRAM_SIGN_BLOCK_ENTITY = BLOCK_ENTITIES
            .register("hologram_sign", () -> BlockEntityType.Builder
                    .of(StyledSignBlockEntity::new, ModBlocks.HOLOGRAM_SIGN.get(), ModBlocks.HOLOGRAM_WALL_SIGN.get())
                    .build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<EmitterBlockEntity>> EMITTER_BLOCK_ENTITY = BLOCK_ENTITIES
            .register("particle_emitter", () -> BlockEntityType.Builder
                    .of(EmitterBlockEntity::new, ModBlocks.PARTICLE_EMITTER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WindowBlockEntity>> WINDOW_BLOCK_ENTITY = BLOCK_ENTITIES
            .register("window", () -> BlockEntityType.Builder.of(WindowBlockEntity::new, ModBlocks.SKY_BLOCK.get(),
                    ModBlocks.INVERTED_SKY_BLOCK.get(), ModBlocks.VOID_BLOCK.get(), ModBlocks.INVERTED_VOID_BLOCK.get(),
                    ModBlocks.OCEAN_BLOCK.get(), ModBlocks.INVERTED_OCEAN_BLOCK.get(), ModBlocks.COLOR_BLOCK.get(),
                    ModBlocks.INVERTED_COLOR_BLOCK.get()).build(null));

    private ModBlockEntities()
    {
    }
}
