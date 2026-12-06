package com.veteam.voluminousenergy.items;

import com.veteam.voluminousenergy.fluids.VEFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.features.TreeFeatures;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.PositionalRandomFactory;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.level.BlockGrowFeatureEvent;
import org.jetbrains.annotations.Nullable;


public class AmmoniumNitrateBucket extends BucketItem {
    public AmmoniumNitrateBucket(Fluid fluid, Properties properties) {
        super(fluid, properties);
    }

    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos blockpos = context.getClickedPos();
        BlockPos blockpos1 = blockpos.relative(context.getClickedFace());
        BlockState initialState = level.getBlockState(blockpos);
        ItemStack held = context.getItemInHand();
        int beforeCount = held.getCount();
        if (applyFertInternal(held, level, blockpos, context.getPlayer(), false)) {
            if (!level.isClientSide()) {
                level.levelEvent(1505, blockpos, 0);
            }

            if (!isGroundedSapling(initialState) && held.getCount() == beforeCount) {
                applyFertInternal(held, level, blockpos, context.getPlayer(), false);
                if (!level.isClientSide()) {
                    level.levelEvent(1505, blockpos, 0);
                }
            }

            if (held.getCount() == beforeCount) {
                consumeAndReturnBucket(context);
            }
            return (level.isClientSide() ? InteractionResult.SUCCESS : InteractionResult.SUCCESS_SERVER);
        } else {
            BlockState blockstate = level.getBlockState(blockpos);
            boolean flag = blockstate.isFaceSturdy(level, blockpos, context.getClickedFace());
            if (flag && growWaterPlant(held, level, blockpos1, context.getClickedFace())) {
                if (!level.isClientSide()) {
                    level.levelEvent(1505, blockpos1, 0);
                }

                consumeAndReturnBucket(context);
                return (level.isClientSide() ? InteractionResult.SUCCESS : InteractionResult.SUCCESS_SERVER);
            } else {
                return super.useOn(context);
            }
        }
    }

    /**
     * Replaces the used bucket in the active hand with an empty bucket in Survival, or leaves it
     * intact in Creative.
     */
    private static void consumeAndReturnBucket(UseOnContext context) {
        if (context.getLevel().isClientSide()) {
            return;
        }
        Player player = context.getPlayer();
        ItemStack held = context.getItemInHand();
        if (player == null) {
            held.shrink(1);
            return;
        }
        ItemStack result = ItemUtils.createFilledResult(held, player, new ItemStack(Items.BUCKET));
        player.setItemInHand(context.getHand(), result);
    }

    private static boolean isGroundedSapling(BlockState state) {
        if (!(state.getBlock() instanceof SaplingBlock)) {
            return false;
        }
        return !(state.getBlock() instanceof MangrovePropaguleBlock && state.getValue(MangrovePropaguleBlock.HANGING));
    }

    // Derived from applyBonemeal
    public static boolean applyFert(ItemStack itemStack, Level level, BlockPos pos, Player player) {
        return applyFertInternal(itemStack, level, pos, player, true);
    }

    private static boolean applyFertInternal(ItemStack itemStack, Level level, BlockPos pos, Player player, boolean consumeStack) {
        BlockState blockstate = level.getBlockState(pos);
        var event = EventHooks.fireBonemealEvent(player, level, pos, blockstate, itemStack);
        if (event.isCanceled()) return event.isSuccessful();
        if (blockstate.getBlock() instanceof BonemealableBlock) {
            Block block = blockstate.getBlock();
            BonemealableBlock bonemealableblock = (BonemealableBlock) blockstate.getBlock();
            // SaplingBlock.isValidBonemealTarget returns false on clients in 26.1+, which would
            // let BucketItem.use place fluid beside the grown tree if useOn returned PASS.
            if (level.isClientSide() && isGroundedSapling(blockstate)) {
                return true;
            }
            if (bonemealableblock.isValidBonemealTarget(level, pos, blockstate)) {
                if (level instanceof ServerLevel serverLevel) {
                    if (isGroundedSapling(blockstate)) {
                        BlockState readyState = blockstate.hasProperty(BlockStateProperties.STAGE)
                                ? blockstate.setValue(BlockStateProperties.STAGE, 1)
                                : blockstate;
                        growSapling(serverLevel, pos, readyState, (SaplingBlock) block);
                    } else {
                        if (bonemealableblock.isBonemealSuccess(level, level.getRandom(), pos, blockstate)) {
                            bonemealableblock.performBonemeal(serverLevel, level.getRandom(), pos, blockstate);
                        }
                    }
                    if (consumeStack) {
                        itemStack.shrink(1);
                    }
                }

                return true;
            }
        }

        return false;
    }

    /**
     * Grows a sapling once while favoring its large single-sapling variant. Known vanilla large
     * tree features are attempted directly with a fallback to normal growth; other and modded
     * saplings use a single biased-random attempt so secondary large variants are preferred without
     * hardcoding mod compatibility.
     */
    private static void growSapling(ServerLevel level, BlockPos pos, BlockState state, SaplingBlock saplingBlock) {
        ResourceKey<ConfiguredFeature<?, ?>> preferredLarge = preferredLargeTreeFeature(level, pos, saplingBlock);
        if (preferredLarge != null) {
            if (!tryPlaceTreeFeature(level, pos, state, preferredLarge)) {
                saplingBlock.advanceTree(level, pos, state, level.getRandom());
            }
            return;
        }

        if (saplingBlock == Blocks.SPRUCE_SAPLING) {
            // 2x2 spruce uses secondaryChance to swap MEGA_SPRUCE for MEGA_PINE; leave it unbiased.
            saplingBlock.advanceTree(level, pos, state, level.getRandom());
            return;
        }

        saplingBlock.advanceTree(level, pos, state, new FirstFloatZeroRandomSource(level.getRandom()));
    }

    @Nullable
    private static ResourceKey<ConfiguredFeature<?, ?>> preferredLargeTreeFeature(ServerLevel level, BlockPos pos, SaplingBlock saplingBlock) {
        if (saplingBlock == Blocks.OAK_SAPLING) {
            return hasFlowersNearby(level, pos) ? TreeFeatures.FANCY_OAK_BEES_005 : TreeFeatures.FANCY_OAK;
        }
        if (saplingBlock == Blocks.BIRCH_SAPLING) {
            return TreeFeatures.SUPER_BIRCH_BEES_0002;
        }
        if (saplingBlock == Blocks.MANGROVE_PROPAGULE) {
            return TreeFeatures.TALL_MANGROVE;
        }
        return null;
    }

    private static boolean hasFlowersNearby(ServerLevel level, BlockPos pos) {
        for (BlockPos checkPos : BlockPos.MutableBlockPos.betweenClosed(
                pos.below().north(2).west(2),
                pos.above().south(2).east(2))) {
            if (level.getBlockState(checkPos).is(BlockTags.FLOWERS)) {
                return true;
            }
        }
        return false;
    }

    private static boolean tryPlaceTreeFeature(ServerLevel level, BlockPos pos, BlockState saplingState,
                                               ResourceKey<ConfiguredFeature<?, ?>> featureKey) {
        Holder<ConfiguredFeature<?, ?>> holder = level.registryAccess()
                .lookupOrThrow(Registries.CONFIGURED_FEATURE)
                .get(featureKey)
                .orElse(null);
        BlockGrowFeatureEvent event = EventHooks.fireBlockGrowFeature(level, level.getRandom(), pos, holder);
        if (event.isCanceled()) {
            return true;
        }
        holder = event.getFeature();
        if (holder == null) {
            return false;
        }
        BlockState fluidState = saplingState.getFluidState().createLegacyBlock();
        level.setBlock(pos, fluidState, 4);
        if (holder.value().place(level, level.getChunkSource().getGenerator(), level.getRandom(), pos)) {
            if (level.getBlockState(pos) == fluidState) {
                level.sendBlockUpdated(pos, saplingState, fluidState, 2);
            }
            return true;
        }
        level.setBlock(pos, saplingState, 4);
        return false;
    }

    /**
     * Delegating {@link RandomSource} that returns {@code 0.0F} on its first {@link #nextFloat()}
     * call so {@code TreeGrower}'s {@code random.nextFloat() < secondaryChance} branch selects a
     * sapling's secondary variant on the first try.
     */
    private static class FirstFloatZeroRandomSource implements RandomSource {
        private final RandomSource delegate;
        private boolean biased;

        private FirstFloatZeroRandomSource(RandomSource delegate) {
            this.delegate = delegate;
        }

        @Override
        public RandomSource fork() {
            return delegate.fork();
        }

        @Override
        public PositionalRandomFactory forkPositional() {
            return delegate.forkPositional();
        }

        @Override
        public void setSeed(long seed) {
            delegate.setSeed(seed);
        }

        @Override
        public int nextInt() {
            return delegate.nextInt();
        }

        @Override
        public int nextInt(int bound) {
            return delegate.nextInt(bound);
        }

        @Override
        public long nextLong() {
            return delegate.nextLong();
        }

        @Override
        public boolean nextBoolean() {
            return delegate.nextBoolean();
        }

        @Override
        public float nextFloat() {
            if (!biased) {
                biased = true;
                return 0.0F;
            }
            return delegate.nextFloat();
        }

        @Override
        public double nextDouble() {
            return delegate.nextDouble();
        }

        @Override
        public double nextGaussian() {
            return delegate.nextGaussian();
        }
    }

    public static boolean growWaterPlant(ItemStack itemStack, Level level, BlockPos pos, @Nullable Direction direction) {
        if (level.getBlockState(pos).is(Blocks.WATER) && level.getFluidState(pos).getAmount() == 8) {
            if (!(level instanceof ServerLevel)) {
                return true;
            } else {
                RandomSource random = level.getRandom();

                label78:
                for (int i = 0; i < 128; ++i) {
                    BlockPos blockpos = pos;
                    BlockState blockstate = Blocks.SEAGRASS.defaultBlockState();

                    for (int j = 0; j < i / 16; ++j) {
                        blockpos = blockpos.offset(random.nextInt(3) - 1, (random.nextInt(3) - 1) * random.nextInt(3) / 2, random.nextInt(3) - 1);
                        if (level.getBlockState(blockpos).isCollisionShapeFullBlock(level, blockpos)) {
                            continue label78;
                        }
                    }

                    Holder<Biome> holder = level.getBiome(blockpos);
                    if (holder.is(Biomes.WARM_OCEAN)) {
                        if (i == 0 && direction != null && direction.getAxis().isHorizontal()) {
                            blockstate = BuiltInRegistries.BLOCK
                                    .getRandomElementOf(BlockTags.WALL_CORALS, level.getRandom())
                                    .map(wallCoral -> wallCoral.value().defaultBlockState())
                                    .orElse(blockstate);
                            if (blockstate.hasProperty(BaseCoralWallFanBlock.FACING)) {
                                blockstate = blockstate.setValue(BaseCoralWallFanBlock.FACING, direction);
                            }
                        } else if (random.nextInt(4) == 0) {
                            blockstate = BuiltInRegistries.BLOCK
                                    .getRandomElementOf(BlockTags.UNDERWATER_BONEMEALS, level.getRandom())
                                    .map(underwaterPlant -> underwaterPlant.value().defaultBlockState())
                                    .orElse(blockstate);
                        }
                    }

                    if (blockstate.is(BlockTags.WALL_CORALS, (p_204093_) -> {
                        return p_204093_.hasProperty(BaseCoralWallFanBlock.FACING);
                    })) {
                        for (int k = 0; !blockstate.canSurvive(level, blockpos) && k < 4; ++k) {
                            blockstate = blockstate.setValue(BaseCoralWallFanBlock.FACING, Direction.Plane.HORIZONTAL.getRandomDirection(random));
                        }
                    }

                    if (blockstate.canSurvive(level, blockpos)) {
                        BlockState blockstate1 = level.getBlockState(blockpos);
                        if (blockstate1.is(Blocks.WATER) && level.getFluidState(blockpos).getAmount() == 8) {
                            level.setBlock(blockpos, blockstate, 3);
                        } else if (blockstate1.is(Blocks.SEAGRASS) && random.nextInt(10) == 0) {
                            ((BonemealableBlock) Blocks.SEAGRASS).performBonemeal((ServerLevel) level, random, blockpos, blockstate1);
                        }
                    }
                }

                return true;
            }
        } else {
            return false;
        }
    }
}

