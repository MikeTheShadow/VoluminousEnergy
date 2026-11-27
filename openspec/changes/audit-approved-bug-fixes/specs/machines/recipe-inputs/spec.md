## ADDED Requirements

### Requirement: Changing speed upgrades mid-craft never loops the counter negative
Inserting or removing a speed upgrade near the end of an active craft SHALL clamp remaining ticks to at least 1 so the counter completes cleanly instead of decrementing below zero forever.

#### Scenario: Inserting 4 Quartz Multipliers near completion of a Crusher craft
- **WHEN** a Crusher has 5 ticks remaining on a 200-tick craft and the player inserts 4 Quartz Multipliers
- **THEN** the craft completes on the next tick instead of entering a negative-counter energy drain loop

### Requirement: Input validation works on clients and after generator reload, and LIT state reflects active work
Machine slot placement checks SHALL accept valid recipe inputs on the client even before server ticking populates a cached recipe list, and Stirling/Primitive Stirling Generators SHALL accept valid fuel after a mid-burn chunk reload. Machines SHALL set `LIT = false` when out of power, when only insufficient partial inputs remain, or when their multiblock structure is invalid.

#### Scenario: Unpowered or incomplete-multiblock machine with valid inputs
- **WHEN** a player places valid inputs into an unpowered Crusher or an Industrial Blast Furnace missing its casing blocks
- **THEN** the machine remains `LIT = false` until powered and structurally valid

#### Scenario: Inserting fuel into a burning Stirling Generator after reload
- **WHEN** a Stirling Generator is reloaded while mid-burn and a player inserts Coal into slot 0
- **THEN** slot 0 accepts the Coal immediately

### Requirement: A recipe that names an item takes precedence over a tag recipe that also matches it
When a machine's inputs match both a recipe whose ingredient names the input item and a recipe that matches the item only through an item tag, the machine SHALL run the recipe that names the item instead of refusing both.

#### Scenario: Crushing Rice Grain
- **WHEN** a powered Crusher holds Rice Grain, which matches both the seeds crushing recipe (through `c:seeds`) and the Rice Grain crushing recipe
- **THEN** it runs the Rice Grain recipe and produces 2 Shredded Biomass per grain
