## ADDED Requirements

### Requirement: Pump operates across all dimensions, handles air placement, pumps only fluid source blocks, and preserves waterlogged blocks
The Pump SHALL compare absolute world Y against `minY` so it operates in the Nether, The End, and full-depth Overworld. Placing a Pump over air SHALL allow it to initialize once a source fluid appears below it. Every scan branch SHALL pump only fluid source blocks, SHALL NOT destroy waterlogged blocks (such as chests or stairs), SHALL restore its saved scan coordinates on reload, SHALL persist `SOUND_TICK` so audio plays, and SHALL set `LIT = false` when unpowered.

#### Scenario: Pump placed over lava in the Nether
- **WHEN** a powered Pump is placed directly above a Nether lava lake at Y = 32
- **THEN** it pumps lava source blocks into its internal tank instead of aborting on tick 1

#### Scenario: Pump scans across a waterlogged chest
- **WHEN** a powered water Pump scans over a waterlogged Chest containing items
- **THEN** the Chest and its contents are not destroyed

#### Scenario: Pump placed over air then fluid is poured beneath it
- **WHEN** a powered Pump is placed over air and 10 ticks later Water is placed directly beneath it
- **THEN** the Pump initializes on Water and begins pumping

### Requirement: Furnaces honor recipe cook times, reset progress on input swap, and protect output components
Both the Gas Fired Furnace and Electric Furnace SHALL use a smelting recipe's own cooking time, and twice the cooking time when they use a blasting recipe (200 ticks for vanilla ores, the same as a vanilla furnace), reset progress when the input recipe changes, and require matching item components before merging into the output slot. The Electric Furnace SHALL use `Config.ELECTRIC_FURNACE_MAX_POWER` and update its `LIT` blockstate.

#### Scenario: Electric Furnace smelts Raw Iron
- **WHEN** a powered Electric Furnace with an empty output slot smelts Raw Iron, which has a 100-tick blasting recipe
- **THEN** each Iron Ingot takes 200 ticks

#### Scenario: Electric Furnace output slot holds a renamed Iron Ingot
- **WHEN** an Electric Furnace smelts Raw Iron while slot 1 holds a renamed Iron Ingot
- **THEN** the furnace waits rather than consuming the Raw Iron and voiding the output

### Requirement: Gas Fired Furnace preserves the final 250 mB of combustible fuel
The Gas Fired Furnace SHALL read the fuel's energy-per-tick rating before draining 250 mB from its tank so the last 250 mB of a bucket always yields its full burn duration.

#### Scenario: Gas Fired Furnace burns the last 250 mB of Diesel
- **WHEN** a Gas Fired Furnace holds 250 mB of Diesel and smelts Raw Iron
- **THEN** draining the final 250 mB grants full burn ticks instead of 0 ticks

### Requirement: Stirling Generators respect allowOverflow, guard partial recipes, and play audio
The Stirling Generator (`allowOverflow = false`) SHALL pause fuel consumption and energy production when its internal energy buffer is full, while the Primitive Stirling Generator (`allowOverflow = true`) SHALL continue burning. A partial single-recipe match SHALL NOT throw a `NullPointerException`, and `SOUND_TICK` SHALL persist across ticks so generator audio plays.

#### Scenario: Stirling Generator reaches full energy buffer
- **WHEN** a Stirling Generator with Coal burning reaches 100% energy capacity
- **THEN** it pauses until space is available rather than voiding generated FE

#### Scenario: Primitive Stirling Generator reaches full energy buffer
- **WHEN** a Primitive Stirling Generator with Coal burning reaches 100% energy capacity
- **THEN** it keeps burning its fuel and the FE it makes beyond capacity is lost

### Requirement: Battery Box, Tooling Station, and Air Compressor transfer resources without voiding or thrashing
The Battery Box SHALL simulate item energy reception before extracting FE and SHALL NOT log every tick. The Tooling Station SHALL simulate Multitool tank filling before draining its tank and SHALL mark dirty and refresh buckets. The Air Compressor SHALL consume energy each working tick and decrement its counter by 1 per tick without clobbering cycle length or thrashing `LIT` when idle, and SHALL count cave air and void air beside it the same as ordinary air.

#### Scenario: Tooling Station holds Diesel while Multitool holds Gasoline
- **WHEN** a Multitool holding 500 mB of Gasoline is placed into a Tooling Station holding 4 000 mB of Diesel
- **THEN** 0 mB of Diesel is drained from the Tooling Station tank

#### Scenario: Air Compressor in a carved cave
- **WHEN** a powered Air Compressor sits in a cave with only cave air beside it
- **THEN** it produces Compressed Air at the same rate as with ordinary air beside it

### Requirement: Solar Panels respect skylight and thunderstorms, and Blast Furnace and Pump attachments persist cleanly
Solar Panels SHALL output 0 FE in dimensions without skylight and 20% power during thunderstorms. Blast Furnace temperature persistence SHALL preserve Kelvin, Celsius, and Fahrenheit without permuting fields, and Pump attachment defaults SHALL remain serializable.

#### Scenario: Solar Panel in The End and during Overworld thunderstorms
- **WHEN** a Solar Panel is placed under open sky in The End, and another sits in the Overworld during a thunderstorm
- **THEN** the End Solar Panel generates 0 FE/t and the Overworld Solar Panel generates 20% of its daytime peak
