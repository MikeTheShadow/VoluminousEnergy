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

### Requirement: All 18 advancements load under Minecraft 1.21.1
All 18 advancement JSON files SHALL use `"icon": {"id": ...}` so the full Voluminous Energy advancement tree deserializes and loads cleanly on Minecraft 1.21.1 servers and clients.

#### Scenario: Loading advancements on a 1.21.1 server
- **WHEN** a server starts with Voluminous Energy loaded
- **THEN** all 18 `voluminousenergy:*` advancements load with zero JSON deserialization errors

### Requirement: Recipes, sound events, and saved data register and serialize accurately
`StirlingGeneratorRecipe` codec encoding SHALL write `energy_per_tick`, `VERNGExperienceRecipe` SHALL preserve `minExp` and `maxExp` across network sync, `ImplosionCompressorRecipe.getToastSymbol()` SHALL return the Implosion Compressor block, `VESounds` SHALL register all 9 sound events to `Registries.SOUND_EVENT`, and `ChunkFluids.factory()` SHALL pass `null` DFU type.

#### Scenario: Playing a mod sound via `/playsound`
- **WHEN** a player runs `/playsound voluminousenergy:general_machine_noise`
- **THEN** the sound event resolves from `BuiltInRegistries.SOUND_EVENT`

### Requirement: Stone Gears can be crafted from cobblestone and stone
Both Stone Gear crafting recipes SHALL match the NeoForge 1.21 `c:cobblestones` and `c:stones` item tags, so Stone Gears, and the Crusher, Electrolyzer, and Gas Fired Furnace that need them, can be crafted in survival.

#### Scenario: Crafting a Stone Gear from cobblestone
- **WHEN** a player lays out the Stone Gear recipe with Cobblestone in a crafting table
- **THEN** the crafting table offers a Stone Gear
