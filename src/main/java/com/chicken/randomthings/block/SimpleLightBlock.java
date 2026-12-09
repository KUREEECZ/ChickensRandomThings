package com.chicken.randomthings.block;

import com.chicken.randomthings.ChickensRandomThings;
import com.chicken.randomthings.config.Feature;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.ChunkEvent;

/**
 * Ordinary solid lights: color is a variant, with vanilla block/item texture
 * tinting.
 */
@EventBusSubscriber(modid = ChickensRandomThings.MOD_ID)
public final class SimpleLightBlock extends Block
{

    public static final MapCodec<SimpleLightBlock> CODEC = RecordCodecBuilder.mapCodec(instance -> instance
            .group(DyeColor.CODEC.fieldOf("color").forGetter(block -> block.color), propertiesCodec())
            .apply(instance, SimpleLightBlock::new));
    private final DyeColor color;

    public SimpleLightBlock(DyeColor color, Properties properties)
    {
        super(properties);
        this.color = color;
    }

    @Override
    protected MapCodec<? extends Block> codec()
    {
        return CODEC;
    }

    public DyeColor color()
    {
        return color;
    }

    @Override
    public boolean hasDynamicLightEmission(BlockState state)
    {
        return true;
    }

    @Override
    public int getLightEmission(BlockState state, BlockGetter level, BlockPos pos)
    {
        return Feature.SIMPLE_LIGHTS.isEnabled() ? 15 : 0;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context)
    {
        return Feature.SIMPLE_LIGHTS.isEnabled() ? super.getStateForPlacement(context) : null;
    }

    @Override
    protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos)
    {
        return Feature.SIMPLE_LIGHTS.isEnabled() ? 1 : super.getShadeBrightness(state, level, pos);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag)
    {
        if (!Feature.SIMPLE_LIGHTS.isEnabled())
        {
            tooltip.add(Component.translatable("tooltip.chickensrandomthings.feature_disabled")
                    .withStyle(ChatFormatting.RED));
        }
    }

    @SubscribeEvent
    public static void chunkLoaded(ChunkEvent.Load event)
    {
        if (event.isNewChunk() || !(event.getLevel() instanceof ServerLevel level)
                || !(event.getChunk() instanceof LevelChunk chunk))
        {
            return;
        }
        // Saved lighting can reflect a different feature config. Recheck only sections
        // containing our lights; this also restores their light when re-enabled.
        var sections = chunk.getSections();
        for (int section = 0; section < sections.length; section++)
        {
            var data = sections[section];
            if (!data.maybeHas(state -> state.getBlock() instanceof SimpleLightBlock))
            {
                continue;
            }
            int baseY = chunk.getSectionYFromSectionIndex(section) * 16;
            for (int x = 0; x < 16; x++)
            {
                for (int y = 0; y < 16; y++)
                {
                    for (int z = 0; z < 16; z++)
                    {
                        if (data.getBlockState(x, y, z).getBlock() instanceof SimpleLightBlock)
                        {
                            level.getChunkSource().getLightEngine().checkBlock(new BlockPos(
                                    chunk.getPos().getMinBlockX() + x, baseY + y, chunk.getPos().getMinBlockZ() + z));
                        }
                    }
                }
            }
        }
    }
}
