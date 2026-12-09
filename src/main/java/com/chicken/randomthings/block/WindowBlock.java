package com.chicken.randomthings.block;

import com.chicken.randomthings.config.Feature;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A solid decorative block; its redstone state controls only its appearance.
 */
public class WindowBlock extends BaseEntityBlock
{

    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    public static final MapCodec<WindowBlock> CODEC = RecordCodecBuilder.mapCodec(instance -> instance
            .group(Effect.CODEC.fieldOf("effect").forGetter(block -> block.effect),
                    Codec.BOOL.fieldOf("inverted").forGetter(block -> block.inverted), propertiesCodec())
            .apply(instance, WindowBlock::new));
    private final Effect effect;
    private final boolean inverted;

    public WindowBlock(Effect effect, boolean inverted, Properties properties)
    {
        super(properties);
        this.effect = effect;
        this.inverted = inverted;
        registerDefaultState(stateDefinition.any().setValue(POWERED, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec()
    {
        return CODEC;
    }

    public Effect effect()
    {
        return effect;
    }

    public boolean isWindow(BlockState state)
    {
        return Feature.forEffect(effect).isEnabled() && state.getValue(POWERED) != inverted;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context)
    {
        if (!Feature.forEffect(effect).isEnabled())
        {
            return null;
        }
        return defaultBlockState().setValue(POWERED, context.getLevel().hasNeighborSignal(context.getClickedPos()));
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor, BlockPos neighborPos,
            boolean isMoving)
    {
        if (!level.isClientSide)
        {
            boolean powered = level.hasNeighborSignal(pos);
            if (state.getValue(POWERED) != powered)
            {
                level.setBlock(pos, state.setValue(POWERED, powered), Block.UPDATE_ALL);
            }
        }
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder)
    {
        builder.add(POWERED);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state)
    {
        return isWindow(state) ? RenderShape.INVISIBLE : RenderShape.MODEL;
    }

    @Override
    protected boolean skipRendering(BlockState state, BlockState adjacentState, Direction direction)
    {
        // Adjacent active windows of the same kind form one seamless surface, including
        // normal/inverted pairs.
        if (isWindow(state) && adjacentState.getBlock() instanceof WindowBlock adjacent && adjacent.effect == effect
                && adjacent.isWindow(adjacentState))
        {
            return true;
        }
        return super.skipRendering(state, adjacentState, direction);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state)
    {
        return new WindowBlockEntity(pos, state);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit)
    {
        if (effect != Effect.COLOR || !(stack.getItem() instanceof DyeItem dye))
        {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!Feature.COLOR_BLOCKS.isEnabled() || !player.mayBuild() || player.isSpectator()
                || !level.mayInteract(player, pos))
        {
            return ItemInteractionResult.FAIL;
        }
        if (!level.isClientSide)
        {
            ColorWindowPainting.paint(level, pos, player, dye.getDyeColor(), hand);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack)
    {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (effect == Effect.COLOR && !level.isClientSide
                && level.getBlockEntity(pos) instanceof WindowBlockEntity entity)
        {
            entity.setColor(DyeColor.WHITE);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag)
    {
        if (!Feature.forEffect(effect).isEnabled())
        {
            tooltip.add(Component.translatable("tooltip.chickensrandomthings.feature_disabled")
                    .withStyle(ChatFormatting.RED));
            return;
        }
        tooltip.add(Component.translatable("tooltip.chickensrandomthings." + (inverted ? "inverted_window" : "window"))
                .withStyle(ChatFormatting.GRAY));
        if (effect == Effect.COLOR)
        {
            tooltip.add(
                    Component.translatable("tooltip.chickensrandomthings.color_window").withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable("tooltip.chickensrandomthings.color_window_gestures")
                    .withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable("tooltip.chickensrandomthings.color_window_reset")
                    .withStyle(ChatFormatting.GRAY));
        }
    }

    public enum Effect implements StringRepresentable
    {

        SKY("sky"), VOID("void"), OCEAN("ocean"), COLOR("color");

        public static final Codec<Effect> CODEC = StringRepresentable.fromEnum(Effect::values);
        private final String name;

        Effect(String name)
        {
            this.name = name;
        }

        @Override
        public String getSerializedName()
        {
            return name;
        }
    }
}
