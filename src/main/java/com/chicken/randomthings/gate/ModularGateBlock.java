package com.chicken.randomthings.gate;

import com.chicken.randomthings.config.Feature;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class ModularGateBlock extends Block implements SimpleWaterloggedBlock, EntityBlock
{

    public static final MapCodec<ModularGateBlock> CODEC = simpleCodec(ModularGateBlock::new);
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    public static final EnumProperty<GateState> STATE = EnumProperty.create("gate_state", GateState.class);
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    public static final EnumProperty<GateOpening> OPENING = EnumProperty.create("opening", GateOpening.class);
    public static final BooleanProperty HIGH_HINGE = BooleanProperty.create("high_hinge");
    public static final BooleanProperty BOTTOM = BooleanProperty.create("bottom");
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    private static final VoxelShape X = box(0, 0, 7, 16, 16, 9);
    private static final VoxelShape Z = box(7, 0, 0, 9, 16, 16);
    private static final VoxelShape TOP_X = box(0, 8, 7, 16, 16, 9);
    private static final VoxelShape TOP_Z = box(7, 8, 0, 9, 16, 16);

    public ModularGateBlock(Properties properties)
    {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.X).setValue(STATE, GateState.CLOSED)
                .setValue(WATERLOGGED, false).setValue(OPENING, GateOpening.UP).setValue(HIGH_HINGE, false)
                .setValue(BOTTOM, true).setValue(POWERED, false));
    }

    public ResourceLocation texture()
    {
        return GateGeometry.currentTexture(BuiltInRegistries.BLOCK.getKey(this).withPrefix("block/"));
    }

    @Override
    protected MapCodec<? extends Block> codec()
    {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder)
    {
        builder.add(AXIS, STATE, WATERLOGGED, OPENING, HIGH_HINGE, BOTTOM, POWERED);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state)
    {
        return new GateBlockEntity(pos, state);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context)
    {
        if (!Feature.MODULAR_GATES.isEnabled())
        {
            return null;
        }
        var axis = context.getHorizontalDirection().getClockWise().getAxis();
        var support = context.getLevel()
                .getBlockState(context.getClickedPos().relative(context.getClickedFace().getOpposite()));
        var settings = defaultBlockState();
        if (support.getBlock() instanceof ModularGateBlock)
        {
            axis = support.getValue(AXIS);
            settings = support;
        }
        boolean open = false;
        for (var side : GateController.directions(axis))
        {
            var other = context.getClickedPos().relative(side);
            if (!context.getLevel().hasChunkAt(other))
            {
                continue;
            }
            var neighbor = context.getLevel().getBlockState(other);
            if (GateController.samePlane(neighbor, axis))
            {
                settings = neighbor;
            }
            open |= GateController.samePlane(neighbor, axis) && neighbor.getValue(STATE).isOpen();
        }
        return defaultBlockState().setValue(OPENING, settings.getValue(OPENING))
                .setValue(HIGH_HINGE, settings.getValue(HIGH_HINGE)).setValue(POWERED, settings.getValue(POWERED))
                .setValue(AXIS, axis).setValue(STATE, open ? GateState.OPEN : GateState.CLOSED)
                .setValue(BOTTOM,
                        !GateController.samePlane(context.getLevel().getBlockState(context.getClickedPos().below()),
                                axis))
                .setValue(WATERLOGGED,
                        context.getLevel().getFluidState(context.getClickedPos()).getType() == Fluids.WATER);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context)
    {
        boolean x = state.getValue(AXIS) == Direction.Axis.X;
        return state.getValue(STATE) == GateState.OPEN_TOP ? (x ? TOP_X : TOP_Z) : (x ? X : Z);
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context)
    {
        return state.getValue(STATE).isOpen() ? Shapes.empty() : state.getValue(AXIS) == Direction.Axis.X ? X : Z;
    }

    @Override
    protected VoxelShape getVisualShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context)
    {
        return Shapes.empty();
    }

    @Override
    protected RenderShape getRenderShape(BlockState state)
    {
        return state.getValue(STATE) == GateState.OPEN ? RenderShape.INVISIBLE : RenderShape.MODEL;
    }

    @Override
    protected boolean skipRendering(BlockState state, BlockState neighbor, Direction side)
    {
        if (!GateController.samePlane(neighbor, state.getValue(AXIS)) || state.getValue(STATE) == GateState.OPEN
                || neighbor.getValue(STATE) == GateState.OPEN)
        {
            return super.skipRendering(state, neighbor, side);
        }
        var own = state.getValue(STATE);
        var other = neighbor.getValue(STATE);
        // A solid wood edge remains visible beside the openings between iron cuboids.
        if (GateGeometry.wooden(texture()) && neighbor.getBlock() instanceof ModularGateBlock gate
                && !GateGeometry.wooden(gate.texture()))
        {
            return false;
        }
        if (side == Direction.UP)
        {
            return other != GateState.OPEN_TOP;
        }
        if (side == Direction.DOWN)
        {
            return own != GateState.OPEN_TOP;
        }
        if (side.getAxis() == state.getValue(AXIS))
        {
            return own == GateState.OPEN_TOP || other != GateState.OPEN_TOP;
        }
        return false;
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type)
    {
        return state.getValue(STATE).isOpen() && (type != PathComputationType.WATER || state.getValue(WATERLOGGED));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit)
    {
        if (!Feature.MODULAR_GATES.isEnabled() || player.isSpectator())
        {
            return InteractionResult.PASS;
        }
        if (player.getMainHandItem().getItem() instanceof GateToolItem
                || player.getOffhandItem().getItem() instanceof GateToolItem)
        {
            if (player instanceof ServerPlayer serverPlayer)
            {
                GateNetwork.open(serverPlayer, pos);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (!level.isClientSide)
        {
            GateController.toggle((ServerLevel) level, pos, player);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected FluidState getFluidState(BlockState state)
    {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level,
            BlockPos pos, BlockPos neighborPos)
    {
        if (state.getValue(WATERLOGGED))
        {
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        return side == Direction.DOWN
                ? state.setValue(BOTTOM, !GateController.samePlane(neighbor, state.getValue(AXIS)))
                : super.updateShape(state, side, neighbor, level, pos, neighborPos);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved)
    {
        super.onPlace(state, level, pos, old, moved);
        if (level.isClientSide || old.is(this) || !Feature.MODULAR_GATES.isEnabled())
        {
            return;
        }
        boolean bottom = !GateController.samePlane(level.getBlockState(pos.below()), state.getValue(AXIS));
        if (state.getValue(BOTTOM) != bottom)
        {
            level.setBlock(pos, state.setValue(BOTTOM, bottom), 3);
        }
        var data = GateBlockEntity.at(level, pos);
        for (var side : GateController.directions(state.getValue(AXIS)))
        {
            var next = pos.relative(side);
            if (!level.hasChunkAt(next))
            {
                continue;
            }
            var neighbor = level.getBlockState(next);
            if (GateController.samePlane(neighbor, state.getValue(AXIS))
                    && level.getBlockEntity(next) instanceof GateBlockEntity source)
            {
                data.configure(source.visualHeight(), source.swingAway());
                break;
            }
        }
        level.scheduleTick(pos, this, 1);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved)
    {
        super.onRemove(state, level, pos, next, moved);
        if (level.isClientSide || next.is(this) || !Feature.MODULAR_GATES.isEnabled())
        {
            return;
        }
        for (var side : GateController.directions(state.getValue(AXIS)))
        {
            var other = pos.relative(side);
            if (level.hasChunkAt(other) && GateController.samePlane(level.getBlockState(other), state.getValue(AXIS)))
            {
                level.scheduleTick(other, level.getBlockState(other).getBlock(), 1);
            }
        }
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block from, BlockPos source,
            boolean moved)
    {
        if (!level.isClientSide && Feature.MODULAR_GATES.isEnabled())
        {
            level.scheduleTick(pos, this, 1);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random)
    {
        GateRedstone.tick(level, pos);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation)
    {
        if (rotation == Rotation.NONE)
        {
            return state;
        }
        boolean flip = rotation == Rotation.CLOCKWISE_180
                || (rotation == Rotation.CLOCKWISE_90 && state.getValue(AXIS) == Direction.Axis.Z)
                || (rotation == Rotation.COUNTERCLOCKWISE_90 && state.getValue(AXIS) == Direction.Axis.X);
        if (rotation != Rotation.CLOCKWISE_180)
        {
            state = state.setValue(AXIS,
                    state.getValue(AXIS) == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X);
        }
        return flip ? state.cycle(HIGH_HINGE) : state;
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror)
    {
        return (mirror == Mirror.LEFT_RIGHT && state.getValue(AXIS) == Direction.Axis.Z)
                || (mirror == Mirror.FRONT_BACK && state.getValue(AXIS) == Direction.Axis.X) ? state.cycle(HIGH_HINGE)
                        : state;
    }
}
