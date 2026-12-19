## ADDED Requirements

### Requirement: Using a machine or tank opens the screen of that block
When a player uses a machine or tank block, the server SHALL open that block's menu and send the block's position to the client, so the screen shows the contents of the block that was used.

#### Scenario: Opening each machine and tank
- **WHEN** a player uses each Voluminous Energy machine and tank block in turn
- **THEN** each one opens its menu and the client receives the position of that block

#### Scenario: Two Crushers side by side
- **WHEN** two Crushers stand next to each other, only the left one holds Cobblestone, and a player opens the right one
- **THEN** the screen shows an empty input slot
