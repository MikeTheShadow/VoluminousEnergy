## ADDED Requirements

### Requirement: Dimensional Laser preserves cycle progress length and rejects invalid upgrade items
While extracting fluid, the Dimensional Laser SHALL keep a non-zero cycle length for its GUI progress bar and SHALL NOT softlock with a multi-billion-tick counter if its RFID chip is removed mid-cycle. Its upgrade slot (slot 3) SHALL accept only tagged machine upgrade items on every placed instance, including the first placed instance in a session.

#### Scenario: Removing an RFID chip mid-cycle
- **WHEN** a player removes the RFID chip from a running Dimensional Laser and later re-inserts a valid RFID chip
- **THEN** the progress bar resets cleanly and extraction resumes normally within one cycle

#### Scenario: Inserting a non-upgrade item into slot 3 of the first placed Dimensional Laser
- **WHEN** a player places the first Dimensional Laser of a session and attempts to place cobblestone into slot 3
- **THEN** slot 3 refuses the cobblestone

### Requirement: Fluid Scanner populates RFID chip fluid lists and handles full inventories cleanly
Scanning a chunk onto an RFID chip SHALL write the chunk's discovered fluids into the chip's data component so its tooltip lists them, and SHALL NOT emit a contradictory missing-RFID message when the player's inventory is full. Fallback chunk fluid amounts SHALL always be at least 1 mB, and multi-recipe climate queries SHALL execute without concurrent list corruption.

#### Scenario: Scanning a chunk onto an RFID chip
- **WHEN** a player shift-right-clicks with a Fluid Scanner while carrying an empty RFID chip and inspects the written chip
- **THEN** the chip tooltip displays the chunk's discovered fluid(s) and does not fail network sync

#### Scenario: Scanning with a full inventory
- **WHEN** a player with no free inventory slots shift-right-clicks with a Fluid Scanner
- **THEN** only the inventory-full message is shown, not a missing-RFID message

### Requirement: Dimensional Laser beam audio stops safely without silencing unrelated lasers
Breaking a Dimensional Laser SHALL NOT reference client-only classes on a dedicated server and SHALL NOT silence beam sounds from other active Dimensional Lasers. An idle Dimensional Laser within render distance SHALL NOT stop the activation sound of another activating Dimensional Laser.

#### Scenario: Two Dimensional Lasers in the same area
- **WHEN** one idle Dimensional Laser sits 10 blocks from a second Dimensional Laser that begins its activation sequence
- **THEN** the second laser's activation sound plays uninterrupted

### Requirement: Dimensional Laser beams render only within their view distance
A running Dimensional Laser's beam SHALL be drawn while the camera is within 256 blocks of the laser measured horizontally, as a vanilla beacon beam is, whatever the camera's height, and SHALL stop being drawn beyond that distance even while the laser's chunk stays loaded.

#### Scenario: Flying away from a running Dimensional Laser
- **WHEN** a player flies 300 blocks away from a running Dimensional Laser whose chunk stays loaded
- **THEN** its beam is no longer drawn

#### Scenario: Flying high above a running Dimensional Laser
- **WHEN** a player hovers 150 blocks straight above a running Dimensional Laser
- **THEN** its beam is still drawn
