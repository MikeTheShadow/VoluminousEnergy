## MODIFIED Requirements

### Requirement: Direction-local fluid capabilities validate the right tank and honor side switches
When a pipe fills a machine face that exposes an input tank, validation SHALL check that tank rather than indexing the face's tank list with a global tank number. Output tanks SHALL refuse pipe fills without crashing, invalid fluids SHALL be rejected by recipe input tanks, disabled tank sides SHALL refuse fills, generic drains, and validity queries (`isFluidValid` / `isValid`), and executed pipe transfers SHALL mark the block entity dirty and refresh bucket slots.

#### Scenario: Pipe fills the second input tank assigned to its own face
- **WHEN** a Fluid Mixer has its second input tank assigned to the East face alone and enabled, and a pipe offers a valid fluid from the East face
- **THEN** the fluid enters the second input tank without crashing

#### Scenario: Pipe fills a disabled input tank side
- **WHEN** a machine's input tank side is disabled and a pipe offers a valid fluid to that face
- **THEN** no fluid is accepted and validity queries for that tank return `false`

#### Scenario: Piped fluid into an idle tank persists across chunk unload
- **WHEN** a pipe pumps 1 000 mB of Crude Oil into an Aluminum Tank and the chunk unloads and reloads
- **THEN** the Aluminum Tank still holds 1 000 mB of Crude Oil

### Requirement: Side configuration persists cleanly on mined machines and item slots enforce slot roles
A mined machine placed next to pipes SHALL expose its saved side directions immediately without stale defaults. Bucket output slots and item output slots SHALL refuse pipe insertion and report invalid to `isItemValid` / `isValid` queries (and disabled slots SHALL likewise report invalid), bucket input slots SHALL refuse pipe extraction, energy storage and `VERelationalTank.readGuiProperties()` SHALL not overflow, crash on out-of-range directions, or lose defaults on partial NBT, bucketless fluids SHALL not void empty buckets, exact-cost remaining energy SHALL be usable, all 6 tank block loot tables SHALL copy `voluminousenergy:fluid_stack_data` so survival-mined tanks display stored fluid in tooltips (while ignoring empty fluid content components), and idle tiles (including full Solar Panels, unchipped Dimensional Lasers, and idle Battery Boxes) SHALL not broadcast full NBT every tick.

#### Scenario: Mined tank displays stored fluid tooltip
- **WHEN** a player breaks an Aluminum Tank holding 4 000 mB of Diesel in survival (`Block.getDrops`) and hovers over the dropped item
- **THEN** the dropped item retains `voluminousenergy:fluid_stack_data` and the tooltip displays Diesel and 4 000 mB

#### Scenario: Pipe tries to insert an item into a bucket output slot
- **WHEN** a hopper pushes cobblestone into a face configured for a machine's bucket output slot
- **THEN** the cobblestone is refused and `isItemValid` / `isValid` returns `false`

#### Scenario: Empty bucket placed in a tank holding a bucketless fluid
- **WHEN** a tank holds 1 000 mB of a fluid with no registered bucket item and an empty bucket is placed in its bucket input slot
- **THEN** neither the fluid nor the empty bucket is consumed
