# Proposal

## Why

A post-merge code review of the `audit-approved-bug-fixes` implementation across `1.21.1-dev` and `26.1-dev` through `26.3-dev` uncovered concrete defects across machine processors, bucket and durability interactions, recipe caching, fluid and item capability validation, fluid hazards, JEI multiblock banners, client/server separation, and two vacuous gametests. Addressing them starting on `1.21.1-dev` and merging upward through `26.1-dev`, `26.2-dev`, and `26.3-dev` closes every common defect once and handles each Minecraft version's specific API differences cleanly in place.

## What Changes

- **Generators, Furnaces, Pumps, and Processors**
  - Make `GeneratorProcessor` generate energy on the final burn tick (`counter == 1`), respect `!allowOverflow` on that final tick, clamp `process_time` to at least 1, and drop its duplicate counter decrement, so Stirling and Primitive Stirling Generators produce full FE for every burn and never void 1-tick fuel recipes.
  - Require valid fuel on the final tick of `GasFiredFurnaceProcessor` (preventing free 1-tick smelting with an empty tank) and stop `LIT` from flipping twice per tick when the output slot is full while fuel is burning.
  - Preserve saved mid-craft progress in `BasicProcessor.updateCounter(VERecipe, VETileEntity)` across chunk and world reloads when the same recipe resumes (matching `ElectricFurnaceProcessor` and `GasFiredFurnaceProcessor`).
  - Persist `PumpTileProcessor`'s exhausted scan cursor at `minY`, break its per-tick loop once `minY` finishes, skip unloaded chunks instead of force-loading them, and check fluid compatibility before replacing world source blocks with air so a mismatched fluid in the tank never voids world sources.
  - Make `AirCompressorProcessor` wait a full cycle on fresh placement instead of producing compressed air on tick 1, and call `tile.markFluidInputDirty()` in both `AirCompressorProcessor` and `DimensionalLaserRecipeProcessor` so waiting empty buckets fill once tank 0 reaches 1,000 mB.

- **Recipe Thread-Safety, Stale Caches, and Sawmill Zero-Fluid Config**
  - Populate `VERecipe` lazy collections (`ingredients`, `fluidIngredientList`, `results`, `fluidOutputList`) into local lists before publishing them through `volatile` fields so concurrent integrated-server and client/JEI reads never observe empty or half-built lists.
  - Recompute `VERecipe.getPotentialRecipes(tileEntity)` in `VEItemStackHandler.isValid()` and `MultiFluidSlotWrapper.acceptsFluid()` whenever `BasicProcessor.isRecipeDirty()` is set (or clear the cached list on dirty), preventing same-tick false rejections after consumption/extraction and preventing incompatible second-input jams in multi-input machines.
  - Return an empty fluid output list from `SawmillRecipe.getOutputFluids()` when `Config.SAWMILL_FLUID_AMOUNT` is 0 instead of `List.of(FluidStack.EMPTY)`, avoiding multiplayer recipe sync `EncoderException` crashes and non-empty tank deadlocks.

- **Bucket, Sapling, Solarium, Multitool, Crop, and Fluid Hazard Fixes**
  - Fix `AmmoniumNitrateBucket`: stop shrinking `itemStack` twice or firing a second `BonemealEvent` on an empty stack for non-saplings, return the bucket to the used hand (supporting offhand use and preventing canceled-event bucket dupes), and respect `BlockGrowFeatureEvent` cancellation without retrying growth. On `26.1-dev`+, also handle MC 26.1+ client-side `SaplingBlock.isValidBonemealTarget` returning `false` so right-clicking a sapling does not fall through to fluid placement; on `26.3-dev`, remove `FirstFloatZeroRandomSource` because MC 26.3's `WeightedList` `TreeGrower` ignores `nextFloat()` and leaked `0.0F` into Cherry beehive and tree decorators.
  - Guard `ToolUtil.damageSolariumItem` on `1.21.1-dev` with `!stack.isDamageableItem()`, and on `26.1-dev`+ remove the `damageItem` override on the five Solarium tools so MC 26.1+ `ItemStack.hurtAndBreak()` applies `DataComponents.UNBREAKABLE` and Unbreaking before `setDamage` -> `ToolUtil.absorbSolariumDamage()` absorbs remaining damage (while `ItemStack.applyDamage()` checks `isBroken()` after `setDamageValue`, still preventing 1-durability shattering).
  - Preserve custom names and data components on `BitItem` stacks in `ToolingStationSlotWithIOListening.unmount()` by copying the stored stack instead of creating a bare `new ItemStack(bitItem, 1)`.
  - Override `placeLiquid` alongside `canPlaceLiquid` in `VEWaterCrop` so direct `LiquidBlockContainer.placeLiquid` callers cannot waterlog the upper half of a Rice Crop.
  - Harden `FumingAcidFlowingFluidBlock` so entities entering already on fire with `remainingFireTicks >= targetTicks` do not let `onFire` override the acid death message, and `ACID_FIRE_DURATION = 20` avoids zero afterburn and 1-tick fire flicker.

- **Transfer Validation, Fluid Scanner, GUI/JEI, Server-Safety Boundary, and Gametests**
  - Make `MultiFluidSlotWrapper.isFluidValid()` (`isValid()` on `26.3-dev`) check `isSideEnabled()` so disabled tank sides report invalid consistently with fills, and make `MultiSlotWrapper.isItemValid()` on `1.21.1-dev` through `26.2-dev` reject `OUTPUT`, `FLUID_OUTPUT`, and disabled slots (matching `26.3-dev`).
  - Fix `FluidScanner` shift-right-click checks so holding a single blank RFID chip (whose slot becomes free) or stacking onto a matching written chip succeeds in a full inventory, and holding no blank chip reports the missing-RFID message rather than inventory-full.
  - Suppress JEI clickable progress areas and tooltips in `BlastFurnaceContainerHandler`, `DistillationUnitContainerHandler`, and `DimensionalLaserContainerHandler` whenever the multiblock structure is invalid.
  - Update `ToolingStationScreen.lightArrow` to reflect a Multitool seated in slot 2 (matching the arrow graphic connecting slot 2 to bit slots 3 through 6) rather than gating on tank 0 fuel.
  - Replace the direct `VEClientSide.stopLaserSounds(...)` reference in common `VETileEntity.setRemoved()` and `DimensionalLaserBlock.destroy()` with a client-registered callback hook (keeping client classes strictly out of common code per `AGENTS.md`), and register `VEClientSideListener.onPlaySound` at `EventPriority.LOWEST` so mod-replaced laser sounds remain tracked.
  - Repair the vacuous gametests (`ProcessorTests.pumpNetherFlowingReloadLitAndDefault` on all branches, and `StorageTests.nestedTransactionAbort` on `26.3-dev`) and add gametests covering every behavioral fix above.

## Capabilities

### New Capabilities
(None.)

### Modified Capabilities
- `machines/processing-and-generation`: Require full final-tick FE generation and `!allowOverflow` pause on `GeneratorProcessor`, final-tick fuel gating and non-thrashing `LIT` on `GasFiredFurnaceProcessor`, preserved mid-craft reload progress in `BasicProcessor`, persisted exhausted cursor / unloaded-chunk safety / fluid-type check in `PumpTileProcessor`, and full first cycle plus bucket refresh in `AirCompressorProcessor`.
- `machines/dimensional-laser`: Require `DimensionalLaserRecipeProcessor` to refresh bucket slots on tank fill, `FluidScanner` to check for blank RFID chips before inventory-full rejection and allow single-chip slot reuse, and client laser sound tracking/cleanup to run at `LOWEST` priority without common code directly referencing client-only classes.
- `machines/recipe-inputs`: Require thread-safe publication of lazy `VERecipe` ingredient/result collections and dirty-aware potential recipe recomputation during same-tick item and fluid insertions.
- `machines/sawmill`: Require `SAWMILL_FLUID_AMOUNT = 0` to omit fluid output cleanly during recipe sync and generic log sawing.
- `machines/storage-and-transfer`: Require `MultiFluidSlotWrapper.isValid()` to reject disabled tank sides consistently with `insert()`.
- `items/tools-and-loot`: Require `AmmoniumNitrateBucket` to handle MC 26.3 client sapling prediction, unbiased decorator rolls, canceled grow events, single-shrink non-sapling use, and used-hand bucket return; require Solarium tools to honor `UNBREAKABLE` and Unbreaking before consuming sheath hits.
- `items/multitool`: Require Tooling Station unmounting to preserve `BitItem` data components.
- `fluids/hazards`: Require fuming nitric acids to preserve acid death messages for already-burning entities and handle `ACID_FIRE_DURATION = 20` without zero afterburn or 1-tick fire flicker.
- `blocks/crops-and-ores`: Require `VEWaterCrop` to reject upper-half waterlogging in both `canPlaceLiquid` and `placeLiquid`.
- `compat/jei`: Require JEI clickable progress areas and tooltips on Blast Furnace, Distillation Unit, and Dimensional Laser to hide when the multiblock structure is invalid.
- `machines/gui-and-networking`: Require `ToolingStationScreen`'s connection arrow highlight to match whether a Multitool is seated in slot 2.

## Impact

- **Save and Data Compatibility**: No NBT, data component, attachment, or registry ID schema changes. Existing worlds remain fully compatible; `PumpTileProcessor` starts persisting its exhausted `FLUID_PUMP` cursor using the existing `FluidPumpData` codec, and `BasicProcessor` preserves existing `COUNTER_LENGTH` attachments across reloads instead of resetting them.
- **Config Changes**: None. `Config.SAWMILL_FLUID_AMOUNT = 0` becomes safe without altering its allowed range.
- **Affected Code**: `recipe/VERecipe`, `recipe/SawmillRecipe`, `recipe/processor/*` (`BasicProcessor`, `GeneratorProcessor`, `GasFiredFurnaceProcessor`, `PumpTileProcessor`, `AirCompressorProcessor`, `DimensionalLaserRecipeProcessor`), `blocks/tiles/VETileEntity`, `blocks/tiles/inventory/VEItemStackHandler`, `util/MultiFluidSlotWrapper`, `util/ToolUtil`, `items/AmmoniumNitrateBucket`, `items/tools/FluidScanner`, `items/tools/VE*Item`, `blocks/containers/iolisteners/ToolingStationSlotWithIOListening`, `blocks/screens/ToolingStationScreen`, `blocks/blocks/crops/VEWaterCrop`, `fluids/flowingFluidBlocks/FumingAcidFlowingFluidBlock`, `compat/jei/containerHandler/*`, `events/VEClientSideListener`, `util/VEClientSide`, and `src/gametest/`.
- **Follow-Up Ports**: This change starts on `1.21.1-dev` and merges forward into `26.1-dev`, `26.2-dev`, and `26.3-dev`, applying each version's specific adjustments as it advances:
  - `26.1-dev` and `26.2-dev`: remove Solarium tool `damageItem` overrides so `UNBREAKABLE` and Unbreaking execute before `setDamage`; add MC 26.1+ client-side sapling bonemeal prediction in `AmmoniumNitrateBucket`; adapt `PumpTileProcessor` `getMinY()`.
  - `26.3-dev`: remove `FirstFloatZeroRandomSource` in `AmmoniumNitrateBucket` (MC 26.3 `TreeGrower` uses `WeightedList`); use NeoForge 26.3 Transfer API `Transaction` in `FluidScanner` and `MultiFluidSlotWrapper.isValid()`; fix `StorageTests.nestedTransactionAbort` to call `enableTankSides(unit)` and assert all three inserts succeed.
