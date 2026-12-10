## Context

See proposal.md for why. The error count comes from a throwaway copy of `26.3-dev` built against
NeoForge 26.4.0.0-beta with `compat/jei` excluded: 616 errors in 156 files, with about 210 in
`blocks/screens`, 170 in `fluids`, and 140 from `SoundType` alone. javac stops reporting some errors
after earlier ones fail, so treat 616 as a floor. `src/gametest` was not compiled.

Platform changes the mod depends on:

- **Fluids (vanilla):** `Fluid` takes `Fluid.Properties`; one instance covers source and flowing,
  told apart by a `SOURCE` state property. `FALLING` is gone and derived as "not a source and amount
  8". `getSource()` and `getFlowing(amount)` return states. `isSame` is gone.
- **Fluids (NeoForge):** `FluidType`, its registry, `BaseFlowingFluid.Source`, `.Flowing`, and
  `.Properties` are removed. Behaviour moves to `IFluidExtension` on the fluid and to extra
  `Fluid.Properties` setters. Temperature is a data map. Density and viscosity have no replacement.
- **Client:** `RenderPipelines` constants become `GuiPipeline`s, `Renderable` takes only the
  graphics extractor, slots are widgets with a required `Slot.Section`, menu screens and block
  entity renderers are client registries, and `IClientFluidTypeExtensions` becomes
  `IClientFluidExtensions`.
- **Blocks:** `SoundType` is replaced by the `block_sound_set` datapack registry.
- **World:** `BiomeResolver` uses become `NoiseBiomeResolver`, and the surface and base height
  calls take different arguments.

## Goals / Non-Goals

**Goals:**
- The smallest behaviour difference from 26.3 that the platform allows.
- Prove fluid behaviour against recordings made on 26.3, since much of the fluid change compiles
  while behaving differently.

**Non-Goals:**
- Cleaning up the gaseous fluid flow algorithm, including its unreachable code beyond what preserving
  behaviour requires.
- Using new 26.4 APIs where the existing approach still works.
- Bumping NeoGradle or Gradle.

## Decisions

### 1. JEI is switched off by a Gradle property

`gradle.properties` gets `jei_enabled=false`. When it is false, `build.gradle` declares no JEI
dependencies and excludes `compat/jei/**` from the main source set. Nothing outside `compat/`
imports it, and JEI finds the plugin by annotation, so no other code changes. The optional `jei`
entry in `neoforge.mods.toml` stays. Re-enabling means setting a published `jei_version`, flipping
the property, and fixing what no longer compiles.

Alternatives: delete `compat/jei` (loses the code and causes modify/delete conflicts on every
forward merge); compile against the 26.3 API jar (ships a plugin built for another Minecraft that
could crash when a 26.4 JEI loads it); build JEI from its `26.4` branch (it targets
`26.4-snapshot-6` and has TODOs for its own NeoForge dependency).

### 2. `VEFlowingFluid` replaces `VEFluidType`

A new `fluids/VEFlowingFluid extends BaseFlowingFluid` takes over everything `VEFluidType` holds:
a `VEFluidTraits` record (the `VEFluidPhysics` preset, density, overlay colour, and textures) and the
`move`, `setItemMovement`, and `canDrownIn` overrides with their movement code. The tint and overlay
texture are not carried over, since no fluid ever set them. `VEFlowingGasFluid` extends
it instead of `BaseFlowingFluid`. Gaseous fluids are still identified by `VEFlowingGasFluid`.

Each fluid class keeps one factory for one registration. `FLOWING_*` fields, suppliers, factories,
and the `flowing_<name>` registrations go, as do `VE_FLUID_TYPES` and the unused
`fluid_type.voluminousenergy.*` lang keys (every one has an identical `fluid.voluminousenergy.*`
twin, so names do not change). Crude Oil keeps a subclass for its 20 tick delay.

Fluid type settings map as follows. Values stay what they are today.

| 26.3 `FluidType.Properties` | 26.4 |
|---|---|
| path types, `canDrown`, `canExtinguish`, `canHydrate`, `canPushEntity`, `supportsBoating`, `rarity` | same-named `Fluid.Properties` setters |
| `lightLevel` | `lightEmission` |
| `fallDistanceModifier` | `fallDistanceMultiplier` |
| `sound(BUCKET_EMPTY / FLUID_VAPORIZE)` | `Fluid.Properties.sound(...)` |
| `sound(BUCKET_FILL)` | `Fluid.Properties.soundEvent` |
| `canSwim(false)` | not added to `minecraft:swimmable` |
| `canConvertToSource(false)` | `BaseFlowingFluid` default |
| `motionScale(0)` | no setter; `canPushEntity(false)` already stops the push, confirmed by test |
| `density` | field on `VEFlowingFluid` |
| `temperature(300)` | dropped; 300 K is the data map default |
| `viscosity` | dropped |

Where `Fluid.Properties` defaults differ from the old `BaseFlowingFluid.Properties` defaults, such
as explosion resistance, the old value is set explicitly.

Alternative: keep `VEFluidType` as a plain data object that each fluid points to. Rejected: it would
keep a layer the platform removed, with every override forwarding to it.

### 3. Fluid comparisons keep their 26.3 meaning

On 26.3, `state.is(fluid)`, `getType() == fluid`, and `== Fluids.WATER` match one variant, source or
flowing. On 26.4 the same code matches both, and it still compiles. Every fluid identity comparison
in `src/main` is reviewed, and one that meant a single variant gains an explicit `isSource()` or
`!isSource()` test. `isSame` calls become `is`.

`VEFlowingGasFluid` is where this matters:

- The "source beside me" early return in `spread` asks a flowing instance to match a source
  neighbour, which cannot happen on 26.3. It is removed, because a literal port would make it start
  firing and change how a gaseous fluid spreads.
- The diagonal-below support search matches the flowing state only. It keeps that with `!isSource()`.
- The comparison against `this.defaultFluidState()` is removed. It compared with a flowing state no
  block can hold, after the same condition had excluded liquid blocks, so it never matched.
- The class's own `FALLING` property goes; `isFalling()` replaces it. Its `Source` and `Flowing`
  subclasses merge, and `getAmount` returns the flow width for a source and `LEVEL` otherwise.

Gaseous fluid flow is checked against recordings: before the port, a gametest on 26.3 places each flow width in
fixed rooms (open column, ceiling, offset ledges, source beside flow), runs a fixed number of ticks,
and writes every gaseous fluid block's level, source, and falling flags. The 26.4 gametest asserts the same
layout.

### 4. Temperature, density, and tags

`IndustrialBlastingRecipe` and `BlastFurnaceScreen` read
`NeoForgeDataMaps.FLUID_TEMPERATURES` through one helper that falls back to 300 K. The data map is
synced, so the screen needs no packet. NeoForge supplies lava's 1300 K, and the mod ships no data
map entries. The seven gaseous fluids go in a hand-written
`data/c/tags/fluid/lighter_than_air.json`. `c:gaseous` is unchanged.

### 5. Client registration and rendering

- `RegisterFluidModelsEvent` registers one `FluidModel.Unbaked` per `VEFlowingFluid`, reading
  textures and tint from the fluid, with `GaseousFluidRenderer` for `VEFlowingGasFluid`.
- `VEFluidClientExtension` implements `IClientFluidExtensions` and keeps only fog and overlay.
- `GaseousFluidRenderer` moves to 26.4's vertex output. Per-vertex colour is gone, so where it
  shades vertices it uses the brightness value.
- Menu screens and block entity renderers register in `client/VEClientRegistry`, from a client-only
  `RegisterEvent` subscriber, which fires for client registries after the common ones. This is used
  instead of `DeferredClientRegister`, which would have to be wired from the common mod constructor.
- Screens use `GuiPipeline.TEXTURED`, read mouse position and partial tick from the extractor, and
  buttons implement `extractContents`.
- `VESlot` passes a `Slot.Section` chosen from its slot type (item inputs `INPUT`, outputs `RESULT`,
  everything else `CONTAINER`), and player slots use `INVENTORY` and `HOTBAR`. The section only sets
  interaction and narration order.

### 6. Block sounds

`SoundType.METAL`, `STONE`, `SAND`, `GRAVEL`, and `BONE_BLOCK` become the same-named
`BlockSoundSets` keys. Gaseous fluid blocks' `SoundType.EMPTY` becomes `noSound()`, keeping the
`fluids/gases` requirement that a replaced gaseous fluid is silent.

### 7. Worldgen: preserve or adopt

Diffed between 26.3 and 26.4:

| Input | Change | Decision |
|---|---|---|
| `RandomSource` and implementations, `SimplexNoise`, `LakeFeature` | identical | oil lakes, geysers, cave tracing, deposits, deposit noise keep their output |
| `Mth.sin`, `Mth.cos` | round to a table entry and mirror negative angles; 26.3 truncated | adopt (maintainer decision): only petroleum cave tunnels use them in worldgen. Over 2000 sampled tunnels 66% are unchanged and 0.05% of blocks differ, so new chunks differ here and there, including where they meet chunks generated on 26.3 |
| `NormalNoise` | a nullability annotation | reservoir noise file unchanged |
| `PerlinNoise` | loop order in bulk fill, same values per position | nothing to do; the reservoir noise parity test confirms |
| `OreFeature` | rewritten | adopt: the mod uses vanilla's feature, so its ore blobs change as vanilla ores do |
| ore target rules for tuff | boundary y 0 to y 4 | adopt in the seven overworld deposit files, copying 26.4 `ore_iron`'s rule list |
| `Aquifer`, `RandomState`, `Climate`, `NoiseBasedChunkGenerator` | changed | reservoirs and deposit amounts keep reading vanilla's surface and climate, so they follow vanilla |

The tunnel and shell block list in `voluminousenergy:overworld_carver_replaceables` is unchanged.
New ice cave terrain blocks that are not in it are left in place, as any unlisted block is. The T3
survey checks sealing in ice caves, and a leak there is raised before any change to the list.

### 8. Verification

The `gametest` source set is ported with the main code. The autotest harness changes its version
pair from 26.2/26.3 to 26.3/26.4: T1 compares noise and random sources, T3 surveys worldgen, T4
builds a world on a `26.3-dev` worktree and opens it on 26.4, and T5 takes client screenshots. T4
and the gaseous fluid recordings in decision 3 need the 26.3 side captured first.

## Risks / Trade-offs

- [NeoForge `26.4.0.0-beta` changes under us] → Pin the exact build. A later beta that fixes a bug
  we hit is a version bump.
- [A fluid comparison changes meaning without a compile error] → The review in decision 3, plus the
  gaseous fluid recordings and the existing pump, water crop, scanner, and deposit gametests.
- [Movement differs because vanilla's fluid interaction changed around our overrides, especially
  the jump impulse the gaseous fluid movement undoes] → The existing movement gametests, extended where a
  requirement has none. Anything that cannot be kept is raised before it is worked around.
- [Screen layout, tooltips, or slot interaction regress; nothing automated sees them] → T5
  screenshots, then a human check of every machine screen.
- [Gaseous and liquid fluid rendering regress] → T5 screenshots and a human check.
- [The first NeoGradle build leaves a partial recompiled jar] → The spike built a complete one. If
  whole `net.minecraft` packages go missing, clear the recompile step and rebuild.
- [JEI code drifts uncompiled while switched off] → Accepted; the re-enable change fixes it.

## Migration Plan

Players update the mod jar alongside Minecraft 26.4. Datapacks and mods that name a `flowing_`
fluid switch to the plain id. Rollback is not supported, as for any Minecraft version upgrade.
