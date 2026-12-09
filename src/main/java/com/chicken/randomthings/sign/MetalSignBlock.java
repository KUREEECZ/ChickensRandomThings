package com.chicken.randomthings.sign;

import com.chicken.randomthings.ChickensRandomThings;
import com.chicken.randomthings.config.Feature;
import com.chicken.randomthings.registry.ModBlockEntities;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.phys.BlockHitResult;

public final class MetalSignBlock extends StandingSignBlock
{

    public static final WoodType MATERIAL = WoodType
            .register(new WoodType(ChickensRandomThings.MOD_ID + ":metal", BlockSetType.IRON, SoundType.METAL,
                    SoundType.METAL, SoundEvents.IRON_DOOR_CLOSE, SoundEvents.IRON_DOOR_OPEN));
    public static final MapCodec<StandingSignBlock> CODEC = simpleCodec(MetalSignBlock::new);

    public MetalSignBlock(Properties properties)
    {
        super(MATERIAL, properties);
    }

    @Override
    public MapCodec<StandingSignBlock> codec()
    {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state)
    {
        return new MetalSignBlockEntity(pos, state);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context)
    {
        return Feature.METAL_SIGNS.isEnabled() ? super.getStateForPlacement(context) : null;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit)
    {
        return Feature.METAL_SIGNS.isEnabled() ? super.useItemOn(stack, state, level, pos, player, hand, hit)
                : ItemInteractionResult.FAIL;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit)
    {
        return Feature.METAL_SIGNS.isEnabled() ? super.useWithoutItem(state, level, pos, player, hit)
                : InteractionResult.PASS;
    }

    @Override
    public void openTextEdit(Player player, SignBlockEntity sign, boolean front)
    {
        if (Feature.METAL_SIGNS.isEnabled())
        {
            super.openTextEdit(player, sign, front);
        }
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type)
    {
        return Feature.METAL_SIGNS.isEnabled()
                ? createTickerHelper(type, ModBlockEntities.METAL_SIGN_BLOCK_ENTITY.get(), SignBlockEntity::tick)
                : null;
    }
}
