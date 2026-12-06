# machines/dimensional-laser Specification

## Purpose

Defines the Dimensional Laser's `dimensional_lasing` recipes as datapacks and tools see them, starting
with how a loaded recipe is written back to its JSON form.

## Requirements

### Requirement: Dimensional lasing recipes encode to the JSON they were loaded from

Encoding a loaded `dimensional_lasing` recipe through its recipe codec SHALL succeed and SHALL produce a
`region_fluid` object (fluid, minimum, maximum) and a `climate` object whose `continentalness`,
`erosion`, `humidity`, and `temperature` ranges each carry that recipe's own minimum and maximum.
Decoding that output SHALL give a recipe with the same region fluid, amounts, and climate ranges.

#### Scenario: Shipped plains crude oil recipe

- **WHEN** the shipped `voluminousenergy:dimensional_lasing/crude_oil_plains` recipe is encoded to JSON
- **THEN** encoding does not throw
- **AND** `region_fluid` is `voluminousenergy:crude_oil` with minimum 48 and maximum 128
- **AND** `erosion` is -0.5 to 0.25, `humidity` is -0.3 to -0.15, and `temperature` is -0.15 to 0.05,
  not the continentalness range 0.25 to 0.4

#### Scenario: Every shipped recipe round-trips

- **WHEN** each shipped `dimensional_lasing` recipe is encoded and the result decoded again
- **THEN** the decoded recipe has the same region fluid, minimum and maximum amount, and all eight
  climate bounds as the loaded one

### Requirement: Shipped lasing recipes yield raw petroleum

Every shipped `dimensional_lasing` recipe SHALL have Crude Oil or Natural Gas as its region fluid; none
SHALL yield light fuel or another refined product. The recipes
`voluminousenergy:dimensional_lasing/natural_gas` and
`voluminousenergy:dimensional_lasing/natural_gas_hot_eroded_humid` SHALL yield
`voluminousenergy:natural_gas` with a deposit amount of 125 to 155 mB, under these climate ranges:

| Recipe | Continentalness | Erosion | Humidity | Temperature |
| --- | --- | --- | --- | --- |
| `natural_gas` | 0.665 to 0.75 | 0.268 to 0.415 | 0.035 to 5.5 | -0.3 to 0.2 |
| `natural_gas_hot_eroded_humid` | 0.1 to 0.35 | -0.2 to 0 | -0.3 to -0.2 | 0.8 to 0.85 |

#### Scenario: Recipe list on a fresh server

- **WHEN** a server starts with only the mod's own data and the `dimensional_lasing` recipes are listed
- **THEN** `dimensional_lasing/natural_gas` and `dimensional_lasing/natural_gas_hot_eroded_humid` are
  loaded with region fluid `voluminousenergy:natural_gas`, minimum 125 and maximum 155
- **AND** no loaded recipe has `voluminousenergy:light_fuel` as its region fluid
- **AND** no recipe with id `dimensional_lasing/light_fuel` or `dimensional_lasing/light_fuel_hot_eroded_humid` is loaded

#### Scenario: Lasing a matching chunk

- **WHEN** a player scans a chunk, not scanned before, whose sampled climate falls inside the
  `natural_gas` recipe's ranges, places the RFID chip in a built Dimensional Laser, and powers it
- **THEN** the laser's output tank fills with Natural Gas

#### Scenario: Chunk scanned before the update

- **WHEN** a world has a chunk that was scanned while the light fuel recipes were loaded, and a
  Dimensional Laser runs on that chunk's chip after the update
- **THEN** the laser keeps producing the fluid stored for that chunk at scan time (light fuel)

### Requirement: Dimensional Laser preserves cycle progress length and rejects invalid upgrade items
While extracting fluid, the Dimensional Laser SHALL keep a non-zero cycle length for its GUI progress bar, SHALL refresh its bucket input slot after filling tank 0 so waiting empty buckets fill automatically, and SHALL NOT softlock with a multi-billion-tick counter if its RFID chip is removed mid-cycle. Its upgrade slot (slot 3) SHALL accept only tagged machine upgrade items on every placed instance, including the first placed instance in a session.

#### Scenario: Removing an RFID chip mid-cycle
- **WHEN** a player removes the RFID chip from a running Dimensional Laser and later re-inserts a valid RFID chip
- **THEN** the progress bar resets cleanly and extraction resumes normally within one cycle

#### Scenario: Inserting a non-upgrade item into slot 3 of the first placed Dimensional Laser
- **WHEN** a player places the first Dimensional Laser of a session and attempts to place cobblestone into slot 3
- **THEN** slot 3 refuses the cobblestone

#### Scenario: Empty bucket waiting in a running Dimensional Laser
- **WHEN** a running Dimensional Laser holds an empty Bucket in its bucket input slot and extracts fluid until tank 0 reaches 1,000 mB
- **THEN** the Bucket fills with the extracted fluid without reopening the GUI

### Requirement: Fluid Scanner populates RFID chip and scanner fluid lists safely and handles full inventories cleanly
Scanning a chunk onto an RFID chip or onto the Fluid Scanner itself SHALL omit any deposit with `amount <= 0` so `FluidStack.EMPTY` is never stored in `CHUNK_FLUID_DATA` (preventing network-sync and NBT serialization crashes), SHALL write remaining discovered fluids into the data component so tooltips list them, SHALL check for a blank RFID chip before rejecting on inventory fullness so a player without a blank chip sees the missing-RFID message, and SHALL allow writing in a full inventory when consuming a single blank RFID chip frees its slot or when the written chip stacks onto an existing matching chip. Fallback chunk fluid amounts SHALL always be at least 1 mB, and multi-recipe climate queries SHALL execute without concurrent list corruption.

#### Scenario: Scanning a chunk onto an RFID chip
- **WHEN** a player shift-right-clicks with a Fluid Scanner while carrying an empty RFID chip and inspects the written chip
- **THEN** the chip tooltip displays the chunk's discovered fluid(s) and does not fail network sync

#### Scenario: Re-scanning a chunk containing a 0 mB deposit
- **WHEN** a player right-clicks (without sneaking) with a Fluid Scanner in a chunk whose saved deposit has `amount = 0`
- **THEN** the scanner omits the empty deposit from `CHUNK_FLUID_DATA` and syncs over the network without throwing `EncoderException`

#### Scenario: Scanning with a full inventory
- **WHEN** a player with no free inventory slots and a stack of 2 blank RFID chips (and no matching written chip stack) shift-right-clicks with a Fluid Scanner
- **THEN** only the inventory-full message is shown, not a missing-RFID message

#### Scenario: Scanning with a full inventory and a single blank chip
- **WHEN** a player with no free inventory slots holds a single blank RFID chip (count 1) and shift-right-clicks with a Fluid Scanner in a scanned chunk
- **THEN** the single blank chip is replaced in-place with the written RFID chip

#### Scenario: Scanning with a full inventory and no blank chips
- **WHEN** a player with no free inventory slots and no blank RFID chips shift-right-clicks with a Fluid Scanner in a scanned chunk
- **THEN** the missing-RFID message is shown instead of the inventory-full message

### Requirement: Dimensional Laser beam audio stops safely for all nearby clients without silencing unrelated lasers
Removing a Dimensional Laser (whether mined by any player, destroyed by an explosion, or replaced by command) SHALL NOT reference client-only classes from common code on a dedicated server, SHALL stop that laser's beam audio on all nearby clients (tracking the final played sound instance at `LOWEST` event priority so mod-wrapped sound instances are also stopped) without silencing beam sounds from other active Dimensional Lasers, and client-tracked laser sound references SHALL clear on level unload or disconnect. An idle Dimensional Laser within render distance SHALL NOT stop the activation sound of another activating Dimensional Laser.

#### Scenario: Two Dimensional Lasers in the same area
- **WHEN** one idle Dimensional Laser sits 10 blocks from a second Dimensional Laser that begins its activation sequence
- **THEN** the second laser's activation sound plays uninterrupted

#### Scenario: Dedicated server removes a Dimensional Laser
- **WHEN** a Dimensional Laser is removed on a dedicated server
- **THEN** common tile removal executes without loading client-only sound classes

### Requirement: Dimensional Laser beams render only within their view distance
A running Dimensional Laser's beam SHALL be drawn while the camera is within 256 blocks of the laser measured horizontally, as a vanilla beacon beam is, whatever the camera's height, and SHALL stop being drawn beyond that distance even while the laser's chunk stays loaded.

#### Scenario: Flying away from a running Dimensional Laser
- **WHEN** a player flies 300 blocks away from a running Dimensional Laser whose chunk stays loaded
- **THEN** its beam is no longer drawn

#### Scenario: Flying high above a running Dimensional Laser
- **WHEN** a player hovers 150 blocks straight above a running Dimensional Laser
- **THEN** its beam is still drawn
