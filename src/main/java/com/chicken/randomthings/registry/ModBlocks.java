package com.chicken.randomthings.registry;

import com.chicken.randomthings.ChickensRandomThings;
import com.chicken.randomthings.block.ScrapingTableBlock;
import com.chicken.randomthings.block.SimpleLightBlock;
import com.chicken.randomthings.block.WindowBlock;
import com.chicken.randomthings.blood.BloodLiquidBlock;
import com.chicken.randomthings.config.Feature;
import com.chicken.randomthings.emitter.EmitterBlock;
import com.chicken.randomthings.gate.GatePartBlock;
import com.chicken.randomthings.gate.ModularGateBlock;
import com.chicken.randomthings.sign.MetalSignBlock;
import com.chicken.randomthings.sign.MetalWallSignBlock;
import com.chicken.randomthings.sign.SignStyle;
import com.chicken.randomthings.sign.StyledStandingSignBlock;
import com.chicken.randomthings.sign.StyledWallSignBlock;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Deferred registration of the mod's blocks.
 */
public final class ModBlocks
{

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ChickensRandomThings.MOD_ID);
    public static final DeferredBlock<WindowBlock> SKY_BLOCK = window("sky_block", WindowBlock.Effect.SKY, false);
    public static final DeferredBlock<WindowBlock> INVERTED_SKY_BLOCK = window("inverted_sky_block",
            WindowBlock.Effect.SKY, true);
    public static final DeferredBlock<WindowBlock> VOID_BLOCK = window("void_block", WindowBlock.Effect.VOID, false);
    public static final DeferredBlock<WindowBlock> INVERTED_VOID_BLOCK = window("inverted_void_block",
            WindowBlock.Effect.VOID, true);
    public static final DeferredBlock<WindowBlock> OCEAN_BLOCK = window("ocean_block", WindowBlock.Effect.OCEAN, false);
    public static final DeferredBlock<WindowBlock> INVERTED_OCEAN_BLOCK = window("inverted_ocean_block",
            WindowBlock.Effect.OCEAN, true);
    public static final DeferredBlock<WindowBlock> COLOR_BLOCK = window("color_block", WindowBlock.Effect.COLOR, false);
    public static final DeferredBlock<WindowBlock> INVERTED_COLOR_BLOCK = window("inverted_color_block",
            WindowBlock.Effect.COLOR, true);
    public static final Map<DyeColor, DeferredBlock<SimpleLightBlock>> SIMPLE_LIGHTS = lights();
    public static final DeferredBlock<ScrapingTableBlock> SCRAPING_TABLE = BLOCKS.register("scraping_table",
            () -> new ScrapingTableBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.5F)
                    .sound(SoundType.WOOD).noOcclusion()));
    public static final DeferredBlock<ModularGateBlock> IRON_GATE = gate("iron_gate");
    public static final DeferredBlock<ModularGateBlock> FRAMED_IRON_GATE = gate("framed_iron_gate");
    public static final DeferredBlock<ModularGateBlock> WOODEN_GATE = gate("wooden_gate", true);
    public static final DeferredBlock<GatePartBlock> GATE_PART = BLOCKS.register("open_gate_part",
            () -> new GatePartBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(-1, 3600000)
                    .noLootTable().noOcclusion().dynamicShape().pushReaction(PushReaction.BLOCK)
                    .isValidSpawn((state, level, pos, entity) -> false).isSuffocating((state, level, pos) -> false)
                    .isViewBlocking((state, level, pos) -> false)));
    public static final DeferredBlock<MetalSignBlock> METAL_SIGN = BLOCKS.register("metal_sign",
            () -> new MetalSignBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).forceSolidOn().strength(2)
                    .noCollission().noOcclusion().pushReaction(PushReaction.DESTROY)));
    public static final DeferredBlock<MetalWallSignBlock> METAL_WALL_SIGN = BLOCKS.register("metal_wall_sign",
            () -> new MetalWallSignBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).forceSolidOn()
                    .strength(2).noCollission().noOcclusion().pushReaction(PushReaction.DESTROY)));
    public static final DeferredBlock<StyledStandingSignBlock> FUTURISTIC_SIGN = styledStanding("futuristic_sign",
            SignStyle.FUTURISTIC);
    public static final DeferredBlock<StyledWallSignBlock> FUTURISTIC_WALL_SIGN = styledWall("futuristic_wall_sign",
            SignStyle.FUTURISTIC);
    public static final DeferredBlock<StyledStandingSignBlock> HOLOGRAM_SIGN = styledStanding("hologram_sign",
            SignStyle.HOLOGRAM);
    public static final DeferredBlock<StyledWallSignBlock> HOLOGRAM_WALL_SIGN = styledWall("hologram_wall_sign",
            SignStyle.HOLOGRAM);
    public static final DeferredBlock<EmitterBlock> PARTICLE_EMITTER = BLOCKS.register("particle_emitter",
            () -> new EmitterBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.5F).noOcclusion()
                    .dynamicShape()));
    public static final DeferredBlock<BloodLiquidBlock> BLOOD_BLOCK = BLOCKS.register("blood",
            () -> new BloodLiquidBlock(false));
    public static final DeferredBlock<BloodLiquidBlock> GOLDEN_BLOCK = BLOCKS.register("golden_blood",
            () -> new BloodLiquidBlock(true));
    public static final DeferredBlock<Block> COAGULATED_BLOOD = coagulated("coagulated_blood", false);
    public static final DeferredBlock<Block> COAGULATED_GOLDEN_BLOOD = coagulated("coagulated_golden_blood", true);

    private ModBlocks()
    {
    }

    private static DeferredBlock<ModularGateBlock> gate(String name)
    {
        return gate(name, false);
    }

    private static DeferredBlock<ModularGateBlock> gate(String name, boolean wooden)
    {
        var block = BLOCKS.register(name, () ->
        {
            var properties = BlockBehaviour.Properties.of().mapColor(wooden ? MapColor.WOOD : MapColor.METAL)
                    .strength(wooden ? 3 : 5, 6).sound(wooden ? SoundType.WOOD : SoundType.METAL).noOcclusion()
                    .isValidSpawn((state, level, pos, entity) -> false).isSuffocating((state, level, pos) -> false)
                    .isViewBlocking((state, level, pos) -> false);
            if (!wooden)
            {
                properties.requiresCorrectToolForDrops();
            }
            return new ModularGateBlock(properties);
        });
        return block;
    }

    private static DeferredBlock<StyledStandingSignBlock> styledStanding(String name, SignStyle style)
    {
        return BLOCKS.register(name,
                () -> new StyledStandingSignBlock(style, BlockBehaviour.Properties.of().mapColor(MapColor.METAL)
                        .forceSolidOn().strength(2).noCollission().noOcclusion().pushReaction(PushReaction.DESTROY)));
    }

    private static DeferredBlock<StyledWallSignBlock> styledWall(String name, SignStyle style)
    {
        return BLOCKS.register(name,
                () -> new StyledWallSignBlock(style, BlockBehaviour.Properties.of().mapColor(MapColor.METAL)
                        .forceSolidOn().strength(2).noCollission().noOcclusion().pushReaction(PushReaction.DESTROY)));
    }

    private static DeferredBlock<WindowBlock> window(String name, WindowBlock.Effect effect, boolean inverted)
    {
        DeferredBlock<WindowBlock> block = BLOCKS.register(name,
                () -> new WindowBlock(effect, inverted, BlockBehaviour.Properties.of().mapColor(switch (effect)
                {
                    case SKY -> MapColor.LAPIS;
                    case VOID -> MapColor.COLOR_BLACK;
                    case OCEAN -> MapColor.COLOR_CYAN;
                    case COLOR -> MapColor.SNOW;
                }).strength(3.0F, 6.0F).requiresCorrectToolForDrops().noOcclusion()));
        return block;
    }

    private static Map<DyeColor, DeferredBlock<SimpleLightBlock>> lights()
    {
        var lights = new EnumMap<DyeColor, DeferredBlock<SimpleLightBlock>>(DyeColor.class);
        for (DyeColor color : DyeColor.values())
        {
            String name = color.getName() + "_light";
            var block = BLOCKS.register(name,
                    () -> new SimpleLightBlock(color,
                            BlockBehaviour.Properties.of().mapColor(color.getMapColor()).strength(.3F)
                                    .sound(SoundType.GLASS).lightLevel(state -> 15)
                                    .emissiveRendering((state, level, pos) -> Feature.SIMPLE_LIGHTS.isEnabled())));
            lights.put(color, block);
        }
        return Collections.unmodifiableMap(lights);
    }

    private static DeferredBlock<Block> coagulated(String name, boolean golden)
    {
        var block = BLOCKS.register(name,
                () -> new Block(Block.Properties.of().mapColor(golden ? MapColor.GOLD : MapColor.COLOR_RED)
                        .strength(1.5F, 6).sound(SoundType.BASALT).requiresCorrectToolForDrops()));
        return block;
    }
}
