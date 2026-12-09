package com.chicken.randomthings.block;

import com.chicken.randomthings.config.Feature;
import com.chicken.randomthings.scraping.ScrapingMenu;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class ScrapingTableBlock extends Block
{

    public static final MapCodec<ScrapingTableBlock> CODEC = simpleCodec(ScrapingTableBlock::new);
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 12, 16);

    public ScrapingTableBlock(Properties properties)
    {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec()
    {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context)
    {
        return SHAPE;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context)
    {
        return Feature.SCRAPING_TABLE.isEnabled() ? super.getStateForPlacement(context) : null;
    }

    @Override
    protected MenuProvider getMenuProvider(BlockState state, Level level, BlockPos pos)
    {
        return Feature.SCRAPING_TABLE.isEnabled()
                ? new SimpleMenuProvider(
                        (id, inventory, player) -> new ScrapingMenu(id, inventory,
                                ContainerLevelAccess.create(level, pos)),
                        Component.translatable("block.chickensrandomthings.scraping_table"))
                : null;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit)
    {
        if (!Feature.SCRAPING_TABLE.isEnabled())
        {
            return InteractionResult.FAIL;
        }
        if (!level.isClientSide)
        {
            player.openMenu(state.getMenuProvider(level, pos));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
