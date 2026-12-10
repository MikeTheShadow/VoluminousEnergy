# worldgen/ore-deposits Specification

## Purpose

Defines how ore deposits generate: a core of raw ore blocks wrapped in a shell of ore whose stone or
deepslate variant matches the rock it replaces, where they appear, and when they refuse to generate.

## Requirements

### Requirement: The Cinnabar deposit has a vanilla Cinnabar core

The Cinnabar deposit SHALL generate a core of vanilla Cinnabar surrounded by Cinnabar Ore. Its size,
rarity, height range, and biomes SHALL be those given in the ore deposit catalogue.

#### Scenario: Exploring a new world

- **WHEN** a player finds a Cinnabar deposit in a newly generated Overworld chunk
- **THEN** its core is Cinnabar blocks, its shell is Cinnabar Ore, and it has no Raw Cinnabar Blocks

### Requirement: Ore deposit catalogue

The mod SHALL generate one ore deposit type per ore below, in the listed dimension and with its
origin between the listed heights, attempting a placement in one chunk out of the listed number.
Each deposit's core SHALL be the listed raw block and its shell SHALL use the listed ores.

| Deposit  | Dimension | Origin height | One attempt per | Core                | Stone-variant ore           | Deepslate-variant ore  |
|----------|-----------|---------------|-----------------|---------------------|-----------------------------|------------------------|
| Bauxite  | Overworld | y 10 to 60    | 79 chunks       | Raw Bauxite Block   | Bauxite Ore                 | Deepslate Bauxite Ore  |
| Cinnabar | Overworld | y -64 to 320  | 67 chunks       | Cinnabar            | Cinnabar Ore                | Deepslate Cinnabar Ore |
| Copper   | Overworld | y -16 to 112  | 31 chunks       | Block of Raw Copper | Copper Ore                  | Deepslate Copper Ore   |
| Galena   | Overworld | y -48 to 12   | 97 chunks       | Raw Galena Block    | Galena Ore                  | Deepslate Galena Ore   |
| Gold     | Overworld | y -64 to -48  | 140 chunks      | Block of Raw Gold   | Gold Ore                    | Deepslate Gold Ore     |
| Iron     | Overworld | y -64 to 74   | 68 chunks       | Block of Raw Iron   | Iron Ore                    | Deepslate Iron Ore     |
| Rutile   | Overworld | y -64 to -48  | 159 chunks      | Raw Rutile Block    | Rutile Ore                  | Deepslate Rutile Ore   |
| Eighzo   | The End   | y 10 to 36    | 192 chunks      | Raw Eighzo Block    | Eighzo Ore (end stone only) | none                   |

#### Scenario: Galena deposit in the deepslate layer

- **WHEN** a Galena deposit generates with its origin at y -30
- **THEN** its core is Raw Galena Block and its shell is Deepslate Galena Ore wherever it replaced deepslate

#### Scenario: Eighzo deposit in the End

- **WHEN** an Eighzo deposit generates inside an End island
- **THEN** its core is Raw Eighzo Block and its shell is Eighzo Ore wherever it replaced end stone

### Requirement: Deposits have a raw core and an ore shell

A deposit SHALL occupy a blob of overlapping ellipsoids inside a box 16 blocks wide, 16 blocks long,
and 8 blocks tall whose bottom sits 4 blocks below the deposit's origin. Every position inside the
blob (the core) SHALL become the deposit's raw block. Positions outside the blob that share a face
with it form the shell. In the lower four layers of the box, every shell position SHALL receive ore
under the variant rule. In the upper four layers, each shell position SHALL receive ore with a
one-in-two chance, and only where the existing block is solid, so the top of a deposit is patchy.

#### Scenario: Mining into a deposit from below

- **WHEN** a player tunnels up into a Copper deposit surrounded by stone
- **THEN** they break through a continuous layer of Copper Ore before reaching Block of Raw Copper

#### Scenario: Patchy top

- **WHEN** a player uncovers the top of an Iron deposit surrounded by stone
- **THEN** roughly half of the blocks directly above the raw core are Iron Ore and the rest are the original stone

### Requirement: Shell ore variant follows the replaced block

Each shell position that receives ore SHALL choose the ore from the block being replaced, as vanilla
ores do: the stone-variant ore for blocks in `minecraft:stone_ore_replaceables` (stone, granite,
diorite, andesite), the deepslate-variant ore for blocks in `minecraft:deepslate_ore_replaceables`
(deepslate), and, for blocks in `minecraft:height_specific_ore_replaceables` (tuff), the
stone-variant ore at y 4 and above and the deepslate-variant ore below y 4. For Eighzo deposits, end
stone SHALL become Eighzo Ore. A shell position holding any other block (dirt, gravel, calcite,
sandstone, clay, and so on) SHALL keep that block. The choice SHALL be data-driven in the deposit's
feature JSON, as an ordered list of rule tests and ore states, so a datapack can change it.

#### Scenario: Deposit straddling the deepslate transition

- **WHEN** a Galena deposit generates at y 4, where stone gives way to deepslate partway down the deposit
- **THEN** shell positions that were stone become Galena Ore and those that were deepslate become Deepslate Galena Ore, with no stone Galena Ore touching deepslate

#### Scenario: Deposit beside a tuff blob

- **WHEN** a Rutile deposit's shell passes through tuff at y -55
- **THEN** those shell positions become Deepslate Rutile Ore

#### Scenario: Tuff above y 0

- **WHEN** a Copper deposit's shell passes through tuff at y 20
- **THEN** those shell positions become Copper Ore

#### Scenario: Tuff below the boundary

- **WHEN** a Copper deposit's shell passes through tuff at y 3
- **THEN** those shell positions become Deepslate Copper Ore

#### Scenario: Deposit through a dirt pocket

- **WHEN** an Iron deposit's shell passes through a dirt blob underground
- **THEN** the dirt positions stay dirt and the core behind them is still Block of Raw Iron

#### Scenario: Datapack override

- **WHEN** a datapack replaces `voluminousenergy:copper_deposit` with a rule list that maps `minecraft:granite` to Diamond Ore
- **THEN** new Copper deposits have Diamond Ore in their shell where they replaced granite

### Requirement: Deposits do not breach caves or fluids

A deposit SHALL NOT generate if any shell position in the lower four layers of its box is a
non-solid block (air, cave air, water, lava, plants) other than the raw block of another deposit, or
if any shell position in the upper four layers is a fluid block. Shell positions in the upper four
layers that are air SHALL be allowed and left as air.

#### Scenario: Deposit beside a cave

- **WHEN** a Gold deposit's lower shell would intersect the air of a cave
- **THEN** that deposit does not generate

#### Scenario: Deposit under an aquifer

- **WHEN** an Iron deposit's upper shell would touch water from an aquifer
- **THEN** that deposit does not generate

#### Scenario: Cave floor above a deposit

- **WHEN** an Iron deposit's upper shell meets the air of a cave lying above it
- **THEN** the deposit generates, and its raw core may be visible from inside the cave

### Requirement: Deposits stay buried under open sky

While the startup config option "Disallow surface ore deposits" is true (the default), a deposit
SHALL NOT generate if any of its core positions, or any shell position in the lower four layers of
its box, would be open to the sky from directly above, meaning no solid block would remain above it
in its column once the deposit is placed. Shell positions in the upper four layers MAY sit at the
surface. Exposure from the side or from below, and exposure to a cave covered by a solid ceiling,
SHALL NOT prevent generation. While the option is false, deposits SHALL generate without this
check.

#### Scenario: Surface cuts through the patchy top

- **WHEN** a Cinnabar deposit's upper shell layer lies at ground level in a plains biome, with grass and dirt covering its raw core
- **THEN** the deposit generates, and some Cinnabar Ore is visible in the ground surface

#### Scenario: Surface cuts into the core

- **WHEN** a Cinnabar deposit's raw core would sit at or above the ground surface in any column of its footprint
- **THEN** the deposit does not generate, and no Cinnabar from its core lies open to the sky

#### Scenario: Deposit exposed in a cliff face

- **WHEN** an Iron deposit generates inside a mountain so that a cliff face cuts its side, with rock still above every core position
- **THEN** the deposit generates and its core and lower shell are visible from the side

#### Scenario: Ravine opening onto a deposit

- **WHEN** a Copper deposit's core would be open to the sky through a ravine directly above it
- **THEN** the deposit does not generate

#### Scenario: Deep deposit unaffected

- **WHEN** a Galena deposit generates at y -40 with a cave above it covered by solid rock
- **THEN** the surface rule does not prevent it

#### Scenario: Option turned off

- **WHEN** "Disallow surface ore deposits" is false and a Copper deposit's core would break the surface
- **THEN** the deposit generates with its core exposed
