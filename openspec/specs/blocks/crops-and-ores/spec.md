# blocks/crops-and-ores Specification

## Purpose
Defines how Voluminous Energy water crops interact with water, and what ores and other mod blocks
drop, show, and award when broken, including Fortune and Silk Touch handling.

## Requirements

### Requirement: Water crops never waterlog their dry upper half, ignore the WATERLOGGED property, or delete their water source
A placed or grown Rice Crop SHALL keep `WATERLOGGED = false` on its upper half (rejecting upper-half waterlogging in both `canPlaceLiquid` and `placeLiquid`) and SHALL derive its fluid state from its `WATERLOGGED` blockstate property so players cannot scoop infinite water buckets from the crop. Breaking either half of a Rice Crop SHALL leave a water source where the waterlogged lower half stood.

#### Scenario: Using an empty bucket on the upper half of a Rice Crop
- **WHEN** a player right-clicks the air-exposed upper half of a Rice Crop with an empty Bucket
- **THEN** no Water Bucket is produced

#### Scenario: Direct placeLiquid call on the upper half of a Rice Crop
- **WHEN** a structure or fluid handler calls `placeLiquid` with Water on the upper half of a Rice Crop
- **THEN** the call returns `false` and the upper half stays `WATERLOGGED = false`

#### Scenario: Breaking the upper half of a Rice Crop
- **WHEN** a player breaks the upper half of a mature Rice Crop planted in a water source
- **THEN** the crop drops and a water source remains where the lower half stood

### Requirement: Ores drop XP scaled by Fortune and none with Silk Touch
Saltpeter, Red Saltpeter, Bauxite, Cinnabar, Galena, Rutile, and Eighzo ores, including their deepslate variants, SHALL drop 1 to 5 XP multiplied by (1 + Fortune level) when mined without Silk Touch, and SHALL drop no XP when mined with Silk Touch or broken without experience drops.

#### Scenario: Mining Saltpeter Ore with Silk Touch
- **WHEN** a player mines Saltpeter Ore with a Silk Touch shovel
- **THEN** the ore block drops and 0 XP orbs spawn

#### Scenario: Mining Galena Ore with a Fortune II pickaxe
- **WHEN** a player mines Galena Ore with a Fortune II pickaxe
- **THEN** between 3 and 15 XP drops

### Requirement: Ore loot tables treat only Silk Touch as Silk Touch and only Fortune as Fortune
All 11 mod ore loot tables SHALL use Minecraft 1.21's plural `"enchantments"` predicate key for Silk Touch so Fortune, Efficiency, Unbreaking, and Mending pickaxes yield raw ore drops with Fortune bonuses instead of acting as Silk Touch. Galena, Deepslate Galena, Cinnabar, and Deepslate Cinnabar Ore SHALL give their Raw Sulfur bonus only to a Fortune tool that does not also have Silk Touch.

#### Scenario: Mining Bauxite Ore with a Fortune III pickaxe
- **WHEN** a player mines Bauxite Ore with a Fortune III pickaxe (without Silk Touch)
- **THEN** Raw Bauxite drops with Fortune bonus instead of the Bauxite Ore block

#### Scenario: Mining Galena Ore with an Efficiency V pickaxe
- **WHEN** a player mines Galena Ore with an Efficiency V pickaxe that has no Fortune
- **THEN** no Raw Sulfur drops

### Requirement: Craftable machine blocks, Pressure Ladder, Crude Oil, Galena Ore, and Tank models behave consistently
`carbon_shielded_aluminum_machine_frame` and `laser_pylon` (with pickaxe mineable tag) SHALL drop themselves when mined with the proper tool. Activating a Pressure Ladder SHALL play its on-sound. Flowing Crude Oil SHALL use the same 20-tick delay as its source fluid. `GALENA_ORE_BLOCK_LIGHT_LEVEL` SHALL cap at 15, and Nighalite and Netherite Tank block models SHALL reference existing particle textures.

#### Scenario: Breaking a placed Laser Pylon with a pickaxe
- **WHEN** a survival player mines a placed Laser Pylon with an appropriate pickaxe
- **THEN** it breaks at pickaxe speed and drops 1 Laser Pylon
