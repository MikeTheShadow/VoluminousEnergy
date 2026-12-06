## MODIFIED Requirements

### Requirement: Machine and tank GUIs render cleanly, sync IO controls, and format numbers in all locales
All 27 machine and tank screens SHALL render their background once per frame, hide IO button hitboxes when the IO panel is closed, sync `TankBoolButton` state from the tank on open, display the `ToolingStationScreen` bit-connection arrow highlight whenever a Multitool is seated in slot 2, draw `T0`/`T1`/`T2` labels in `DistillationUnitScreen` IO mode, close any open IO panel and suppress slot/tank IO labels alongside IO buttons and phantom tooltips over invalid-multiblock warning banners, and show fluid and energy amounts under 1,000 without a trailing `.0`.

#### Scenario: Clicking beside a machine GUI with IO menu closed
- **WHEN** a player clicks in the empty area left of a Crusher GUI while holding an item with the IO panel closed
- **THEN** no hidden IO button swallows the click or plays a button click sound

#### Scenario: Disabling an already-enabled tank side on first click
- **WHEN** a player opens a Distillation Unit whose tank 0 IO is enabled and clicks its TankBoolButton once
- **THEN** tank 0 IO disables on the first click

#### Scenario: Viewing a Tooling Station with a Multitool and an empty fuel tank
- **WHEN** a player opens a Tooling Station holding a Multitool in slot 2 and 0 mB in tank 0
- **THEN** the connection arrow between slot 2 and bit slots 3 through 6 is highlighted

#### Scenario: Tank holding 250 mB
- **WHEN** a player hovers over a tank holding 250 mB of Water
- **THEN** the tooltip shows `250 mB`, not `250.0 mB`
