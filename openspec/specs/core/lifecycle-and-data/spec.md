# core/lifecycle-and-data Specification

## Purpose
Defines mod-wide behaviour that is not tied to one block or item: startup, recipe and fluid caches,
advancements, registered recipes and sounds, saved data, and the base crafting recipes.

## Requirements

### Requirement: Mod startup directory creation and singleplayer recipe/fluid caches are crash-free and thread-safe
Creating the mod's config directory on a fresh install where the parent config directory does not yet exist SHALL succeed without infinite recursion. On singleplayer server start and datapack reload, `VERecipe` and fluid data caches SHALL initialize on the server lifecycle and swap atomically so client and integrated server threads never concurrently mutate shared `HashMap` instances.

#### Scenario: Launching on a fresh server directory without a config folder
- **WHEN** the game starts with no existing `config/` directory on disk
- **THEN** `config/voluminousenergy/` is created cleanly without `StackOverflowError`

### Requirement: All 18 advancements load cleanly
All 18 advancement JSON files SHALL use `"icon": {"id": ...}` so the full Voluminous Energy advancement tree deserializes and loads cleanly on servers and clients.

#### Scenario: Loading advancements on a server
- **WHEN** a server starts with Voluminous Energy loaded
- **THEN** all 18 `voluminousenergy:*` advancements load with zero JSON deserialization errors

### Requirement: Recipes, sound events, and saved data register and serialize accurately
`StirlingGeneratorRecipe` codec encoding SHALL write `energy_per_tick`, `VERNGExperienceRecipe` SHALL preserve `minExp` and `maxExp` across network sync, `ImplosionCompressorRecipe.getToastSymbol()` SHALL return the Implosion Compressor block, `VESounds` SHALL register all 9 sound events to `Registries.SOUND_EVENT`, and `ChunkFluids` SHALL persist cleanly via `SavedDataType`.

#### Scenario: Playing a mod sound via `/playsound`
- **WHEN** a player runs `/playsound voluminousenergy:general_machine_noise`
- **THEN** the sound event resolves from `BuiltInRegistries.SOUND_EVENT`

### Requirement: Stone Gears can be crafted from cobblestone and stone
Both Stone Gear crafting recipes SHALL match the `c:cobblestones` and `c:stones` item tags, so Stone Gears, and the Crusher, Electrolyzer, and Gas Fired Furnace that need them, can be crafted in survival.

#### Scenario: Crafting a Stone Gear from cobblestone
- **WHEN** a player lays out the Stone Gear recipe with Cobblestone in a crafting table
- **THEN** the crafting table offers a Stone Gear

### Requirement: Each mod fluid has a single id
Each Voluminous Energy fluid SHALL be registered once, as `voluminousenergy:<name>`, covering both its
source and flowing states. No `voluminousenergy:flowing_<name>` fluid SHALL be registered.

#### Scenario: Flowing crude oil
- **WHEN** a player looks at the fluid in a flowing, non-source Crude Oil block
- **THEN** the fluid is `voluminousenergy:crude_oil`

#### Scenario: A removed id
- **WHEN** a datapack tag requires `voluminousenergy:flowing_diesel`
- **THEN** the server log reports the unknown fluid

### Requirement: Fluids from a 26.3 world carry over
A world saved on 26.3 SHALL keep its mod fluids when opened on 26.4: placed fluid blocks with their
levels, machine and tank contents, buckets, and scanned chunk fluid amounts.

#### Scenario: Opening an upgraded world
- **WHEN** a world with a placed Crude Oil source, a tank holding 4000 mB of Diesel, and a Naphtha
  Bucket in a chest is saved on 26.3 and opened on 26.4
- **THEN** the source is still a Crude Oil source, the tank still holds 4000 mB of Diesel, and the
  chest still holds the Naphtha Bucket

### Requirement: One jar supports Minecraft 26.4 and 26.4.1
A single Voluminous Energy jar SHALL load and run on Minecraft 26.4 with NeoForge 26.4.0.6-beta or later, and on Minecraft 26.4.1. On an older NeoForge build the game SHALL report the required NeoForge version instead of loading Voluminous Energy.

#### Scenario: Dedicated server on Minecraft 26.4.1
- **WHEN** a dedicated server on Minecraft 26.4.1 with NeoForge 26.4.1.3-beta starts with the jar in `mods`
- **THEN** the server finishes starting and Voluminous Energy blocks, items, and machines are registered

#### Scenario: Minecraft 26.4 on the minimum NeoForge build
- **WHEN** a dedicated server on Minecraft 26.4 with NeoForge 26.4.0.6-beta starts with the same jar
- **THEN** the server finishes starting and Voluminous Energy blocks, items, and machines are registered

#### Scenario: NeoForge older than the minimum
- **WHEN** a player starts Minecraft 26.4 on NeoForge 26.4.0.5-beta with the jar in `mods`
- **THEN** the game reports that Voluminous Energy requires NeoForge 26.4.0.6-beta or later

#### Scenario: Bucket inserted into a machine on Minecraft 26.4.1
- **WHEN** a hopper or pipe offers an empty Bucket to a Distillation Unit's bucket slot on Minecraft 26.4.1
- **THEN** the slot accepts the Bucket and the server keeps running
