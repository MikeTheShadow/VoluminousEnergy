## MODIFIED Requirements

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
