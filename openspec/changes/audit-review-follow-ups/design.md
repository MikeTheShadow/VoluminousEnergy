# Design

## Context

See `proposal.md` for the 14 review findings motivating this change on `26.3-dev`. All fixes extend existing processors, wrappers, items, blocks, screens, JEI handlers, and event subscribers; no new block entities, containers, data components, or attachments are introduced.

## Goals / Non-Goals

**Goals:**
- Close every behavioral bug, exploit, crash, and MC 26.3 API mismatch identified in the post-merge audit review.
- Keep common server-safe classes free of direct references to client-only classes.
- Repair both vacuous gametests and cover every new fix with automated gametests where feasible.

**Non-Goals:**
- Introducing new blocks, items, config options, or save schemas.
- Porting to `1.21.1-dev`, `26.1-dev`, or `26.2-dev` inside this change (tracked as follow-up ports in `proposal.md`).
- Refactoring unrelated screen layouts or moving machines to data-driven UI layouts.

## Decisions

### 1. Generator and Gas Fired Furnace final-tick accounting
- **`GeneratorProcessor`**: Call `if (!processRecipe(tile)) { return false; }` at the start of `completeRecipe(VETileEntity)` before clearing `production` and setting `LIT = false`, and remove the redundant `tickCounter(...)` call (because `BasicProcessor.tick()` already calls `tickCounter` after `completeRecipe` returns `true`). Clamp `veEnergyRecipe.getProcessTime()` with `Math.max(1, ...)` in `validateRecipe()`. This mirrors `CombustionGeneratorProcessor.completeRecipe` so full burn duration FE is generated, 1-tick fuels work, and `!allowOverflow` holds the final tick when the buffer is full.
- **`GasFiredFurnaceProcessor`**: Record `boolean fueledThisTick = fuelCounter > 0` before decrementing `fuelCounter` in `tick()`. Override `canCompleteFinalTick(VETileEntity)` (or guard inside `completeRecipe(VETileEntity)` before `createOutput`) to return `fueledThisTick || processRecipe(tile)`, so a tick already paid for by `fuelCounter` does not drain an extra 250 mB while an unfueled final tick (including 1-tick scaled recipes) must consume valid combustible fuel. Override `onFinalTickStalled(VETileEntity)` and guard `validateRecipe`'s `current == null` branch so `LIT` stays synchronized with `fuelCounter > 0` instead of oscillating `true`/`false` every tick while fuel is burning.
  - *Alternative considered*: Giving `GAS_FIRED_FURNACE` fake energy storage. Rejected because fuel is fluid-driven and `canCompleteFinalTick` already exists on `BasicProcessor` as the clean extension hook.

### 2. Reload progress preservation and dirty recipe caches
- **`BasicProcessor.updateCounter(VERecipe, VETileEntity)`**: Change the reset condition to `(selectedRecipe != null && selectedRecipe != recipe) || oldLength.counter() <= 0 || oldLength.length() <= 0`, always assigning `selectedRecipe = recipe`. When `selectedRecipe` is `null` on the first tick after chunk/world load and saved progress exists (`counter > 0`, `length > 0`), saved progress is preserved and rescaled cleanly without dividing by zero.
- **Stale `potentialRecipes` cache**: In `VEItemStackHandler.isValid()` and `MultiFluidSlotWrapper.acceptsFluid()`, recompute `VERecipe.getPotentialRecipes(tileEntity)` whenever `processor.isRecipeDirty() || recipes.isEmpty()`.
  - *Alternative considered*: Clearing `potentialRecipes` inside `markRecipeDirty()`. Recomputing on `isRecipeDirty() || recipes.isEmpty()` avoids mutating the processor's cached list from client or capability query calls while still eliminating both same-tick false rejections and multi-input jams.
- **`VERecipe` lazy collections**: Mark `ingredients`, `fluidIngredientList`, `results`, and `fluidOutputList` `volatile`, and build a fully populated local list before assigning the field once. This gives safe publication across the integrated server and client/JEI threads without adding locks to hot-path recipe checks.

### 3. Pump cursor persistence, chunk safety, and fluid compatibility
- **`PumpTileProcessor`**:
  - Run `if (!init && !start(tile, level))` before checking `tile.getBlockPos().getY() + lY < level.getMinY()` so a reloaded exhausted pump loads its saved `lY` first and exits immediately.
  - When `fluidPumpMethod` finishes `minY`, persist `FluidPumpData(lX, lY, lZ, pumpingFluid)` to `VEAttachments.FLUID_PUMP`, set `tile.setLit(false)`, and break out of the per-tick scan loop.
  - Guard `pumpAt` with `if (!level.isLoaded(checkPos)) { return false; }` so the 45×45 scan never synchronously force-loads unloaded chunks.
  - Check fluid compatibility before pumping (`tank.getFluidAmount() + 1000 <= DEFAULT_TANK_CAPACITY && (tank.isEmpty() || pumpingFluid.isSame(tank.getFluid().getFluid()))`) so a mismatched fluid in tank 0 never causes `addFluidToTank` to delete world source blocks.

### 4. Air Compressor startup cycle and bucket slot refresh
- **`AirCompressorProcessor`**: When `counterLength.counter() <= 0`, initialize the cycle with `BasicProcessor.updateCounter(20, tile)` and return instead of producing air immediately on tick 1. When `counter == 1`, add air to tank 0, call `tile.markFluidInputDirty()`, and start the next cycle via `BasicProcessor.updateCounter(20, tile)`.
- **`DimensionalLaserRecipeProcessor`**: Call `tile.markFluidInputDirty()` after filling tank 0 with extracted fluid so waiting empty buckets fill automatically.

### 5. Sawmill zero-fluid config
- **`SawmillRecipe.getOutputFluids()`**: When `Config.SAWMILL_FLUID_AMOUNT.get() <= 0` or the configured fluid resolves to `Fluids.EMPTY`, return `List.of()` instead of `List.of(FluidStack.EMPTY)`. `FluidSerializerHelper.toNetwork()` writes 0 fluid entries without invoking `FluidStack.STREAM_CODEC` on an empty stack, and `BasicParser` skips fluid tank checks cleanly even when tank 0 already contains another fluid.

### 6. MC 26.3 `AmmoniumNitrateBucket` and Solarium durability fixes
- **`AmmoniumNitrateBucket`**:
  - On client-side `applyFert`, return `true` for grounded saplings (`isGroundedSapling(blockstate)`) so `useOn` returns `InteractionResult.SUCCESS` instead of falling through to `BucketItem.use` and placing fluid (a deliberate adaptation to MC 26.3's `SaplingBlock.isValidBonemealTarget` returning `false` on clients).
  - Remove `FirstFloatZeroRandomSource` (unused by MC 26.3's `WeightedList`-based `TreeGrower`, where it leaked `0.0F` into decorator rolls such as Cherry beehives) and remove the fallback retry after `advanceTree` (which bypassed `BlockGrowFeatureEvent` cancellation). For Oak, Birch, and Mangrove, keep `preferredLargeTreeFeature` + `tryPlaceTreeFeature`, distinguishing canceled grow events from space failure so canceled events do not fall back to `advanceTree`. For other saplings, call `saplingBlock.advanceTree(level, pos, state, level.getRandom())` once with `STAGE = 1`.
  - Decouple bonemeal growth from stack consumption: apply growth on non-saplings up to twice without shrinking inside `applyFert`, then consume and return the bucket once in `useOn` via `ItemUtils.createFilledResult(held, player, new ItemStack(Items.BUCKET))` and `player.setItemInHand(context.getHand(), result)`. This fixes the double-shrink, empty-stack second `BonemealEvent`, offhand displacement, and canceled-event bucket duplication.
- **Solarium protective sheath (`ToolUtil` + `VEAxeItem`, `VEHoeItem`, `VEPickaxeItem`, `VEShovelItem`, `VESwordItem`)**:
  - In MC 26.3, `ItemStack.hurtAndBreak()` checks `isDamageableItem()` (which handles `DataComponents.UNBREAKABLE`) and applies `EnchantmentHelper.processDurabilityChange()` (Unbreaking) before calling `applyDamage()`, and `applyDamage()` checks `this.isBroken()` *after* `this.setDamageValue(newDamage)` calls `Item.setDamage()`. Removing the `damageItem` override on the 5 Solarium tool classes (and `ToolUtil.damageSolariumItem`) lets `UNBREAKABLE` and Unbreaking run first while `setDamage` -> `ToolUtil.absorbSolariumDamage()` still prevents shattering at 1 remaining durability.

### 7. Multitool unmount, `FluidScanner`, `FumingAcidFlowingFluidBlock`, and `VEWaterCrop`
- **`ToolingStationSlotWithIOListening.unmount()`**: Copy the stored `ItemStack` from `handler.getStack(slot)` with `copyWithCount(1)` instead of `new ItemStack(bitItem, 1)`, preserving custom names and data components.
- **`FluidScanner.useOn()`**: Locate the first blank `RFIDChip` slot (`data == null`) before rejecting for inventory fullness. If none is found, send `needs_empty_rfid`. Otherwise, open a root `Transaction`, extract 1 blank chip from `slot`, and call `inventory.insert(ItemResource.of(dataStack), 1, transaction)`. If inserted == 1, commit and report `write_success`; otherwise let the transaction abort and report `inventory_full`. This supports single-chip in-place replacement and stacking onto existing matching chips.
- **`FumingAcidFlowingFluidBlock`**: When `duration == 20`, use `targetTicks = 21` so exiting leaves 20 ticks (dealing 1 afterburn tick) and staying inside never hits 0/flickers; for other multiples of 20 (`> 20`), keep `duration - 1`. If an entity enters already burning with `current >= targetTicks` and `current % 20 == 0`, nudge `remainingFireTicks` to `current - 1` so `Entity.baseTick()` does not deal `onFire` damage and override the acid death message.
- **`VEWaterCrop`**: Override `placeLiquid()` alongside `canPlaceLiquid()` to return `false` for `DOUBLE_BLOCK_HALF != LOWER`, matching vanilla `SlabBlock`.

### 8. `MultiFluidSlotWrapper`, JEI handlers, `ToolingStationScreen`, and server-safe sound cleanup
- **`MultiFluidSlotWrapper.isValid()`**: Check `isSideEnabled(tanks.get(tank))` before delegating to `acceptsFluid(...)`.
- **JEI multiblock container handlers**: Expose `public boolean isStructureValid()` on `BlastFurnaceScreen`, `DistillationUnitScreen`, and `DimensionalLaserScreen`, and return `List.of()` in `BlastFurnaceContainerHandler`, `DistillationUnitContainerHandler`, and `DimensionalLaserContainerHandler` when `!containerScreen.isStructureValid()`.
- **`ToolingStationScreen`**: Set `lightArrow` to `tileEntity.getRecipeProcessor() instanceof ToolingStationProcessor && tileEntity.getInventory().getResource(2).getItem() instanceof Multitool`.
- **Client laser sound boundary**: Replace the direct `VEClientSide.stopLaserSounds(...)` call in `VETileEntity.setRemoved()` with a `Consumer<BlockPos>` callback registered from `VEClientSideListener` on client setup (`FMLClientSetupEvent` or client static init inside `VEClientSideListener`), and set `VEClientSideListener.onPlaySound` to `EventPriority.LOWEST`. Also move `DimensionalLaserBlock.destroy()` to the same callback so no common block or tile class imports `VEClientSide`.

## Risks / Trade-offs

- [Removing `damageItem` on Solarium tools relies on MC 26.3's `ItemStack.applyDamage` checking `isBroken()` after `setDamageValue`] → Verified in MC 26.3 sources and guarded by existing 1-durability `hurtAndBreak` gametests across all 5 Solarium tools plus new `UNBREAKABLE` and Unbreaking III gametests.
- [Removing `FirstFloatZeroRandomSource` means non-Oak/Birch/Mangrove modded saplings no longer get a float-biased secondary roll on 26.3] → `FirstFloatZeroRandomSource` already had zero effect on MC 26.3 `TreeGrower` (which uses `WeightedList` / `nextInt`) and was actively corrupting decorator rolls like Cherry beehives; removing it fixes a real bug with no loss of functionality on 26.3.
- [Checking `level.isLoaded(checkPos)` in `PumpTileProcessor` means a pump near a chunk border skips unloaded areas until those chunks load] → Prevents lag spikes and unintended chunk generation; once a player loads those chunks, pumps placed over them work normally.
