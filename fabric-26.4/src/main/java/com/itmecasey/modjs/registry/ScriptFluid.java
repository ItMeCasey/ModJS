package com.itmecasey.modjs.registry;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.FluidState;

import java.util.function.Supplier;

/**
 * A scripted fluid on Fabric, which has no fluid type object: a plain vanilla flowing fluid with the same flow behavior NeoForge's
 * BaseFlowingFluid has by default. From 26.4 the source and flowing forms are states of this one fluid.
 */
public final class ScriptFluid extends FlowingFluid {
    private final Supplier<? extends LiquidBlock> block;

    ScriptFluid(Properties properties, Supplier<? extends LiquidBlock> block) {
        super(properties);
        this.block = block;
    }

    @Override
    protected boolean canConvertToSource(ServerLevel level) {
        return false;
    }

    @Override
    protected void beforeDestroyingBlock(LevelAccessor level, BlockPos pos, BlockState state) {
        BlockEntity entity = state.hasBlockEntity() ? level.getBlockEntity(pos) : null;
        Block.dropResources(state, level, pos, entity);
    }

    @Override
    protected int getSlopeFindDistance(LevelReader level) {
        return 4;
    }

    @Override
    protected int getDropOff(LevelReader level) {
        return 1;
    }

    @Override
    public int getTickDelay(LevelReader level) {
        return 5;
    }

    @Override
    protected boolean canBeReplacedWith(FluidState state, BlockGetter level, BlockPos pos, FluidState other, Direction direction) {
        return direction == Direction.DOWN && other.getType() != this;
    }

    @Override
    protected BlockState createLegacyBlock(FluidState state) {
        LiquidBlock liquid = block.get();
        return liquid == null ? Blocks.AIR.defaultBlockState() : liquid.defaultBlockState().setValue(LiquidBlock.LEVEL, getLegacyLevel(state));
    }
}
