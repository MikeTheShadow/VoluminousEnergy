## MODIFIED Requirements

### Requirement: Input validation works on clients and after generator reload, and final-tick execution and LIT state are accurate
Machine slot and tank placement checks SHALL accept valid recipe inputs on the client even before server ticking populates a cached recipe list, SHALL recompute potential recipes whenever the processor is marked dirty so same-tick insertions after consumption, extraction, or inserting a first ingredient never validate against a stale recipe list, and Stirling/Primitive Stirling Generators SHALL accept valid fuel after a mid-burn chunk reload. Shared recipe ingredient and result collections SHALL be populated before safe publication so concurrent integrated-server and client/JEI reads never observe empty or partially built lists. `BasicProcessor.tick()` SHALL enforce power consumption and multiblock validity on the final tick (`counter <= 1`) before completing a recipe, and machines SHALL set `LIT = false` when out of power, when only insufficient partial inputs remain, when output slots are full/stalled, or when their multiblock structure is invalid.

#### Scenario: Unpowered or incomplete-multiblock machine with valid inputs
- **WHEN** a player places valid inputs into an unpowered Crusher or an Industrial Blast Furnace missing its casing blocks
- **THEN** the machine remains `LIT = false` until powered and structurally valid

#### Scenario: Inserting fuel into a burning Stirling Generator after reload
- **WHEN** a Stirling Generator is reloaded while mid-burn and a player inserts Coal into slot 0
- **THEN** slot 0 accepts the Coal immediately

#### Scenario: Same-tick replacement after an input slot empties
- **WHEN** a Crusher finishes consuming its last input item (or a hopper extracts it) and another valid crushable item is offered in the same tick before the Crusher ticks again
- **THEN** the new item is accepted instead of being rejected against the previous recipe's cached list

#### Scenario: Same-tick incompatible second input in a multi-input machine
- **WHEN** an empty Fluid Mixer receives Hydrogen into input tank 0 and an incompatible fluid into input tank 1 on the same tick before the Fluid Mixer ticks again
- **THEN** the incompatible fluid is rejected instead of jamming the machine
