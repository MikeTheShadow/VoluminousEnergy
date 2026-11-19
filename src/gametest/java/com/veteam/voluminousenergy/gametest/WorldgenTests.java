package com.veteam.voluminousenergy.gametest;

import com.veteam.voluminousenergy.VoluminousEnergy;
import com.veteam.voluminousenergy.blocks.blocks.VEBlocks;
import com.veteam.voluminousenergy.world.feature.LakeMask;
import com.veteam.voluminousenergy.world.feature.VEOreDepositFeature;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;

import java.util.List;

/**
 * Worldgen: ore deposit shells choose their ore from the replaced block (spec worldgen/ore-deposits).
 */
public class WorldgenTests {
    private WorldgenTests() {
    }

    static void register(List<GameTestDefinition> tests) {
        tests.add(GameTestDefinition.of("worldgen_ore_deposit_shell_variants", 20, WorldgenTests::oreDepositShellVariants));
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
