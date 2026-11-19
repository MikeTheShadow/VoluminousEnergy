## 1. Baseline measurement

- [x] 1.1 On the unchanged feature, add temporary timing around `VEOreDepositFeature.place` (accumulated `System.nanoTime` per call plus accepted and rejected counts, logged through `VoluminousEnergy.LOGGER` every 500 calls), start a fresh dev world with a fixed seed, run `/neoforge generate 0 0 0 48`, and record mean time per call and accept count in the change notes; the instrumentation is never committed

## 2. Feature rewrite

- [x] 2.1 Replace `VEOreDepositFeature.Configuration` with `(BlockStateProvider rawBlockState, List<OreConfiguration.TargetBlockState> perimeterTargets)` decoded from required fields `raw_block_state` and `perimeter_targets`; verify with `./gradlew compileJava`
- [x] 2.2 Rewrite `place` on `LakeMask`: generate the mask, a private `canPlace` keeping today's rules (lower-layer shell must be solid or the raw block, upper-layer shell must not be a liquid), then one x, z, y pass writing the core and shell through `LakeMask.perimeterState`, rolling `nextInt(2)` for every upper-layer shell position before the solidity test; drop the `canSeeSky` guard and the grass and mycelium pass; verify with `./gradlew compileJava`
- [x] 2.3 Add a private exposure check that finds each column's highest core or lower-layer shell position from the mask and rejects the deposit when its y is at least `level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z) - 1`, gated by `Config.PREVENT_SURFACE_ORE_DEPOSITS` and run before `canPlace`; verify with `./gradlew compileJava`

## 3. Deposit data

- [x] 3.1 Rewrite the seven overworld `*_deposit.json` configured features (bauxite, cinnabar, copper, galena, gold, iron, rutile) with `perimeter_targets` mapping `minecraft:stone_ore_replaceables` to the stone ore and `minecraft:deepslate_ore_replaceables` to the deepslate ore; verify a dev world loads with no worldgen registry errors in the log
- [x] 3.2 Rewrite `eighzo_deposit.json` with one `minecraft:block_match` target on `minecraft:end_stone` to Eighzo Ore; verify the same way
- [x] 3.3 With temporary per-deposit counters, generate three overworld seeds and an End area, classify each attempt by the old sky check, the new exposure rule, and `canPlace`, and raise each overworld biome modifier's `rarity` by (new accepted) / (old accepted and not exposed); record the counts in the change notes

## 4. Gametest

- [x] 4.1 Add `WorldgenTests` with a required test `worldgen_ore_deposit_shell_variants` that reads each deposit's configured feature from the registry and asserts, through `LakeMask.perimeterState`, that stone maps to the stone ore, deepslate and tuff map to the deepslate ore, dirt maps to nothing, and end stone maps to Eighzo Ore for the Eighzo deposit; register it at the bottom of `VEGameTests.all()` and verify with `./gradlew runGameTestServer`

## 5. Performance check

- [x] 5.1 Repeat 1.1 against the rewritten feature with the same seed and radius; the time per accepted deposit is within the baseline's run-to-run range; remove the instrumentation and record both numbers in the change notes

## 6. Verification

- [x] 6.1 `./gradlew compileJava` succeeds; no `src/generated/resources` change is expected, so `runData` is not required
- [x] 6.2 `./gradlew runGameTestServer` passes with the new test required
- [x] 6.3 On a throwaway dev-server world with seed 9705, generate 48 chunks around the overworld origin and the End at x 1600 with a temporary probe recording each accepted deposit's mask and every replaced-block to shell-ore pair; confirm all eight deposits generate, stone-type rock maps to the stone ore, deepslate and tuff to the deepslate ore, end stone to Eighzo Ore, and every other block is kept
- [x] 6.4 Restart on the saved world and check every recorded deposit in the finished terrain: with "Disallow surface ore deposits" on, no core or lower-shell column has a motion-blocking-free column above it except where a later feature dug one; side exposure and patchy upper shells at the surface still occur; with the option off, exposed deposits generate; remove the probe and delete the worlds
