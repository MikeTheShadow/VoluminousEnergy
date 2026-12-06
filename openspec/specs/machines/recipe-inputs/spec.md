# machines/recipe-inputs Specification

## Purpose

Defines when a machine notices that the items in its input slots can run a recipe.

## Requirements

### Requirement: Machines recheck their recipe when a menu changes an input slot

A machine SHALL recheck whether its inputs can run a recipe whenever a player changes one of its input
slots through its menu, whether by placing a stack by hand or by shift-clicking from the player
inventory, including a shift-click that grows a stack already in the slot. A machine whose inputs
become enough for a recipe this way SHALL start it without any further inventory change.

#### Scenario: Shift-click completes a partial input stack

- **WHEN** an Electrolyzer's input slot holds 10 Bauxite Dust, fewer than its recipe needs, a player
  with its menu open holds 2 Bauxite Dust in their inventory, and shift-clicks them
- **THEN** the input slot holds 12 Bauxite Dust and the Electrolyzer starts the recipe

#### Scenario: A partial stack alone does not start the recipe

- **WHEN** an Electrolyzer's input slot holds 10 Bauxite Dust and nothing else changes
- **THEN** the Electrolyzer stays idle

### Requirement: Changing speed upgrades mid-craft never loops the counter negative or resets progress
Inserting or removing a speed upgrade near the end of an active craft in either `BasicProcessor.updateCounter` overload (recipe machines, Electric Furnace, Gas Fired Furnace, Air Compressor, Dimensional Laser) SHALL clamp remaining ticks to at least 1 so the counter completes cleanly instead of decrementing below zero forever or resetting back to full `newLength`.

#### Scenario: Inserting 4 Quartz Multipliers near completion of a Crusher craft
- **WHEN** a Crusher has 5 ticks remaining on a 200-tick craft and the player inserts 4 Quartz Multipliers
- **THEN** the craft completes on the next tick instead of entering a negative-counter energy drain loop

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

### Requirement: A recipe that names an item takes precedence over a tag recipe that also matches it
When a machine's inputs match both a recipe whose ingredient names the input item and a recipe that matches the item only through an item tag, the machine SHALL run the recipe that names the item instead of refusing both, and `VERecipe.namesItem()` SHALL handle recipes synced to remote multiplayer or Open-to-LAN clients without throwing `NullPointerException`.

#### Scenario: Crushing Rice Grain
- **WHEN** a powered Crusher holds Rice Grain, which matches both the seeds crushing recipe (through `c:seeds`) and the Rice Grain crushing recipe
- **THEN** it runs the Rice Grain recipe and produces 2 Shredded Biomass per grain

#### Scenario: Remote client clicks Rice Grain into a Crusher GUI
- **WHEN** a remote multiplayer or Open-to-LAN client places Rice Grain into a Crusher GUI after receiving synced recipes
- **THEN** client-side slot validation succeeds without throwing `NullPointerException`
