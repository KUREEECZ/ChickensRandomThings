package com.chicken.randomthings.emitter;

import com.chicken.randomthings.config.Feature;
import com.chicken.randomthings.registry.ModBlockEntities;
import com.mojang.serialization.MapCodec;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.network.PacketDistributor;

public class EmitterBlock extends BaseEntityBlock
{

    public static final MapCodec<EmitterBlock> CODEC = simpleCodec(EmitterBlock::new);
    public static final BooleanProperty VISIBLE = BooleanProperty.create("visible");
    public static final BooleanProperty SOLID = BooleanProperty.create("solid");
    private static final VoxelShape SHAPE = Shapes.block();

    public EmitterBlock(BlockBehaviour.Properties properties)
    {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(VISIBLE, true).setValue(SOLID, true));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec()
    {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder)
    {
        builder.add(VISIBLE, SOLID);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context)
    {
        return Feature.PARTICLE_EMITTER.isEnabled() ? defaultBlockState() : null;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state)
    {
        return !Feature.PARTICLE_EMITTER.isEnabled() || state.getValue(VISIBLE) ? RenderShape.MODEL
                : RenderShape.INVISIBLE;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context)
    {
        return SHAPE;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context)
    {
        return state.getValue(SOLID) ? SHAPE : Shapes.empty();
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state)
    {
        return new EmitterBlockEntity(pos, state);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack)
    {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.isClientSide)
        {
            return;
        }
        var data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if (data.contains("Emitter") && level.getBlockEntity(pos) instanceof EmitterBlockEntity emitter)
        {
            emitter.configure(new EmitterSettings(data.getCompound("Emitter")));
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag)
    {
        if (!Feature.PARTICLE_EMITTER.isEnabled())
        {
            return;
        }
        tooltip.add(Component.literal("Right-click to configure particles.").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("Hold this item to reveal hidden emitters.").withStyle(ChatFormatting.GRAY));
        if (stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).contains("Emitter"))
        {
            tooltip.add(Component.literal("Contains saved emitter settings.").withStyle(ChatFormatting.AQUA));
        }
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type)
    {
        return level.isClientSide
                ? createTickerHelper(type, ModBlockEntities.EMITTER_BLOCK_ENTITY.get(),
                        (world, pos, blockState, emitter) -> EmitterBlockEntity.clientTick.accept(emitter))
                : null;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit)
    {
        if (!Feature.PARTICLE_EMITTER.isEnabled())
        {
            if (!level.isClientSide)
            {
                player.displayClientMessage(Component.translatable("tooltip.chickensrandomthings.feature_disabled"),
                        true);
            }
            return InteractionResult.FAIL;
        }
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer
                && level.getBlockEntity(pos) instanceof EmitterBlockEntity emitter)
        {
            PacketDistributor.sendToPlayer(serverPlayer,
                    new EmitterNetwork.Open(pos, emitter.settings().save().toString()));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
