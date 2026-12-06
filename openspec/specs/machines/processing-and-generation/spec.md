# machines/processing-and-generation Specification

## Purpose
Defines how processing and generating machines run: the Pump, furnaces and basic processors, the Gas
Fired Furnace, Stirling Generators, Battery Box, Tooling Station, Air Compressor, Solar Panels, and the
attachments that persist their state.

## Requirements

### Requirement: Pump operates across all dimensions, handles air placement, pumps only fluid source blocks, and preserves waterlogged blocks
The Pump SHALL compare absolute world Y against `minY` (using `< level.getMinBuildHeight()` on 1.21.1 and `< level.getMinY()` on 26.x so the bottom layer is scanned consistently) so it operates in the Nether, The End, and full-depth Overworld. Placing a Pump over air SHALL allow it to initialize once a `LiquidBlock` source fluid appears below it (without initializing on waterlogged blocks). Every scan branch SHALL pump only fluid source blocks, SHALL NOT destroy waterlogged blocks (such as chests or stairs), SHALL skip unloaded chunks rather than force-loading them, SHALL NOT remove world fluid source blocks when its internal tank holds a different fluid that cannot accept the pumped fluid, SHALL restore its saved scan coordinates on reload and persist its exhausted cursor once `minY` finishes, SHALL stop scanning immediately upon finishing `minY`, SHALL persist `SOUND_TICK` so audio plays, and SHALL set `LIT = false` when unpowered or exhausted.

#### Scenario: Pump placed over lava in the Nether
- **WHEN** a powered Pump is placed directly above a Nether lava lake at Y = 32
- **THEN** it pumps lava source blocks into its internal tank instead of aborting on tick 1

#### Scenario: Pump scans across a waterlogged chest
- **WHEN** a powered water Pump scans over a waterlogged Chest containing items
- **THEN** the Chest and its contents are not destroyed

#### Scenario: Pump placed over air then fluid is poured beneath it
- **WHEN** a powered Pump is placed over air and 10 ticks later Water is placed directly beneath it
- **THEN** the Pump initializes on Water and begins pumping

#### Scenario: Pump tank holds a mismatched fluid
- **WHEN** a powered Water Pump already holds 1,000 mB of Crude Oil in its tank and scans a Water source block
- **THEN** the Water source block remains in the world and is not voided

#### Scenario: Exhausted Pump reloads after reaching minY
- **WHEN** a Pump finishes scanning down to `minY` and its chunk unloads and reloads
- **THEN** the Pump remains exhausted and `LIT = false` instead of re-scanning from its last pumped block

### Requirement: Furnaces and basic processors honor recipe cook times, proportional speed upgrades, and output components
Both the Gas Fired Furnace and Electric Furnace SHALL use a smelting recipe's own cooking time, and twice the cooking time when they use a blasting recipe (200 ticks for vanilla ores without extra `+2` overshoot), reset progress when the input recipe changes, and require matching item components before merging into the output slot (matching `BasicParser` and `RNGBasicParser` output slots as well). All basic recipe processors SHALL preserve saved mid-craft progress across chunk and world reloads when the same recipe resumes. The Electric Furnace SHALL use `Config.ELECTRIC_FURNACE_MAX_POWER` and update its `LIT` blockstate. In `BasicProcessor.calculateCounter`, Quartz Multipliers SHALL scale any base process time proportionally (`0.775`, `0.55`, `0.325`, `0.025` for 1 to 4 multipliers, matching `155`, `110`, `65`, `5` ticks on 200-tick recipes), and both Quartz and Mysterious Multipliers SHALL clamp calculated process times to at least `1` tick so short-cycle machines (such as Air Compressor and Dimensional Laser) never receive zero or negative tick counts.

#### Scenario: Electric Furnace smelts Raw Iron
- **WHEN** a powered Electric Furnace with an empty output slot smelts Raw Iron, which has a 100-tick blasting recipe
- **THEN** each Iron Ingot takes 200 ticks

#### Scenario: Electric Furnace output slot holds a renamed Iron Ingot
- **WHEN** an Electric Furnace smelts Raw Iron while slot 1 holds a renamed Iron Ingot
- **THEN** the furnace waits rather than consuming the Raw Iron and voiding the output

#### Scenario: Quartz and Mythic Mysterious Multipliers in a 20-tick Air Compressor or Dimensional Laser
- **WHEN** 1 to 4 Quartz Multipliers or a Mythic Mysterious Multiplier (`0.005x`) are inserted into an Air Compressor or Dimensional Laser
- **THEN** the calculated cycle length is positive and at least 1 tick, never negative or zero, and extraction/compression does not livelock

#### Scenario: Crusher mid-craft survives a chunk reload
- **WHEN** a powered Crusher completes 150 ticks of a 200-tick craft and its chunk unloads and reloads with the same input
- **THEN** the Crusher resumes with 50 ticks remaining instead of resetting back to 200 ticks

### Requirement: Gas Fired Furnace preserves the final 250 mB of combustible fuel and requires valid 250 mB burns
The Gas Fired Furnace SHALL require at least 250 mB of a combustible fluid with `energyPerTick > 0` before draining 250 mB from its tank, SHALL read the fuel's energy-per-tick rating before draining so the last 250 mB of a bucket yields its full burn duration, SHALL clamp upgraded `fuelCounter` to at least 1 tick, SHALL require active or consumable fuel before completing the final tick of a craft (including 1-tick scaled recipes), and SHALL keep `LIT` consistent with whether fuel is actively burning without flipping `LIT` twice per tick when stalled on a full output slot.

#### Scenario: Gas Fired Furnace burns the last 250 mB of Diesel
- **WHEN** a Gas Fired Furnace holds 250 mB of Diesel and smelts Raw Iron
- **THEN** draining the final 250 mB grants full burn ticks instead of 0 ticks

#### Scenario: Gas Fired Furnace holds less than 250 mB of Diesel
- **WHEN** a Gas Fired Furnace holds 1 mB of Diesel in tank 0
- **THEN** it does not drain the 1 mB or grant a full 250 mB burn duration

#### Scenario: Gas Fired Furnace with an empty fuel tank and a 1-tick scaled recipe
- **WHEN** a Gas Fired Furnace has 0 mB of fuel, 0 remaining fuel ticks, 4 Quartz Multipliers, and a recipe whose scaled cook time is 1 tick
- **THEN** it does not smelt the input for free

#### Scenario: Gas Fired Furnace output full while fuel is burning
- **WHEN** a Gas Fired Furnace has remaining fuel ticks and its output slot is full at the final smelting tick
- **THEN** `LIT` remains `true` while fuel burns and does not oscillate between `true` and `false` every tick

### Requirement: Stirling Generators respect allowOverflow, guard partial recipes, and play audio
The Stirling Generator (`allowOverflow = false`) SHALL pause fuel consumption and energy production whenever its internal energy buffer cannot fit the tick's production, including on the final burn tick, while the Primitive Stirling Generator (`allowOverflow = true`) SHALL continue burning. Both generators SHALL produce energy on every tick of a fuel's burn including the final tick (`process_time` ticks total, clamping `process_time` to at least 1), so 1-tick fuel recipes produce positive FE. A partial single-recipe match SHALL NOT throw a `NullPointerException`, and `SOUND_TICK` SHALL persist across ticks so generator audio plays.

#### Scenario: Stirling Generator reaches full energy buffer
- **WHEN** a Stirling Generator with Coal burning reaches 100% energy capacity
- **THEN** it pauses until space is available rather than voiding generated FE

#### Scenario: Primitive Stirling Generator reaches full energy buffer
- **WHEN** a Primitive Stirling Generator with Coal burning reaches 100% energy capacity
- **THEN** it keeps burning its fuel and the FE it makes beyond capacity is lost

#### Scenario: Stirling Generator completes a full burn including the final tick
- **WHEN** a Stirling Generator burns a fuel recipe with `process_time` ticks and `energy_per_tick` FE/t into an empty buffer
- **THEN** total generated energy equals `process_time * energy_per_tick` FE, and a 1-tick recipe produces `energy_per_tick` FE

#### Scenario: Stirling Generator buffer fills on the final burn tick
- **WHEN** a Stirling Generator (`allowOverflow = false`) has 1 tick remaining on a burn and its buffer has no room for the tick's production
- **THEN** it holds the final burn tick until energy is extracted instead of discarding it

### Requirement: Battery Box, Tooling Station, and Air Compressor transfer resources without voiding or thrashing
The Battery Box SHALL simulate item energy reception before extracting FE and SHALL NOT log every tick. The Tooling Station SHALL simulate Multitool tank filling before draining its tank and SHALL mark dirty and refresh buckets. The Air Compressor SHALL wait a full cycle after placement before producing its first batch of Compressed Air, SHALL consume energy each working tick and decrement its counter by 1 per tick without clobbering cycle length or thrashing `LIT` when idle, SHALL count cave air and void air beside it the same as ordinary air, and SHALL refresh its bucket input slot after adding Compressed Air to its tank.

#### Scenario: Tooling Station holds Diesel while Multitool holds Gasoline
- **WHEN** a Multitool holding 500 mB of Gasoline is placed into a Tooling Station holding 4,000 mB of Diesel
- **THEN** 0 mB of Diesel is drained from the Tooling Station tank

#### Scenario: Air Compressor in a carved cave
- **WHEN** a powered Air Compressor sits in a cave with only cave air beside it
- **THEN** it produces Compressed Air at the same rate as with ordinary air beside it

#### Scenario: Newly placed Air Compressor waits a full cycle and fills a waiting bucket
- **WHEN** a powered Air Compressor is newly placed with an empty Bucket in its bucket input slot
- **THEN** it produces 0 mB on tick 1, completes its first batch after a full cycle, and fills the waiting Bucket once tank 0 reaches 1,000 mB

### Requirement: Solar Panels respect skylight and thunderstorms, and Blast Furnace and Pump attachments persist cleanly
Solar Panels SHALL output 0 FE in dimensions without skylight and 20% power during thunderstorms. Blast Furnace temperature persistence SHALL preserve Kelvin, Celsius, and Fahrenheit without permuting fields, and Pump attachment defaults SHALL remain serializable.

#### Scenario: Solar Panel in The End and during Overworld thunderstorms
- **WHEN** a Solar Panel is placed under open sky in The End, and another sits in the Overworld during a thunderstorm
- **THEN** the End Solar Panel generates 0 FE/t and the Overworld Solar Panel generates 20% of its daytime peak
