Until group 8, `./gradlew compileJava` still fails elsewhere. A task in groups 3 to 7 is verified
when `./gradlew compileJava 2>&1 | grep 'src/main/java.*error:'` lists no errors in the files that
task names.

## 1. Record 26.3 behaviour

- [x] 1.1 In a `26.3-dev` worktree, add a gametest that runs every gaseous fluid in fixed rooms (open column,
  ceiling, offset ledges, source beside flow) and writes each gaseous fluid block's level, source, and falling
  flags; verify the recording is identical across two runs, and add it as a test resource
- [x] 1.2 In the same worktree, add the world setup for the upgrade test (placed sources and flows,
  filled tanks and machines, buckets, scanned chunks) and capture the machine NBT fixtures; verify
  the fixture files exist and name the 26.3 values they were made from

## 2. Build (design decision 1)

- [x] 2.1 Point `gradle.properties` at Minecraft 26.4 and NeoForge 26.4.0.0-beta, with
  `neo_version_range=[26.4.0.0-beta,)`, `minecraft_version_range=[26.4,26.5)`, `mapping_version=26.4`, and
  `mod_version=26.4-dev`; verify `./gradlew compileJava` reaches the mod's sources and the
  recompiled `neoforge` jar holds over 11 000 `net/minecraft` entries
- [x] 2.2 Add `jei_enabled=false` and make `build.gradle` skip the JEI dependencies and exclude
  `compat/jei/**` when it is false; verify no compile error names `compat/` or `mezz.jei`

## 3. Fluids (design decisions 2 to 4)

- [x] 3.1 Add `VEFlowingFluid` with the physics, overlay colour, textures, tint, density, and
  movement overrides from `VEFluidType`, then delete `VEFluidType`; verify no compile errors in it
- [x] 3.2 Port `VEFlowingGasFluid` onto it: merge `Source` and `Flowing`, drop its `FALLING`
  property, and keep every comparison's 26.3 meaning as listed in design decision 3; verify no
  compile errors in it
- [x] 3.3 Move all 23 fluid classes to one fluid, `Fluid.Properties` per the mapping table, block,
  and bucket, and give Crude Oil its tick delay subclass; verify no compile errors in `fluids/`
- [x] 3.4 In `VEFluids`, drop the `flowing_` registrations and `VE_FLUID_TYPES`, remove its
  `register` call in `VoluminousEnergy`, and delete the `fluid_type.voluminousenergy.*` keys from the
  five lang files; verify no compile errors and that `grep -r 'fluid_type\.' src/main/resources`
  finds nothing
- [x] 3.5 Review every fluid identity comparison in `src/main` (validators, `VETileEntity`,
  processors, crops, `WaterCropItem`, scanners, `WorldUtil`, `ChunkFluid`, recipe ingredients,
  `VERender`, reservoir feature) and keep its 26.3 meaning; verify each reviewed site is listed with
  its decision in the task report

  Reviewed sites. "Either variant" comparisons became `==` on fluids or `is` on states:
  `CreativeFluidScanner`, `OxidizerFluidsData`, `VEFluidReservoirFeature`, `GaseousFluidRenderer`, the
  Gas Fired Furnace and Dimensional Laser validators, `SawmillRecipe`, `RecipeFluid`,
  `FluidIngredient`, `VEFlowingFluid.isRisingGas`. `VERender` and `WorldUtil` drop their separate
  `FLOWING_` tests. `PumpTileProcessor` already requires a source and now uses `is`. `VEWaterCrop`
  takes the water source state. `ChunkFluid` needs no change (commented code only).
  `VEFlowingGasFluid` is covered by design decision 3.
- [x] 3.6 Read heat-source temperatures from the data map with a 300 K fallback in
  `IndustrialBlastingRecipe` and `BlastFurnaceScreen`; verify no compile errors in both
- [x] 3.7 Add `data/c/tags/fluid/lighter_than_air.json` with the seven gaseous fluids; verify it parses
- [x] 3.8 Port the fluid hooks in `VEGenericListener`; verify no compile errors in it

## 4. Blocks, items, and recipes (design decision 6)

- [x] 4.1 Replace `SoundType` with `BlockSoundSets` keys, and `noSound()` for gaseous fluid blocks; verify no
  compile error mentions `SoundType`
- [x] 4.2 Move `BitItem` off the removed bootstrap lookup by building its tool rules on demand, so the
  bit item itself gains no tool component; verify no compile errors in it
- [x] 4.3 Fix the remaining errors in `blocks/blocks/`, `blocks/tiles/`, `items/`, `recipe/`,
  `tools/energy/`, and `util/` (crops, `Mth.clamp`, changed signatures); verify no compile errors in
  those folders apart from files named in later tasks

## 5. Menus, screens, and registration (design decision 5)

- [x] 5.1 Pass a `Slot.Section` from `VESlot`, `VEContainer`, and `VEContainerFactory`; verify no
  compile errors in `blocks/containers/`
- [x] 5.2 Port `VEContainerScreen` and every machine and tank screen to `GuiPipeline`, the new
  `Renderable` signature, and slot-widget tooltips; verify no compile errors in `blocks/screens/`
- [x] 5.3 Port the IO, tank, slot, and Battery Box buttons to `extractContents`; verify no compile
  errors in `tools/buttons/`
- [x] 5.4 Register menu screens and the laser renderer in their client registries from client-only
  code; verify no compile errors and that no common class references them
- [x] 5.5 Port the fluid models, `VEFluidClientExtension`, `GaseousFluidRenderer`, and `VERender`;
  verify no compile errors in `client/`, `util/extensions/`, `events/`, and `tools/VERender.java`

## 6. Worldgen (design decision 7)

- [x] 6.1 Port `FluidReservoirCells`, `VEFluidCaveFeature`, and any other `world/` error to the
  26.4 biome resolver, surface, and height calls; verify no compile errors in `world/`
- [x] 6.2 Replace the tuff rules in the seven overworld deposit JSON files with 26.4 `ore_iron`'s
  rule list; verify each file's rules match it apart from the ore states

## 7. Data and datagen

- [x] 7.1 Run `./gradlew runClientData` once the code compiles and review the
  `src/generated/resources` diff; verify every change is explained
- [x] 7.2 Start the game test server and fix any hand-written data 26.4 rejects; verify the log has
  no datapack, registry, tag, or model errors for `voluminousenergy`

## 8. Compile and docs

- [x] 8.1 Fix the remaining errors until `./gradlew compileJava` and `./gradlew build` succeed, and
  confirm the jar holds no gametest or JEI classes
- [x] 8.2 Update `AGENTS.md`, `openspec/config.yaml`, and `.serena/memories/` to 26.4: the single
  fluid model, `VEFlowingFluid`, the JEI switch, and the release branch names; verify
  `grep -rn '26\.3' AGENTS.md openspec/config.yaml .serena/memories` shows only intentional history

## 9. Tests (design decision 8)

- [x] 9.1 Port `src/gametest` to the 26.4 fluid and registration APIs without weakening any
  assertion; verify it compiles
- [x] 9.2 Add gametests for the gaseous fluid recordings from 1.1, a heat source set through the data map, the
  `c:lighter_than_air` members, `canPushEntity` leaving entities unmoved in flowing liquid, and tuff
  at y 3 and y 4 in a deposit shell; verify each fails when its behaviour is deliberately broken
- [x] 9.3 Move `autotest.py` from the 26.2/26.3 pair to 26.3/26.4, including the upgrade test with
  the setup from 1.2; verify `autotest.py t0` runs and `runs/server/server.properties` is unchanged

## 10. Verification

- [x] 10.1 `./gradlew runGameTestServer` passes with every required test green
- [ ] 10.2 `python3 -I src/gametest/autotest/autotest.py --dir <scratch dir> all` passes, with the
  seed and survey size recorded and sealing checked where petroleum caves meet ice caves

  Status: T0, T1, T2, T4, T5 pass, and T3 passes except the reservoir sealing surveys (T3.5, T3.11,
  T3.12, T3.15), which await the maintainer's decision. Their openings are all caused by oil
  geysers cutting beside natural gas reservoirs: 26.3 shows them too (seed 9705, 70 openings), and
  with geysers moved out of the overworld both versions show none. Survey seed -4172144997902289642,
  radius 60 chunks. T3.13 passes after its check stopped counting reservoir oil exposed in a cut.
  Cave sealing where tunnels start in ice caves: seed 4, radius 20, no unexplained openings.
- [ ] 10.3 Review the T5 screenshots, then hand over the human checks via `./gradlew runClient`:
  every machine screen with tooltips, shift-click, and side buttons; gaseous and liquid fluid rendering, fog,
  and overlays; the Dimensional Laser beam; block sounds; and walking, swimming, and jumping in
  Crude Oil, Mercury, and a gaseous fluid

  Status: screenshots reviewed and compared with 26.3 from the same world. The human checks are
  outstanding.
