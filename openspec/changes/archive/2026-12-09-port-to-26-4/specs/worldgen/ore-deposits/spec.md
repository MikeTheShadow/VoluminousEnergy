## MODIFIED Requirements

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
