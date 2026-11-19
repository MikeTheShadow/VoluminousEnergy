package com.veteam.voluminousenergy.world.feature;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.veteam.voluminousenergy.tools.Config;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.BlockReplacement;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;

import java.util.List;

/**
 * A lake-shaped blob of raw ore blocks wrapped in an ore shell chosen per position from the
 * configuration's perimeter targets. The shell is complete in the lower half of the box and patchy
 * in the upper half; only the upper half may be left open to the sky.
 */
public record VEOreDepositFeature(Holder<BlockStateProvider> rawBlockState, List<BlockReplacement> perimeterTargets) implements Feature {
    private static final int LOWER_LAYERS = LakeMask.HEIGHT / 2;

    public static final MapCodec<VEOreDepositFeature> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            BlockStateProvider.CODEC.fieldOf("raw_block_state").forGetter(VEOreDepositFeature::rawBlockState),
            BlockReplacement.CODEC.listOf().fieldOf("perimeter_targets").forGetter(VEOreDepositFeature::perimeterTargets)
    ).apply(instance, VEOreDepositFeature::new));

    @Override
    public MapCodec<VEOreDepositFeature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        BlockState rawState = rawBlockState.value().getState(level, random, origin);
        BlockPos corner = origin.below(LOWER_LAYERS);
        LakeMask mask = LakeMask.generate(random);

        if (Config.PREVENT_SURFACE_ORE_DEPOSITS.get() && isOpenToSky(level, corner, mask)) {
            return false;
        }

        if (!canPlace(level, corner, mask, rawState)) {
            return false;
        }

        for (int x = 0; x < LakeMask.WIDTH; ++x) {
            for (int z = 0; z < LakeMask.WIDTH; ++z) {
                for (int y = 0; y < LakeMask.HEIGHT; ++y) {
                    BlockPos pos = corner.offset(x, y, z);
                    if (mask.isInside(x, y, z)) {
                        level.setBlock(pos, rawState, 2);
                        continue;
                    }

                    if (!mask.isBorder(x, y, z) || y >= LOWER_LAYERS && random.nextInt(2) == 0) {
                        continue;
                    }

                    BlockState existing = level.getBlockState(pos);
                    if (!existing.isSolid()) {
                        continue;
                    }

                    BlockState oreState = LakeMask.perimeterState(perimeterTargets, existing, pos, random);
                    if (oreState != null) {
                        level.setBlock(pos, oreState, 2);
                    }
                }
            }
        }

        return true;
    }

    /**
     * Returns true when, in any column, the highest core or lower-shell position would be left with
     * no motion-blocking block above it. The worldgen heightmap reflects terrain after carvers, so a
     * ravine counts as open sky and a roofed cave does not.
     */
    private static boolean isOpenToSky(WorldGenLevel level, BlockPos corner, LakeMask mask) {
        ChunkAccess chunk = null;
        for (int x = 0; x < LakeMask.WIDTH; ++x) {
            for (int z = 0; z < LakeMask.WIDTH; ++z) {
                int coveredLayer = highestCoveredLayer(mask, x, z);
                if (coveredLayer < 0) {
                    continue;
                }

                int worldX = corner.getX() + x;
                int worldZ = corner.getZ() + z;
                int chunkX = SectionPos.blockToSectionCoord(worldX);
                int chunkZ = SectionPos.blockToSectionCoord(worldZ);
                if (chunk == null || chunk.getPos().x() != chunkX || chunk.getPos().z() != chunkZ) {
                    chunk = level.getChunk(chunkX, chunkZ);
                }

                if (corner.getY() + coveredLayer >= chunk.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, worldX, worldZ)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static int highestCoveredLayer(LakeMask mask, int x, int z) {
        for (int y = LakeMask.HEIGHT - 1; y >= LOWER_LAYERS; --y) {
            if (mask.isInside(x, y, z)) {
                return y;
            }
        }
        for (int y = LOWER_LAYERS - 1; y >= 0; --y) {
            if (mask.isInside(x, y, z) || mask.isBorder(x, y, z)) {
                return y;
            }
        }
        return -1;
    }

    private static boolean canPlace(WorldGenLevel level, BlockPos corner, LakeMask mask, BlockState rawState) {
        for (int x = 0; x < LakeMask.WIDTH; ++x) {
            for (int z = 0; z < LakeMask.WIDTH; ++z) {
                for (int y = 0; y < LakeMask.HEIGHT; ++y) {
                    if (!mask.isBorder(x, y, z)) {
                        continue;
                    }

                    BlockState existing = level.getBlockState(corner.offset(x, y, z));
                    if (y >= LOWER_LAYERS && existing.liquid()) {
                        return false;
                    }

                    if (y < LOWER_LAYERS && !existing.isSolid() && existing != rawState) {
                        return false;
                    }
                }
            }
        }
        return true;
    }
}
