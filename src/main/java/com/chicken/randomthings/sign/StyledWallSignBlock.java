package com.chicken.randomthings.sign;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public final class StyledWallSignBlock extends WallSignBlock implements StyledSign
{

    public static final MapCodec<WallSignBlock> CODEC = RecordCodecBuilder
            .mapCodec(instance -> instance
                    .group(SignStyle.CODEC.fieldOf("style")
                            .forGetter((WallSignBlock block) -> ((StyledSign) block).style()), propertiesCodec())
                    .apply(instance, StyledWallSignBlock::new));
    private final SignStyle style;

    public StyledWallSignBlock(SignStyle style, Properties properties)
    {
        super(style.material(), properties);
        this.style = style;
    }

    @Override
    public SignStyle style()
    {
        return style;
    }

    @Override
    public MapCodec<WallSignBlock> codec()
    {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state)
    {
        return new StyledSignBlockEntity(pos, state);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context)
    {
        return style.feature().isEnabled() ? super.getStateForPlacement(context) : null;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit)
    {
        return style.feature().isEnabled() ? super.useItemOn(stack, state, level, pos, player, hand, hit)
                : ItemInteractionResult.FAIL;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit)
    {
        return style.feature().isEnabled() ? super.useWithoutItem(state, level, pos, player, hit)
                : InteractionResult.PASS;
    }

    @Override
    public void openTextEdit(Player player, SignBlockEntity sign, boolean front)
    {
        if (style.feature().isEnabled())
        {
            super.openTextEdit(player, sign, front);
        }
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type)
    {
        return style.feature().isEnabled() ? createTickerHelper(type, style.entityType(), SignBlockEntity::tick) : null;
    }
}
