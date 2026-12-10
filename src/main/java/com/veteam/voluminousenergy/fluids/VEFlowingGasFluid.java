package com.veteam.voluminousenergy.fluids;

import it.unimi.dsi.fastutil.objects.Object2ByteLinkedOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Map;
import java.util.function.Supplier;

public class VEFlowingGasFluid extends VEFlowingFluid {
    private final int flowWidth;
    // DANGER
    private static final ThreadLocal<Object2ByteLinkedOpenHashMap<BlockStatePairKey>> OCCLUSION_CACHE = ThreadLocal.withInitial(() -> {
        Object2ByteLinkedOpenHashMap<BlockStatePairKey> object2bytelinkedopenhashmap = new Object2ByteLinkedOpenHashMap<BlockStatePairKey>(200) {
            protected void rehash(int p_76102_) {
            }
        };
        object2bytelinkedopenhashmap.defaultReturnValue((byte) 127);
        return object2bytelinkedopenhashmap;
    });

    // Mirrors FlowingFluid.BlockStatePairKey, which is package-private.
    private record BlockStatePairKey(BlockState first, BlockState second, Direction direction) {
    }
    //

    public VEFlowingGasFluid(Fluid.Properties properties, Supplier<? extends LiquidBlock> block, VEFluidTraits traits, int blocksToFlowOutWide) {
        super(properties, block, traits);
        this.flowWidth = blocksToFlowOutWide;
    }

    // DANGEROUS CODE GOING HERE
    public void tick(ServerLevel level, BlockPos blockPos, BlockState state, FluidState fluidState) {
        if (!fluidState.isSource()) {
            FluidState fluidstate = this.getNewLiquid(level, blockPos, level.getBlockState(blockPos));
            int i = this.getSpreadDelay(level, blockPos, fluidState, fluidstate);
            if (fluidstate.isEmpty()) {
                fluidState = fluidstate;
                level.setBlock(blockPos, Blocks.AIR.defaultBlockState(), 3);
            } else if (!fluidstate.equals(fluidState)) {
                fluidState = fluidstate;
                BlockState blockstate = fluidstate.createLegacyBlock();
                level.setBlock(blockPos, blockstate, 2);
                level.scheduleTick(blockPos, fluidstate.getType(), i);
                level.updateNeighborsAt(blockPos, blockstate.getBlock());
            }
        }

        this.spread(level, blockPos, level.getBlockState(blockPos), fluidState);
    }

    @Override
    public Vec3 getFlow(BlockGetter getter, BlockPos pos, FluidState fluidState) {
        double d0 = 0.0D;
        double d1 = 0.0D;
        BlockPos.MutableBlockPos blockpos$mutableblockpos = new BlockPos.MutableBlockPos();

        for (Direction direction : Direction.Plane.HORIZONTAL) {
            blockpos$mutableblockpos.setWithOffset(pos, direction);
            FluidState fluidstate = getter.getFluidState(blockpos$mutableblockpos);
            if (this.affectsFlow(fluidstate)) {
                float f = fluidstate.getOwnHeight();
                float f1 = 0.0F;
                if (f == 0.0F) {
                    if (!getter.getBlockState(blockpos$mutableblockpos).is(BlockTags.BLOCKS_FLUID_FLOW)) {
                        BlockPos blockpos = blockpos$mutableblockpos.above(); // flipped
                        FluidState fluidstate1 = getter.getFluidState(blockpos);
                        if (this.affectsFlow(fluidstate1)) {
                            f = fluidstate1.getOwnHeight();
                            if (f > 0.0F) {
                                f1 = fluidState.getOwnHeight() - (f - 0.8888889F);
                            }
                        }
                    }
                } else if (f > 0.0F) {
                    f1 = fluidState.getOwnHeight() - f;
                }

                if (f1 != 0.0F) {
                    d0 += (float) direction.getStepX() * f1;
                    d1 += (float) direction.getStepZ() * f1;
                }
            }
        }

        Vec3 vec3 = new Vec3(d0, 0.0D, d1);
        if (fluidState.isFalling()) {
            for (Direction direction1 : Direction.Plane.HORIZONTAL) {
                blockpos$mutableblockpos.setWithOffset(pos, direction1);
                if (this.isSolidFace(getter, blockpos$mutableblockpos, direction1) || this.isSolidFace(getter, blockpos$mutableblockpos.above(), direction1)) {
                    vec3 = vec3.normalize().subtract(0.0D, -6.0D, 0.0D);
                    break;
                }
            }
        }

        return vec3.normalize();
    }

    private boolean affectsFlow(FluidState fluidState) {
        return fluidState.isEmpty() || fluidState.is(this);
    }

    protected void spread(ServerLevel level, BlockPos blockPos, BlockState state, FluidState fluidState) {
        if (!fluidState.isEmpty()) {
            if (!(blockPos.getY() < 320)) return;

            // Preliminary check if not source
            if (!fluidState.isSource()) {
                BlockState belowState = level.getBlockState(blockPos.below());
                FluidState belowFluidState = level.getFluidState(blockPos.below());

                if (!belowFluidState.isSource() && !belowFluidState.is(this)) {
                    boolean foundSource = false;

                    // Find directly North, South, East, West
                    for (Direction direction : Direction.Plane.HORIZONTAL) {
                        if (foundSource) break;
                        for (int i = 1; i <= this.flowWidth; i++) {
                            BlockPos dirPos = blockPos.relative(direction, i);
                            dirPos = dirPos.below();
                            FluidState foundFluidState = level.getFluidState(dirPos);
                            if (foundFluidState.is(this) && !foundFluidState.isSource()) {
                                foundSource = true;
                                break;

                                // Next else if will only fire at the very bottom of the gas pillar
                            } else if (!(belowState.getBlock() instanceof BucketPickup) && !(belowState.getBlock() instanceof LiquidBlock) && !(belowState.isAir())) {
                                // Plus shaped check
                                BlockPos xPlusOne = blockPos.offset(1, 0, 0);
                                BlockPos xMinusOne = blockPos.offset(-1, 0, 0);
                                BlockPos zPlusOne = blockPos.offset(0, 0, 1);
                                BlockPos zMinusOne = blockPos.offset(0, 0, -1);

                                FluidState fluidStateXP1 = level.getFluidState(xPlusOne);
                                FluidState fluidStateXM1 = level.getFluidState(xMinusOne);
                                FluidState fluidStateZP1 = level.getFluidState(zPlusOne);
                                FluidState fluidStateZM1 = level.getFluidState(zMinusOne);

                                if (fluidStateXP1.is(this) || fluidStateXM1.is(this) || fluidStateZP1.is(this) || fluidStateZM1.is(this)) {
                                    foundSource = true;
                                    break;
                                }
                                //foundSource = true;
                                //break;
                            }

                            // end of for loop
                        }
                    }
                    // End of find directly NSEW


                    if (!foundSource) {
                        level.setBlock(blockPos, Blocks.AIR.defaultBlockState(), 3);
                    }
                }

            }

            // "Traditional" Spread code
            BlockState blockstate = level.getBlockState(blockPos);
            BlockPos blockpos = blockPos.above();
            BlockState blockstate1 = level.getBlockState(blockpos);
            FluidState fluidstate = this.getNewLiquid(level, blockpos.below(), blockstate1);
            // Directions on the two lines below have been flipped
            if (this.canSpreadTo(level, blockPos, blockstate, Direction.UP, blockpos, blockstate1, level.getFluidState(blockpos), fluidstate)) {
                this.spreadTo(level, blockpos, blockstate1, Direction.UP, fluidstate);
                if (this.sourceNeighborCount(level, blockPos) >= 3 || this.isSource(fluidState)) {
                    this.spreadToSides(level, blockPos, fluidState, blockstate);
                }
            } else if (fluidState.isSource() || !this.isWaterHole(level, fluidstate, blockPos, blockstate, blockpos, blockstate1)) {
                this.spreadToSides(level, blockPos, fluidState, blockstate);
            }
            // End of "Traditional" spread code

        }
    }

    private void spreadToSides(ServerLevel level, BlockPos pos, FluidState fluidState, BlockState blockState) {
        int i = fluidState.getAmount() - this.getDropOff(level);
        if (fluidState.isFalling()) {
            i = 7;
        }

        if (i > 0) {
            Map<Direction, FluidState> map = this.getSpread(level, pos, blockState);

            for (Map.Entry<Direction, FluidState> entry : map.entrySet()) {
                Direction direction = entry.getKey();
                FluidState fluidstate = entry.getValue();
                BlockPos blockpos = pos.relative(direction);
                BlockState blockstate = level.getBlockState(blockpos);
                if (this.canSpreadTo(level, pos, blockState, direction, blockpos, blockstate, level.getFluidState(blockpos), fluidstate)) {
                    this.spreadTo(level, blockpos, blockstate, direction, fluidstate);
                }
            }

        }
    }

    private int sourceNeighborCount(LevelReader levelReader, BlockPos pos) {
        int i = 0;

        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos blockpos = pos.relative(direction);
            FluidState fluidstate = levelReader.getFluidState(blockpos);
            if (this.isSourceBlockOfThisType(fluidstate)) {
                ++i;
            }
        }

        return i;
    }

    private boolean isSourceBlockOfThisType(FluidState fluidState) {
        return fluidState.is(this) && fluidState.isSource();
    }

    // FlowingFluid inlines this check into its own spread, which this class replaces.
    private boolean canSpreadTo(BlockGetter level, BlockPos pos, BlockState state, Direction direction, BlockPos targetPos, BlockState targetState, FluidState targetFluidState, FluidState newFluid) {
        if (!this.canPassThroughWall(direction, level, pos, state, targetPos, targetState)) {
            return false;
        } else if (!targetFluidState.canBeReplacedWith(level, targetPos, newFluid, direction)) {
            return false;
        } else {
            return this.canHoldFluid(null, level, targetPos, targetState, newFluid);
        }
    }

    private boolean isWaterHole(BlockGetter getter, FluidState newFluid, BlockPos pos0, BlockState blockState0, BlockPos pos1, BlockState blockState1) {
        if (!this.canPassThroughWall(Direction.UP, getter, pos0, blockState0, pos1, blockState1)) {
            return false;
        } else {
            return blockState1.getFluidState().is(this) || this.canHoldFluid(null, getter, pos1, blockState1, newFluid);
        }
    }

    private boolean canPassThroughWall(Direction p_76062_, BlockGetter p_76063_, BlockPos p_76064_, BlockState p_76065_, BlockPos p_76066_, BlockState p_76067_) {
        Object2ByteLinkedOpenHashMap<BlockStatePairKey> object2bytelinkedopenhashmap;
        if (!p_76065_.getBlock().hasDynamicShape() && !p_76067_.getBlock().hasDynamicShape()) {
            object2bytelinkedopenhashmap = OCCLUSION_CACHE.get();
        } else {
            object2bytelinkedopenhashmap = null;
        }

        BlockStatePairKey block$blockstatepairkey;
        if (object2bytelinkedopenhashmap != null) {
            block$blockstatepairkey = new BlockStatePairKey(p_76065_, p_76067_, p_76062_);
            byte b0 = object2bytelinkedopenhashmap.getAndMoveToFirst(block$blockstatepairkey);
            if (b0 != 127) {
                return b0 != 0;
            }
        } else {
            block$blockstatepairkey = null;
        }

        VoxelShape voxelshape1 = p_76065_.getCollisionShape(p_76063_, p_76064_);
        VoxelShape voxelshape = p_76067_.getCollisionShape(p_76063_, p_76066_);
        boolean flag = !Shapes.mergedFaceOccludes(voxelshape1, voxelshape, p_76062_);
        if (object2bytelinkedopenhashmap != null) {
            if (object2bytelinkedopenhashmap.size() == 200) {
                object2bytelinkedopenhashmap.removeLastByte();
            }

            object2bytelinkedopenhashmap.putAndMoveToFirst(block$blockstatepairkey, (byte) (flag ? 1 : 0));
        }

        return flag;
    }


    private boolean canHoldFluid(LivingEntity user, BlockGetter getter, BlockPos pos, BlockState blockState, FluidState newFluid) {
        if (blockState.getBlock() instanceof LiquidBlockContainer container) {
            return container.canPlaceLiquid(user, getter, pos, blockState, newFluid);
        }
        return blockState.is(BlockTags.WASHED_AWAY_BY_FLUIDS);
    }


    @Override
    protected void spreadTo(LevelAccessor accessor, BlockPos pos, BlockState blockStateInQuestion, Direction p_76008_, FluidState fluidState) {
        if (blockStateInQuestion.getBlock() instanceof LiquidBlockContainer) {
            //System.out.println("spreadTo: instanceof LiquidBlockContainer for pos: " + pos.getX() + " " + pos.getY() + " " + pos.getZ());
            ((LiquidBlockContainer) blockStateInQuestion.getBlock()).placeLiquid(accessor, pos, blockStateInQuestion, fluidState);
        } else {
            //System.out.println("spreadTo: else hit ");

            if (!blockStateInQuestion.isAir()) {
                this.beforeDestroyingBlock(accessor, pos, blockStateInQuestion);
                //System.out.println("spreadTo: before destroying block ");

            }

            accessor.setBlock(pos, fluidState.createLegacyBlock(), 3);
        }

    }
    //

    /**
     * Reports every gas block as full for entities, breathing, and the camera. Gas is drawn hanging from
     * the ceiling while {@link #getOwnHeight} measures from the floor, and gas diffuses through its block
     * anyway; rendering and spreading read {@link #getOwnHeight} and are unaffected.
     */
    @Override
    public float getHeight(FluidState fluidState, BlockGetter getter, BlockPos pos) {
        return 1.0F;
    }

    @Override
    public int getAmount(FluidState fluidState) {
        return fluidState.isSource() ? this.flowWidth : super.getAmount(fluidState);
    }
}
