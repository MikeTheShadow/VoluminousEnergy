## ADDED Requirements

### Requirement: Swapping or taking out Multitools in a Tooling Station preserves bits without duplication or voiding
Swapping a Multitool in Tooling Station slot 2 with another Multitool on the cursor or via a hotbar number key SHALL save the outgoing Multitool's installed bits cleanly and load only the incoming Multitool's bits into slots 3 through 6. Taking a Multitool out of slot 2 SHALL leave its bits on it and empty slots 3 through 6.

#### Scenario: Cursor swap between a loaded Multitool and an empty Multitool
- **WHEN** Multitool A holding a Solarium Drill Bit sits in Tooling Station slot 2 and the player clicks slot 2 with empty Multitool B
- **THEN** Multitool A retains the single Solarium Drill Bit, Multitool B holds no bits, and slots 3 through 6 are empty

#### Scenario: Hotbar swap between two loaded Multitools
- **WHEN** Multitool A is in slot 2 and the player presses a hotbar key to swap it with Multitool B
- **THEN** Multitool A keeps A's bits and slots 3 through 6 show B's bits

#### Scenario: Taking a loaded Multitool out of the Tooling Station
- **WHEN** Multitool A holding a Solarium Drill Bit sits in Tooling Station slot 2 and the player picks it up with an empty cursor
- **THEN** Multitool A still holds the Solarium Drill Bit and slots 3 through 6 are empty

### Requirement: Multitool accepts only combustible fuel and never drains fuel on query or accrues negative energy
The Multitool's internal tank SHALL accept only combustible fluids. Querying mining speed SHALL NOT drain fluid or grant full bit speed on non-combustible fluids, refueling SHALL NOT drain non-combustible fluids that may already be present from an older save and SHALL clamp any legacy negative energy at 0 before adding fuel usages, and breaking zero-hardness blocks without fuel SHALL clamp stored energy at 0 instead of accumulating negative debt.

#### Scenario: Attempting to fill a Multitool with Water
- **WHEN** a player tries to fill a Multitool with Water
- **THEN** the Water is rejected and the Multitool remains empty

#### Scenario: Breaking tall grass with an empty Multitool before refueling
- **WHEN** a player breaks 20 grass blocks with an unfueled Multitool and then fills it with Diesel
- **THEN** the Multitool's stored energy starts at 0 (not -20) and does not void extra Diesel on its first block

### Requirement: Multitool model properties register thread-safely and refresh on tool changes
Multitool item model properties SHALL register on the main client setup queue, and the held Multitool's visual bit model SHALL update when switching Multitools or modifying bits even while looking at the same block type.

#### Scenario: Switching between two Multitools while looking at Stone
- **WHEN** a player looks at Stone with Multitool A (Iron Drill Bit) and switches to Multitool B (Solarium Drill Bit)
- **THEN** the held model updates to the Solarium Drill Bit immediately
