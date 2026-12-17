package com.itmecasey.modjs.registry;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;

import java.util.function.Supplier;

/**
 * A scripted fluid on Fabric, which has no fluid type object: a plain vanilla flowing fluid with the same flow behavior NeoForge's
 * BaseFlowingFluid has by default. Viscosity, temperature and light are kept for other mods to read.
 */
public abstract class ScriptFluid extends FlowingFluid {
    /** What the source and flowing halves of one scripted fluid share. */
    public static final class Family {
        public final int viscosity;
        public final int temperature;
        public final int luminosity;
        FlowingFluid source;
        FlowingFluid flowing;
        Supplier<? extends LiquidBlock> block;
        Supplier<? extends Item> bucket;

        Family(int viscosity, int temperature, int luminosity) {
            this.viscosity = viscosity;
            this.temperature = temperature;
            this.luminosity = luminosity;
        }
    }

    protected final Family family;

    ScriptFluid(Family family) {
        this.family = family;
    }

    public Family family() {
        return family;
    }

    @Override
    public Fluid getFlowing() {
        return family.flowing;
    }

    @Override
    public Fluid getSource() {
        return family.source;
    }

    @Override
    public boolean isSame(Fluid fluid) {
        return fluid == family.source || fluid == family.flowing;
    }

    @Override
    public Item getBucket() {
        return family.bucket == null ? Items.AIR : family.bucket.get();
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
    protected float getExplosionResistance() {
        return 1.0f;
    }

    @Override
    protected boolean canBeReplacedWith(FluidState state, BlockGetter level, BlockPos pos, Fluid other, Direction direction) {
        return direction == Direction.DOWN && !isSame(other);
    }

    @Override
    protected BlockState createLegacyBlock(FluidState state) {
        return family.block == null ? net.minecraft.world.level.block.Blocks.AIR.defaultBlockState()
            : family.block.get().defaultBlockState().setValue(LiquidBlock.LEVEL, getLegacyLevel(state));
    }

    public static final class Source extends ScriptFluid {
        Source(Family family) {
            super(family);
        }

        @Override
        public boolean isSource(FluidState state) {
            return true;
        }

        @Override
        public int getAmount(FluidState state) {
            return 8;
        }
    }

    public static final class Flowing extends ScriptFluid {
        Flowing(Family family) {
            super(family);
            registerDefaultState(getStateDefinition().any().setValue(LEVEL, 7));
        }

        @Override
        protected void createFluidStateDefinition(StateDefinition.Builder<Fluid, FluidState> builder) {
            super.createFluidStateDefinition(builder);
            builder.add(LEVEL);
        }

        @Override
        public boolean isSource(FluidState state) {
            return false;
        }

        @Override
        public int getAmount(FluidState state) {
            return state.getValue(LEVEL);
        }
    }
}
