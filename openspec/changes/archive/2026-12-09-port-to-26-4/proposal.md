## Why

Minecraft 26.4 is released and NeoForge has a 26.4 beta (`26.4.0.0-beta`), but Voluminous Energy
only runs on 26.3. This is not a version bump: `26.3-dev` code compiled against 26.4 fails with 616
errors in 156 files. Vanilla merges source and flowing fluids into one `Fluid`, NeoForge removes
`FluidType`, which carries most of what the mod's fluids are, and GUI rendering, block sounds, and
client registration all change.

## What Changes

- The mod runs on Minecraft 26.4 with NeoForge 26.4.0.0-beta or later and Java 25, on a new
  `26.4-dev` branch cut from `26.3-dev`. The Minecraft range is `[26.4,26.5)` and dev builds are
  labelled `26.4-dev`. NeoGradle 7.1.39 and Gradle 9.2.1 stay, as in NeoForge's 26.4 template.
- **JEI integration is left out of the build.** JEI has published nothing for 26.4 and its `26.4`
  branch still targets a snapshot. `compat/jei` stays in the tree but is not compiled, so installing
  a JEI build on 26.4 shows no Voluminous Energy categories until a follow-up change turns it on.
- Gameplay stays as on 26.3 apart from the differences below, which the platform forces or vanilla
  brings.
- **BREAKING** (datapacks, other mods): each mod fluid has one id. The 23
  `voluminousenergy:flowing_<name>` fluids no longer exist.
- **BREAKING** (other mods): fluids no longer report a density or viscosity, because NeoForge no
  longer has either. Density still decides sinking and floating. The viscosity numbers had no effect
  in game and are removed.
- The seven gaseous fluids are tagged `c:lighter_than_air`, which replaces the "density of 0 or less"
  convention.
- The Blast Furnace reads heat-source temperatures from NeoForge's `neoforge:fluid_temperatures` data
  map. Lava stays at 1300 K and every mod fluid stays at 300 K. Another mod's fluid is hot only if the
  data map says so, and a datapack can now change any fluid's temperature.
- Ore deposit shells follow vanilla 26.4's new tuff rule: stone-variant ore at y 4 and above,
  deepslate-variant ore below (26.3 split at y 0).
- Petroleum cave tunnels take vanilla 26.4's new sine and cosine, so newly generated tunnels differ
  from 26.3's for the same seed by a block here and there.
- Vanilla changes that apply to the mod without any work: vanilla's rewritten ore feature places the
  mod's ore blobs, and the new `minecraft:ice_caves` biome is in `#minecraft:is_overworld`, so mod
  worldgen reaches it.

### Save compatibility and config

- Placed fluid blocks, tank and bucket contents, machine NBT, item components, and scanned chunk
  fluids keep their ids and formats.
- A world upgraded from 26.3 can hold scheduled ticks for `flowing_` fluids. They are dropped, so a
  fluid that was mid-flow at save time waits for a block update. No aliases or migrations are added.
- No config options are added, removed, or changed.

### Follow-ups, not in scope

- Re-enable JEI once a 26.4 build is published.
- Recipes or other support for 26.4's new content.
- Nothing needs porting back to older branches. Later `26.3-dev` changes merge forward into
  `26.4-dev`; changes under `compat/jei` will merge without being compiled until JEI is re-enabled.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `core/lifecycle-and-data`: adds that each mod fluid has a single id and that 26.3 worlds keep
  their fluids.
- `fluids/movement`: drops reported density and viscosity; adds the density table as movement
  behaviour and the lighter-than-air tag.
- `fluids/natural-gas`: registry ids and names no longer include a flowing fluid or a fluid type.
- `machines/blast-furnace`: a heat source's temperature comes from the data map.
- `worldgen/ore-deposits`: the tuff height boundary moves from y 0 to y 4.

`compat/jei` and the JEI requirements in other specs are unchanged. They describe behaviour that is
unavailable on this branch until the follow-up lands.

## Impact

- Build: `gradle.properties`, `build.gradle` (a switch that leaves out JEI).
- Fluids: every class in `fluids/`, `VEFluids`, `VEFluidType` (replaced), the client fluid models,
  overlays, and the gaseous renderer.
- Client: all machine screens and buttons, menu slots, screen and block entity renderer registration.
- Blocks: block sounds in about 70 classes.
- World: `FluidReservoirCells`, `VEFluidCaveFeature`, the seven overworld deposit JSON files.
- Tests: `src/gametest` and the autotest harness move to 26.3 to 26.4.
- Docs: `AGENTS.md`, `openspec/config.yaml`, `.serena/memories/`.
- Risk: NeoForge 26.4 is a first beta released today. Some APIs may change before it settles.
