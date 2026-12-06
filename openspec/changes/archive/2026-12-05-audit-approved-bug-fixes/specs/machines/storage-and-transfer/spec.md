## ADDED Requirements

### Requirement: Shift-clicking moves items between machine and player inventories safely
Shift-clicking a machine slot SHALL move items only into the player inventory, and shift-clicking a player slot SHALL move items only into the machine inventory. Shift-clicking an upgrade item from the player inventory SHALL target the upgrade slot only when the machine has one, and SHALL never index a negative slot or duplicate items.

#### Scenario: Shift-clicking top-left player slot in a tank with full inventory
- **WHEN** a player with a full inventory opens an Aluminum Tank and shift-clicks a single stackable item in the top-left main inventory slot
- **THEN** the stack does not duplicate and remains count 1

#### Scenario: Shift-clicking a Quartz Multiplier in a Battery Box
- **WHEN** a player opens a Battery Box (which has no upgrade slot) and shift-clicks a Quartz Multiplier from their inventory
- **THEN** the server and client do not crash and the Quartz Multiplier stays in the player inventory

### Requirement: Upgradeable machines expose their upgrade slot from the first placed instance
Every placed instance of an upgradeable machine, including the first placed in a session, SHALL expose its upgrade slot in the GUI and persist its valid upgrade slot index across world reloads.

#### Scenario: First placed Crusher in a fresh session
- **WHEN** a player places the first Crusher after starting the game, opens its GUI, inserts a Quartz Multiplier, reloads the world, and re-opens the GUI
- **THEN** the upgrade slot is present before and after reload and the Quartz Multiplier speeds up processing

### Requirement: Placed machines follow the current power usage config
A placed machine's energy use per tick and upgrade slot SHALL come from the current config and the machine's definition each time it loads, not from values saved with the machine, so a config change applies to machines already placed and a machine saved without its upgrade slot regains it. A generator SHALL keep its saved energy production across a reload so a burn in progress resumes.

#### Scenario: Doubling the Crusher's power usage in the config
- **WHEN** a Crusher is placed, the server stops, the Crusher power usage config value is doubled, and the server starts again
- **THEN** the placed Crusher draws the new, doubled FE/t

### Requirement: Direction-local fluid capabilities validate the right tank and honor side switches
When a pipe fills a machine face that exposes an input tank, validation SHALL check that tank rather than indexing the face's tank list with a global tank number. Output tanks SHALL refuse pipe fills without crashing, invalid fluids SHALL be rejected by recipe input tanks, disabled tank sides SHALL refuse fills and generic drains, and executed pipe transfers SHALL mark the block entity dirty and refresh bucket slots.

#### Scenario: Pipe fills the second input tank assigned to its own face
- **WHEN** a Fluid Mixer has its second input tank assigned to the East face alone and enabled, and a pipe offers a valid fluid from the East face
- **THEN** the fluid enters the second input tank without crashing

#### Scenario: Pipe fills a disabled input tank side
- **WHEN** a machine's input tank side is disabled and a pipe offers a valid fluid to that face
- **THEN** no fluid is accepted

#### Scenario: Piped fluid into an idle tank persists across chunk unload
- **WHEN** a pipe pumps 1 000 mB of Crude Oil into an Aluminum Tank and the chunk unloads and reloads
- **THEN** the Aluminum Tank still holds 1 000 mB of Crude Oil

### Requirement: Power-sending machines push energy to any NeoForge energy receiver at their own rate
Every generator and Battery Box configured to send out power SHALL push energy to adjacent blocks exposing NeoForge's block energy capability up to its own configured maximum transfer rate, rather than a hardcoded Primitive Stirling rate, and SHALL mark both tiles dirty after transfer.

#### Scenario: Combustion Generator powers a third-party energy cable
- **WHEN** a Combustion Generator storing 50 000 FE sits beside a non-Voluminous Energy cable that accepts 10 000 FE/t
- **THEN** the generator pushes up to 10 000 FE on that tick instead of 0 FE or 1 000 FE

### Requirement: Side configuration persists cleanly on mined machines and item slots enforce slot roles
A mined machine placed next to pipes SHALL expose its saved side directions immediately without stale defaults. Bucket output slots SHALL refuse pipe insertion, bucket input slots SHALL refuse pipe extraction, energy storage and `VERelationalTank.readGuiProperties()` SHALL not overflow, crash on out-of-range directions, or lose defaults on partial NBT, bucketless fluids SHALL not void empty buckets, exact-cost remaining energy SHALL be usable, all 6 tank block loot tables SHALL copy `voluminousenergy:fluid_stack_data` so survival-mined tanks display stored fluid in tooltips (while ignoring empty fluid content components), and idle tiles (including full Solar Panels, unchipped Dimensional Lasers, and idle Battery Boxes) SHALL not broadcast full NBT every tick.

#### Scenario: Mined tank displays stored fluid tooltip
- **WHEN** a player breaks an Aluminum Tank holding 4 000 mB of Diesel in survival (`Block.getDrops`) and hovers over the dropped item
- **THEN** the dropped item retains `voluminousenergy:fluid_stack_data` and the tooltip displays Diesel and 4 000 mB

#### Scenario: Pipe tries to insert an item into a bucket output slot
- **WHEN** a hopper pushes cobblestone into a face configured for a machine's bucket output slot
- **THEN** the cobblestone is refused

#### Scenario: Empty bucket placed in a tank holding a bucketless fluid
- **WHEN** a tank holds 1 000 mB of a fluid with no registered bucket item and an empty bucket is placed in its bucket input slot
- **THEN** neither the fluid nor the empty bucket is consumed

### Requirement: Power bar scales large energy buffers without overflow or division by zero
The GUI power bar SHALL scale stored energy accurately for buffers above 21 million FE, including the Dimensional Laser's default buffer, and SHALL render empty without crashing if a machine's maximum energy is configured to 0.

#### Scenario: Dimensional Laser above 10% charge
- **WHEN** a player opens a Dimensional Laser holding 100 000 000 FE out of 536 870 911 FE
- **THEN** the power bar renders smoothly at roughly 19% height without wrapping negative
