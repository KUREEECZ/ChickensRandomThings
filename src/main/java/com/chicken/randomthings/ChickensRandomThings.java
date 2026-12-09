package com.chicken.randomthings;

import com.chicken.randomthings.block.WindowBlock;
import com.chicken.randomthings.block.WindowBlockEntity;
import com.chicken.randomthings.block.SimpleLightBlock;
import com.chicken.randomthings.block.ScrapingTableBlock;
import com.chicken.randomthings.scraping.ScrapingMenu;
import com.chicken.randomthings.sign.MetalSignBlock;
import com.chicken.randomthings.sign.MetalWallSignBlock;
import com.chicken.randomthings.sign.MetalSignBlockEntity;
import com.chicken.randomthings.sign.SignStyle;
import com.chicken.randomthings.sign.StyledSignBlockEntity;
import com.chicken.randomthings.sign.StyledStandingSignBlock;
import com.chicken.randomthings.sign.StyledWallSignBlock;
import com.chicken.randomthings.config.Feature;
import com.chicken.randomthings.gate.ModularGateBlock;
import com.chicken.randomthings.gate.GatePartBlock;
import com.chicken.randomthings.gate.GatePartBlockEntity;
import com.chicken.randomthings.gate.GateToolItem;
import com.chicken.randomthings.gate.GateNetwork;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import com.chicken.randomthings.enchantment.ModEnchantments;
import com.chicken.randomthings.config.FeatureConfig;
import com.chicken.randomthings.config.FeatureCreativeTabs;
import com.chicken.randomthings.emitter.EmitterBlock;
import com.chicken.randomthings.emitter.EmitterBlockEntity;
import com.chicken.randomthings.emitter.EmitterNetwork;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SignItem;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(ChickensRandomThings.MODID)
public class ChickensRandomThings {
    public static final String MODID = "chickensrandomthings";
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MODID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, MODID);
    public static final DeferredHolder<MenuType<?>, MenuType<ScrapingMenu>> SCRAPING_MENU = MENUS.register("scraping_table",
            () -> new MenuType<>(ScrapingMenu::new, FeatureFlags.DEFAULT_FLAGS));

    public static final DeferredBlock<WindowBlock> SKY_BLOCK = window("sky_block", WindowBlock.Effect.SKY, false);
    public static final DeferredItem<com.chicken.randomthings.toybox.ToyboxItem> TOYBOX = ITEMS.register("toybox",() -> new com.chicken.randomthings.toybox.ToyboxItem(new Item.Properties().stacksTo(1)));
    public static final DeferredBlock<WindowBlock> INVERTED_SKY_BLOCK = window("inverted_sky_block", WindowBlock.Effect.SKY, true);
    public static final DeferredBlock<WindowBlock> VOID_BLOCK = window("void_block", WindowBlock.Effect.VOID, false);
    public static final DeferredBlock<WindowBlock> INVERTED_VOID_BLOCK = window("inverted_void_block", WindowBlock.Effect.VOID, true);
    public static final DeferredBlock<WindowBlock> OCEAN_BLOCK = window("ocean_block", WindowBlock.Effect.OCEAN, false);
    public static final DeferredBlock<WindowBlock> INVERTED_OCEAN_BLOCK = window("inverted_ocean_block", WindowBlock.Effect.OCEAN, true);
    public static final DeferredBlock<WindowBlock> COLOR_BLOCK = window("color_block", WindowBlock.Effect.COLOR, false);
    public static final DeferredBlock<WindowBlock> INVERTED_COLOR_BLOCK = window("inverted_color_block", WindowBlock.Effect.COLOR, true);
    public static final Map<DyeColor, DeferredBlock<SimpleLightBlock>> SIMPLE_LIGHTS = lights();
    public static final DeferredBlock<ScrapingTableBlock> SCRAPING_TABLE = BLOCKS.register("scraping_table", () ->
            new ScrapingTableBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.5F).sound(SoundType.WOOD).noOcclusion()));
    static { ITEMS.registerSimpleBlockItem("scraping_table", SCRAPING_TABLE); }
    public static final DeferredBlock<ModularGateBlock> IRON_GATE = gate("iron_gate");
    public static final DeferredBlock<ModularGateBlock> FRAMED_IRON_GATE = gate("framed_iron_gate");
    public static final DeferredBlock<ModularGateBlock> WOODEN_GATE = gate("wooden_gate",true);
    public static final DeferredHolder<BlockEntityType<?>,BlockEntityType<com.chicken.randomthings.gate.GateBlockEntity>> GATE_SETTINGS_ENTITY =
            BLOCK_ENTITIES.register("gate_settings",() -> BlockEntityType.Builder.of(com.chicken.randomthings.gate.GateBlockEntity::new,IRON_GATE.get(),FRAMED_IRON_GATE.get(),WOODEN_GATE.get()).build(null));
    public static final DeferredItem<GateToolItem> GATE_TOOL = ITEMS.register("gate_tool",() -> new GateToolItem(new Item.Properties().stacksTo(1)));
    public static final DeferredBlock<GatePartBlock> GATE_PART = BLOCKS.register("open_gate_part",() -> new GatePartBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(-1,3600000).noLootTable().noOcclusion().dynamicShape()
                    .pushReaction(PushReaction.BLOCK).isValidSpawn((state,level,pos,entity) -> false).isSuffocating((state,level,pos) -> false).isViewBlocking((state,level,pos) -> false)));
    public static final DeferredHolder<BlockEntityType<?>,BlockEntityType<GatePartBlockEntity>> GATE_PART_ENTITY =
            BLOCK_ENTITIES.register("open_gate_part",() -> BlockEntityType.Builder.of(GatePartBlockEntity::new,GATE_PART.get()).build(null));
    public static final DeferredBlock<MetalSignBlock> METAL_SIGN = BLOCKS.register("metal_sign", () -> new MetalSignBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).forceSolidOn().strength(2).noCollission().noOcclusion().pushReaction(PushReaction.DESTROY)));
    public static final DeferredBlock<MetalWallSignBlock> METAL_WALL_SIGN = BLOCKS.register("metal_wall_sign", () -> new MetalWallSignBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).forceSolidOn().strength(2).noCollission().noOcclusion().pushReaction(PushReaction.DESTROY)));
    public static final DeferredItem<SignItem> METAL_SIGN_ITEM = ITEMS.register("metal_sign", () ->
            new SignItem(new Item.Properties().stacksTo(16), METAL_SIGN.get(), METAL_WALL_SIGN.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MetalSignBlockEntity>> METAL_SIGN_BLOCK_ENTITY =
            BLOCK_ENTITIES.register("metal_sign", () -> BlockEntityType.Builder.of(MetalSignBlockEntity::new,
                    METAL_SIGN.get(), METAL_WALL_SIGN.get()).build(null));
    public static final DeferredBlock<StyledStandingSignBlock> FUTURISTIC_SIGN = styledStanding("futuristic_sign", SignStyle.FUTURISTIC);
    public static final DeferredBlock<StyledWallSignBlock> FUTURISTIC_WALL_SIGN = styledWall("futuristic_wall_sign", SignStyle.FUTURISTIC);
    public static final DeferredItem<SignItem> FUTURISTIC_SIGN_ITEM = ITEMS.register("futuristic_sign", () ->
            new SignItem(new Item.Properties().stacksTo(16), FUTURISTIC_SIGN.get(), FUTURISTIC_WALL_SIGN.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<StyledSignBlockEntity>> FUTURISTIC_SIGN_BLOCK_ENTITY =
            BLOCK_ENTITIES.register("futuristic_sign", () -> BlockEntityType.Builder.of(StyledSignBlockEntity::new,
                    FUTURISTIC_SIGN.get(), FUTURISTIC_WALL_SIGN.get()).build(null));
    public static final DeferredBlock<StyledStandingSignBlock> HOLOGRAM_SIGN = styledStanding("hologram_sign", SignStyle.HOLOGRAM);
    public static final DeferredBlock<StyledWallSignBlock> HOLOGRAM_WALL_SIGN = styledWall("hologram_wall_sign", SignStyle.HOLOGRAM);
    public static final DeferredItem<SignItem> HOLOGRAM_SIGN_ITEM = ITEMS.register("hologram_sign", () ->
            new SignItem(new Item.Properties().stacksTo(16), HOLOGRAM_SIGN.get(), HOLOGRAM_WALL_SIGN.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<StyledSignBlockEntity>> HOLOGRAM_SIGN_BLOCK_ENTITY =
            BLOCK_ENTITIES.register("hologram_sign", () -> BlockEntityType.Builder.of(StyledSignBlockEntity::new,
                    HOLOGRAM_SIGN.get(), HOLOGRAM_WALL_SIGN.get()).build(null));
    public static final DeferredBlock<EmitterBlock> PARTICLE_EMITTER = BLOCKS.register("particle_emitter", () ->
            new EmitterBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.5F).noOcclusion().dynamicShape()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<EmitterBlockEntity>> EMITTER_BLOCK_ENTITY =
            BLOCK_ENTITIES.register("particle_emitter", () -> BlockEntityType.Builder.of(EmitterBlockEntity::new, PARTICLE_EMITTER.get()).build(null));
    static { ITEMS.registerSimpleBlockItem("particle_emitter", PARTICLE_EMITTER); }

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WindowBlockEntity>> WINDOW_BLOCK_ENTITY =
            BLOCK_ENTITIES.register("window", () -> BlockEntityType.Builder.of(WindowBlockEntity::new,
                    SKY_BLOCK.get(), INVERTED_SKY_BLOCK.get(), VOID_BLOCK.get(), INVERTED_VOID_BLOCK.get(),
                    OCEAN_BLOCK.get(), INVERTED_OCEAN_BLOCK.get(), COLOR_BLOCK.get(), INVERTED_COLOR_BLOCK.get()).build(null));

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN_TAB = CREATIVE_TABS.register("main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.chickensrandomthings"))
                    .icon(() -> TOYBOX.get().getDefaultInstance())
                    .displayItems((parameters, output) -> {
                        output.accept(TOYBOX.get());
                        output.accept(com.chicken.randomthings.blood.BloodContent.BLOOD_BUCKET.get());
                        output.accept(com.chicken.randomthings.blood.BloodContent.GOLDEN_BUCKET.get());
                        output.accept(com.chicken.randomthings.blood.BloodContent.COAGULATED_BLOOD.get());
                        output.accept(com.chicken.randomthings.blood.BloodContent.COAGULATED_GOLDEN_BLOOD.get());
                        output.accept(SKY_BLOCK.get());
                        output.accept(INVERTED_SKY_BLOCK.get());
                        output.accept(VOID_BLOCK.get());
                        output.accept(INVERTED_VOID_BLOCK.get());
                        output.accept(OCEAN_BLOCK.get());
                        output.accept(INVERTED_OCEAN_BLOCK.get());
                        output.accept(COLOR_BLOCK.get());
                        output.accept(INVERTED_COLOR_BLOCK.get());
                        SIMPLE_LIGHTS.values().forEach(block -> output.accept(block.get()));
                        output.accept(SCRAPING_TABLE.get());
                        output.accept(IRON_GATE.get());
                        output.accept(WOODEN_GATE.get());
                        output.accept(GATE_TOOL.get());
                        output.accept(METAL_SIGN_ITEM.get());
                        output.accept(FUTURISTIC_SIGN_ITEM.get());
                        output.accept(HOLOGRAM_SIGN_ITEM.get());
                        output.accept(PARTICLE_EMITTER.get());
                        var enchantments = parameters.holders().lookupOrThrow(Registries.ENCHANTMENT);
                        output.accept(EnchantedBookItem.createForEnchantment(new EnchantmentInstance(
                                enchantments.getOrThrow(ModEnchantments.SOULBOUND), 1)));
                        output.accept(EnchantedBookItem.createForEnchantment(new EnchantmentInstance(
                                enchantments.getOrThrow(ModEnchantments.UNUSING), 1)));
                    }).build());

    public ChickensRandomThings(IEventBus modEventBus, ModContainer container) {
        com.chicken.randomthings.blood.BloodContent.register(modEventBus);
        container.registerConfig(ModConfig.Type.SERVER, FeatureConfig.SPEC, FeatureConfig.FILE_NAME);
        modEventBus.addListener(EventPriority.LOWEST, FeatureCreativeTabs::filter);
        modEventBus.addListener(EmitterNetwork::register);
        modEventBus.addListener(GateNetwork::register);
        modEventBus.addListener(com.chicken.randomthings.toybox.ToyboxNetwork::register);
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        BLOCK_ENTITIES.register(modEventBus);
        CREATIVE_TABS.register(modEventBus);
        MENUS.register(modEventBus);
    }

    private static DeferredBlock<ModularGateBlock> gate(String name) {
        return gate(name,false);
    }
    private static DeferredBlock<ModularGateBlock> gate(String name,boolean wooden) {
        var block = BLOCKS.register(name,() -> {
            var properties=BlockBehaviour.Properties.of().mapColor(wooden?MapColor.WOOD:MapColor.METAL)
                    .strength(wooden?3:5,6).sound(wooden?SoundType.WOOD:SoundType.METAL).noOcclusion()
                    .isValidSpawn((state,level,pos,entity) -> false).isSuffocating((state,level,pos) -> false).isViewBlocking((state,level,pos) -> false);
            if (!wooden) properties.requiresCorrectToolForDrops();
            return new ModularGateBlock(properties);
        });
        ITEMS.registerSimpleBlockItem(name,block);
        return block;
    }

    private static DeferredBlock<StyledStandingSignBlock> styledStanding(String name, SignStyle style) {
        return BLOCKS.register(name, () -> new StyledStandingSignBlock(style, BlockBehaviour.Properties.of().mapColor(MapColor.METAL)
                .forceSolidOn().strength(2).noCollission().noOcclusion().pushReaction(PushReaction.DESTROY)));
    }
    private static DeferredBlock<StyledWallSignBlock> styledWall(String name, SignStyle style) {
        return BLOCKS.register(name, () -> new StyledWallSignBlock(style, BlockBehaviour.Properties.of().mapColor(MapColor.METAL)
                .forceSolidOn().strength(2).noCollission().noOcclusion().pushReaction(PushReaction.DESTROY)));
    }
    private static DeferredBlock<WindowBlock> window(String name, WindowBlock.Effect effect, boolean inverted) {
        DeferredBlock<WindowBlock> block = BLOCKS.register(name, () -> new WindowBlock(effect, inverted,
                BlockBehaviour.Properties.of()
                        .mapColor(switch (effect) {
                            case SKY -> MapColor.LAPIS;
                            case VOID -> MapColor.COLOR_BLACK;
                            case OCEAN -> MapColor.COLOR_CYAN;
                            case COLOR -> MapColor.SNOW;
                        })
                        .strength(3.0F, 6.0F).requiresCorrectToolForDrops().noOcclusion()));
        ITEMS.registerSimpleBlockItem(name, block);
        return block;
    }

    private static Map<DyeColor, DeferredBlock<SimpleLightBlock>> lights() {
        var lights = new EnumMap<DyeColor, DeferredBlock<SimpleLightBlock>>(DyeColor.class);
        for (DyeColor color : DyeColor.values()) {
            String name = color.getName() + "_light";
            var block = BLOCKS.register(name, () -> new SimpleLightBlock(color, BlockBehaviour.Properties.of()
                    .mapColor(color.getMapColor()).strength(.3F).sound(SoundType.GLASS).lightLevel(state -> 15)
                    .emissiveRendering((state, level, pos) -> Feature.SIMPLE_LIGHTS.isEnabled())));
            ITEMS.registerSimpleBlockItem(name, block);
            lights.put(color, block);
        }
        return Collections.unmodifiableMap(lights);
    }
}
