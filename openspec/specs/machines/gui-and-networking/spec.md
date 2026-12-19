# machines/gui-and-networking Specification

## Purpose
Defines how machine and tank screens render and stay in sync with the server, and how the server
validates the control packets those screens send.

## Requirements

### Requirement: Server-bound machine control packets validate block entity type, tank direction rules, and bounds
`BatteryBoxSendOutPowerPacket` SHALL modify `sendsOutPower` only when the player's open menu belongs to a Battery Box with energy storage. `DirectionButtonPacket` and `TankDirectionPacket` SHALL guard null menus and ignore direction integers outside `0..5` without mutating or corrupting the machine's capability map, and `TankDirectionPacket` SHALL ignore tanks configured with `ignoreDirection = true` so their capability entries are never duplicated.

#### Scenario: Crafted BatteryBoxSendOutPowerPacket sent while viewing a Tank
- **WHEN** a client sends `BatteryBoxSendOutPowerPayload(true)` while an Aluminum Tank menu is open
- **THEN** the server rejects the change, `sendsOutPower` remains `false`, and the tank ticks without crashing

#### Scenario: Crafted DirectionButtonPacket with direction 99
- **WHEN** a client sends a slot or tank direction packet with `direction = 99`
- **THEN** the server ignores the packet without throwing or detaching the slot from the machine's capability map

#### Scenario: Crafted TankDirectionPacket sent while viewing an Aluminum Tank
- **WHEN** a client sends `TankDirectionPacket(direction = 1, tankId = 0)` while an Aluminum Tank (`ignoreDirection = true`) menu is open
- **THEN** the server ignores the packet and the tank's `CapabilityMap` retains exactly one entry per face

### Requirement: Open-to-LAN multiplayer syncs combustible and oxidizer fluid data to remote clients
When an integrated server is opened to LAN, remote clients joining the world or receiving a datapack reload SHALL receive `ClientBoundFluidDataPacket` with the server's combustible and oxidizer fluid definitions.

#### Scenario: Remote player joins an Open-to-LAN world
- **WHEN** a second player joins a LAN-hosted world and views Combustion Generator recipes in JEI
- **THEN** the client receives all combustible and oxidizer fluid definitions from the host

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

### Requirement: Using a machine or tank opens the screen of that block
When a player uses a machine or tank block, the server SHALL open that block's menu and send the block's position to the client, so the screen shows the contents of the block that was used.

#### Scenario: Opening each machine and tank
- **WHEN** a player uses each Voluminous Energy machine and tank block in turn
- **THEN** each one opens its menu and the client receives the position of that block

#### Scenario: Two Crushers side by side
- **WHEN** two Crushers stand next to each other, only the left one holds Cobblestone, and a player opens the right one
- **THEN** the screen shows an empty input slot
