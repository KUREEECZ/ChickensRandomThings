package com.chicken.randomthings.blood;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.*;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;

public final class BloodFluid extends BaseFlowingFluid {
    private final boolean golden,source;
    public BloodFluid(boolean golden,boolean source) {
        super(BloodContent.properties(golden)); this.golden=golden; this.source=source;
        registerDefaultState(getStateDefinition().any().setValue(FALLING,false).setValue(LEVEL,source?8:7));
    }
    @Override protected void createFluidStateDefinition(StateDefinition.Builder<Fluid,FluidState> builder) { super.createFluidStateDefinition(builder); builder.add(LEVEL); }
    @Override public boolean isSource(FluidState state) { return source; }
    @Override public int getAmount(FluidState state) { return source?8:state.getValue(LEVEL); }
    @Override protected FluidState getNewLiquid(Level level,BlockPos pos,BlockState block) {
        var state=super.getNewLiquid(level,pos,block);
        // Full-height sources/falling columns, then five horizontal levels instead of water's seven.
        return !state.isEmpty() && !state.isSource() && !state.getValue(FALLING) && state.getAmount()>5?getFlowing(5,false):state;
    }
    @Override public void tick(Level level,BlockPos pos,FluidState state) { if(BloodContent.enabled(golden)) super.tick(level,pos,state); }
}
