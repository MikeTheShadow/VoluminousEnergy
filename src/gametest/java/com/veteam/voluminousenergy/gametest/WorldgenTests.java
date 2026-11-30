package com.veteam.voluminousenergy.gametest;

import com.veteam.voluminousenergy.VoluminousEnergy;
import com.veteam.voluminousenergy.blocks.blocks.VEBlocks;
import com.veteam.voluminousenergy.tools.Config;
import com.veteam.voluminousenergy.world.feature.LakeMask;
import com.veteam.voluminousenergy.world.feature.VEOreDepositFeature;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;

import java.util.List;
import java.util.Set;

/**
 * Worldgen: ore deposit shells choose their ore from the replaced block (spec worldgen/ore-deposits).
 */
public class WorldgenTests {
    private WorldgenTests() {
    }

    static void register(List<GameTestDefinition> tests) {
        tests.add(GameTestDefinition.of("worldgen_ore_deposit_shell_variants", 20, WorldgenTests::oreDepositShellVariants));
        tests.add(GameTestDefinition.of("worldgen_ore_deposit_places_core_and_shell", 20, WorldgenTests::oreDepositPlacesCoreAndShell));
    }

    private record OverworldDeposit(String name, Block stoneOre, Block deepslateOre) {
    }

    private static List<OverworldDeposit> overworldDeposits() {
        return List.of(
                new OverworldDeposit("bauxite_deposit", VEBlocks.BAUXITE_ORE.get(), VEBlocks.DEEPSLATE_BAUXITE_ORE.get()),
                new OverworldDeposit("cinnabar_deposit", VEBlocks.CINNABAR_ORE.get(), VEBlocks.DEEPSLATE_CINNABAR_ORE.get()),
                new OverworldDeposit("copper_deposit", Blocks.COPPER_ORE, Blocks.DEEPSLATE_COPPER_ORE),
                new OverworldDeposit("galena_deposit", VEBlocks.GALENA_ORE.get(), VEBlocks.DEEPSLATE_GALENA_ORE.get()),
                new OverworldDeposit("gold_deposit", Blocks.GOLD_ORE, Blocks.DEEPSLATE_GOLD_ORE),
                new OverworldDeposit("iron_deposit", Blocks.IRON_ORE, Blocks.DEEPSLATE_IRON_ORE),
                new OverworldDeposit("rutile_deposit", VEBlocks.RUTILE_ORE.get(), VEBlocks.DEEPSLATE_RUTILE_ORE.get())
        );
    }

    /**
     * Each overworld deposit turns stone-type rock into its stone ore and deepslate or tuff into its
     * deepslate ore while leaving dirt alone, and the Eighzo deposit turns end stone into Eighzo Ore.
     */
    private static void oreDepositShellVariants(GameTestHelper helper) {
        RandomSource random = helper.getLevel().getRandom();
        for (OverworldDeposit deposit : overworldDeposits()) {
            List<OreConfiguration.TargetBlockState> targets = perimeterTargets(helper, deposit.name());
            assertShell(helper, deposit.name(), targets, Blocks.STONE, deposit.stoneOre(), random);
            assertShell(helper, deposit.name(), targets, Blocks.ANDESITE, deposit.stoneOre(), random);
            assertShell(helper, deposit.name(), targets, Blocks.DEEPSLATE, deposit.deepslateOre(), random);
            assertShell(helper, deposit.name(), targets, Blocks.TUFF, deposit.deepslateOre(), random);
            assertShell(helper, deposit.name(), targets, Blocks.DIRT, null, random);
        }

        List<OreConfiguration.TargetBlockState> eighzoTargets = perimeterTargets(helper, "eighzo_deposit");
        assertShell(helper, "eighzo_deposit", eighzoTargets, Blocks.END_STONE, VEBlocks.EIGHZO_ORE.get(), random);
        assertShell(helper, "eighzo_deposit", eighzoTargets, Blocks.STONE, null, random);
        GameTestLog.pass(helper, "worldgen_ore_deposit_shell_variants", "deposits=" + (overworldDeposits().size() + 1));
    }

    /**
     * Running {@link VEOreDepositFeature} end-to-end places a raw-ore core wrapped in stone ore
     * above and deepslate ore below, and refuses to place open to the sky when configured.
     */
    private static void oreDepositPlacesCoreAndShell(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(VoluminousEnergy.MODID, "bauxite_deposit");
        ConfiguredFeature<?, ?> feature = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).get(id);
        helper.assertTrue(feature != null, id + " is not registered");

        BlockPos corner = helper.absolutePos(new BlockPos(0, 180, 0));
        BlockPos origin = corner.above(LakeMask.HEIGHT / 2);
        boolean previousPreventSurface = Config.PREVENT_SURFACE_ORE_DEPOSITS.get();
        try {
            // Prime OCEAN_FLOOR_WG on all chunks touched by the 16x8x16 deposit box, with only the
            // lower half filled so the upper core pokes above OCEAN_FLOOR_WG (open to the sky).
            for (int dx = 0; dx <= LakeMask.WIDTH; dx += 8) {
                for (int dz = 0; dz <= LakeMask.WIDTH; dz += 8) {
                    Heightmap.primeHeightmaps(level.getChunk(corner.offset(dx, 0, dz)), Set.of(Heightmap.Types.OCEAN_FLOOR_WG));
                }
            }
            fillLowerHalfDeepslate(level, corner);
            Config.PREVENT_SURFACE_ORE_DEPOSITS.set(true);
            boolean placedExposed = feature.place(level, level.getChunkSource().getGenerator(), RandomSource.create(42L), origin);
            helper.assertFalse(placedExposed, "bauxite_deposit placed open to the sky while PREVENT_SURFACE_ORE_DEPOSITS was true");

            fillStoneAndDeepslateBox(level, corner);
            Config.PREVENT_SURFACE_ORE_DEPOSITS.set(false);
            boolean placed = feature.place(level, level.getChunkSource().getGenerator(), RandomSource.create(42L), origin);
            helper.assertTrue(placed, "bauxite_deposit failed to place inside solid stone and deepslate");

            int rawCore = 0;
            int stoneShell = 0;
            int deepslateShell = 0;
            for (int x = 0; x < LakeMask.WIDTH; x++) {
                for (int z = 0; z < LakeMask.WIDTH; z++) {
                    for (int y = 0; y < LakeMask.HEIGHT; y++) {
                        Block block = level.getBlockState(corner.offset(x, y, z)).getBlock();
                        if (block == VEBlocks.RAW_BAUXITE_BLOCK.get()) {
                            rawCore++;
                        } else if (block == VEBlocks.BAUXITE_ORE.get()) {
                            stoneShell++;
                        } else if (block == VEBlocks.DEEPSLATE_BAUXITE_ORE.get()) {
                            deepslateShell++;
                        }
                    }
                }
            }
            helper.assertTrue(rawCore > 0, "bauxite_deposit placed no raw bauxite core blocks");
            helper.assertTrue(stoneShell > 0, "bauxite_deposit placed no stone Bauxite Ore shell blocks");
            helper.assertTrue(deepslateShell > 0, "bauxite_deposit placed no Deepslate Bauxite Ore shell blocks");
            GameTestLog.pass(helper, "worldgen_ore_deposit_places_core_and_shell",
                    "raw=" + rawCore + ",stone=" + stoneShell + ",deepslate=" + deepslateShell);
        } finally {
            Config.PREVENT_SURFACE_ORE_DEPOSITS.set(previousPreventSurface);
            for (int x = 0; x < LakeMask.WIDTH; x++) {
                for (int z = 0; z < LakeMask.WIDTH; z++) {
                    for (int y = 0; y < LakeMask.HEIGHT; y++) {
                        level.setBlock(corner.offset(x, y, z), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
    }

    private static void fillLowerHalfDeepslate(ServerLevel level, BlockPos corner) {
        for (int x = 0; x < LakeMask.WIDTH; x++) {
            for (int z = 0; z < LakeMask.WIDTH; z++) {
                for (int y = 0; y < LakeMask.HEIGHT / 2; y++) {
                    level.setBlock(corner.offset(x, y, z), Blocks.DEEPSLATE.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
        }
    }

    private static void fillStoneAndDeepslateBox(ServerLevel level, BlockPos corner) {
        for (int x = 0; x < LakeMask.WIDTH; x++) {
            for (int z = 0; z < LakeMask.WIDTH; z++) {
                for (int y = 0; y < LakeMask.HEIGHT; y++) {
                    BlockState state = y < LakeMask.HEIGHT / 2 ? Blocks.DEEPSLATE.defaultBlockState() : Blocks.STONE.defaultBlockState();
                    level.setBlock(corner.offset(x, y, z), state, Block.UPDATE_CLIENTS);
                }
            }
        }
    }

    private static List<OreConfiguration.TargetBlockState> perimeterTargets(GameTestHelper helper, String name) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(VoluminousEnergy.MODID, name);
        ConfiguredFeature<?, ?> feature = helper.getLevel().registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).get(id);
        helper.assertTrue(feature != null && feature.config() instanceof VEOreDepositFeature.Configuration, id + " is not a registered ore deposit");
        return ((VEOreDepositFeature.Configuration) feature.config()).perimeterTargets();
    }

    private static void assertShell(GameTestHelper helper, String name, List<OreConfiguration.TargetBlockState> targets,
                                    Block replaced, Block expected, RandomSource random) {
        BlockState shell = LakeMask.perimeterState(targets, replaced.defaultBlockState(), random);
        Block actual = shell == null ? null : shell.getBlock();
        helper.assertTrue(actual == expected, name + " turns " + replaced + " into " + actual + ", expected " + expected);
    }
}
