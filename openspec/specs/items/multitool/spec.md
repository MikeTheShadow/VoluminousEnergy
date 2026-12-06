# items/multitool Specification

## Purpose

Defines which bit a multitool selects for the block it targets or breaks, which in turn sets the
model the player sees in hand and the mining speed applied.

## Requirements

### Requirement: Trimmer bit is selected for shears-harvested plants

A multitool that holds a trimmer bit SHALL select the trimmer bit when the player targets or breaks
any block in the `voluminousenergy:mineable/trimmer` block tag. That tag SHALL include every vanilla
plant whose loot table yields the block itself only when broken with shears: leaves, cobweb, vines,
glow lichen, hanging roots, seagrass, tall seagrass, short grass, tall grass, fern, large fern, dead
bush, bush, short dry grass, tall dry grass, pale hanging moss, small dripleaf, nether sprouts,
twisting vines, and weeping vines.

#### Scenario: Targeting Tall Dry Grass shows the trimmer

- **WHEN** a player holds a multitool containing an iron trimmer bit and looks at Tall Dry Grass
  placed on sand
- **THEN** the held multitool renders with the iron trimmer bit model

#### Scenario: Other shears-harvested plants behave like leaves

- **WHEN** a player holding a multitool with a trimmer bit targets Short Dry Grass, Bush, Large
  Fern, Pale Hanging Moss, or Small Dripleaf
- **THEN** the held multitool renders with the trimmer bit model, as it does for oak leaves

#### Scenario: Multitool without a trimmer bit is unchanged

- **WHEN** a player holds a multitool containing only a drill bit and looks at Tall Dry Grass
- **THEN** the held multitool renders as it did before this change, with no trimmer model

### Requirement: Trimmer bit covers bush and ground foliage

The `voluminousenergy:mineable/trimmer` tag SHALL also include firefly bush and leaf litter, so a
multitool with a trimmer bit selects the trimmer for them. The tag SHALL NOT add flowers, saplings,
or moss blocks and carpets.

#### Scenario: Targeting Firefly Bush or Leaf Litter shows the trimmer

- **WHEN** a player holding a multitool with a trimmer bit looks at a Firefly Bush or at Leaf Litter
  placed on grass
- **THEN** the held multitool renders with the trimmer bit model

#### Scenario: Flowers and pale moss do not select the trimmer

- **WHEN** a player holding a multitool with only a trimmer bit looks at an Open Eyeblossom or at a
  Pale Moss Carpet
- **THEN** the held multitool does not render the trimmer bit model

### Requirement: Swapping or taking out Multitools in a Tooling Station preserves bits without duplication or voiding
Swapping a Multitool in Tooling Station slot 2 with another Multitool on the cursor or via a hotbar number key SHALL save the outgoing Multitool's installed bits cleanly (preserving each bit stack's custom name and data components) and load only the incoming Multitool's bits into slots 3 through 6. Taking a Multitool out of slot 2 SHALL leave its bits (with their data components intact) on it and empty slots 3 through 6.

#### Scenario: Cursor swap between a loaded Multitool and an empty Multitool
- **WHEN** Multitool A holding a Solarium Drill Bit sits in Tooling Station slot 2 and the player clicks slot 2 with empty Multitool B
- **THEN** Multitool A retains the single Solarium Drill Bit, Multitool B holds no bits, and slots 3 through 6 are empty

#### Scenario: Hotbar swap between two loaded Multitools
- **WHEN** Multitool A is in slot 2 and the player presses a hotbar key to swap it with Multitool B
- **THEN** Multitool A keeps A's bits and slots 3 through 6 show B's bits

#### Scenario: Taking a loaded Multitool out of the Tooling Station
- **WHEN** Multitool A holding a renamed Solarium Drill Bit sits in Tooling Station slot 2 and the player picks it up with an empty cursor
- **THEN** Multitool A still holds the renamed Solarium Drill Bit with its custom name intact and slots 3 through 6 are empty

### Requirement: Multitool accepts only combustible fuel and never drains fuel on query or accrues negative energy
The Multitool's internal tank SHALL accept only combustible fluids. Querying mining speed SHALL NOT drain fluid or grant full bit speed on non-combustible fluids, refueling SHALL NOT drain non-combustible fluids that may already be present from an older save and SHALL clamp any legacy negative energy at 0 before adding fuel usages, and breaking zero-hardness blocks without fuel SHALL clamp stored energy at 0 instead of accumulating negative debt.

#### Scenario: Attempting to fill a Multitool with Water
- **WHEN** a player tries to fill a Multitool with Water
- **THEN** the Water is rejected and the Multitool remains empty

#### Scenario: Breaking tall grass with an empty Multitool before refueling
- **WHEN** a player breaks 20 grass blocks with an unfueled Multitool and then fills it with Diesel
- **THEN** the Multitool's stored energy starts at 0 (not -20) and does not void extra Diesel on its first block

### Requirement: Multitool visual bit model refreshes on tool changes
The held Multitool's visual bit model SHALL select from its data-driven item model definition and update when switching Multitools or modifying bits even while looking at the same block type.

#### Scenario: Switching between two Multitools while looking at Stone
- **WHEN** a player looks at Stone with Multitool A (Iron Drill Bit) and switches to Multitool B (Solarium Drill Bit)
- **THEN** the held model updates to the Solarium Drill Bit immediately
