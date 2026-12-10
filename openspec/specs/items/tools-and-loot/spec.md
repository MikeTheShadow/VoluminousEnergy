# items/tools-and-loot Specification

## Purpose
Defines Voluminous Energy tools and loot: the animal fat loot modifier, the Solarium protective sheath,
tool tier harvest rules, and the Ammonium Nitrate Bucket.

## Requirements

### Requirement: Animal fat global loot modifier handles environmental deaths without crashing
When an animal covered by `AnimalFatLootModifier` dies without an attacking entity (such as fall damage, drowning, lava, fire, suffocation, entity cramming, or `/kill`), loot generation SHALL complete without throwing `NoSuchElementException`.

#### Scenario: Cow dies from fall damage
- **WHEN** a cow dies from fall damage with no attacking entity and the animal fat loot modifier rolls active
- **THEN** the server does not crash and loot drops cleanly with default 1.0x looting multiplier

### Requirement: Solarium protective sheath absorbs delta damage without self-repair exploits, shattering at 1 durability, or tooltip mutation
Each Solarium tool SHALL absorb only incremental durability damage from `SOLARIUM_DURABILITY_BONUS` before the tool breaks (so a tool at 1 remaining durability with active sheath hits does not shatter), SHALL NOT drain sheath hits on tools with `minecraft:unbreakable`, SHALL allow Unbreaking to reduce incoming durability loss before the sheath absorbs remaining damage, SHALL pass repairs (`damage < currentDamage`) straight through to durability, SHALL zero the sheath when exhausted instead of writing `damage - bonus`, and SHALL NOT mutate item data components during tooltip rendering.

#### Scenario: Damaged Solarium Pickaxe regenerates 1 sheath hit outdoors
- **WHEN** a Solarium Pickaxe at 500 damage regenerates 1 sheath point outdoors and mines two stone blocks
- **THEN** the first block consumes the 1 sheath point (staying at 500 damage) and the second block advances damage to 501 instead of repairing to 1

#### Scenario: Solarium Pickaxe at 1 remaining durability with active sheath
- **WHEN** a Solarium Pickaxe at `maxDamage - 1` damage regenerates sheath hits outdoors and mines a stone block
- **THEN** the sheath absorbs the durability hit and the pickaxe remains intact at `maxDamage - 1` damage

#### Scenario: Unbreakable Solarium Pickaxe mines blocks
- **WHEN** a Solarium Pickaxe with `minecraft:unbreakable` and active sheath hits mines stone blocks
- **THEN** neither durability nor `SOLARIUM_DURABILITY_BONUS` decreases

#### Scenario: Unbreaking III Solarium Pickaxe mines blocks with active sheath
- **WHEN** a Solarium Pickaxe with Unbreaking III and active sheath hits mines 100 stone blocks
- **THEN** Unbreaking prevents most hits from consuming sheath points so significantly fewer than 100 sheath hits are drained

### Requirement: Tool tiers enforce vanilla and Tungsten harvest restrictions and Ammonium Nitrate Bucket returns its bucket underwater and favors large trees
Carbon tools SHALL use `minecraft:incorrect_for_stone_tool`, Aluminum tools SHALL use `minecraft:incorrect_for_iron_tool`, and Tungsten tools SHALL have a generated `voluminousenergy:incorrect_for_tungsten_tool` tag preventing them from harvesting Netherite and higher tiers. Using an Ammonium Nitrate Bucket on a crop, plant, or underwater block SHALL consume at most one bucket, SHALL return the empty bucket (or retain the full bucket in Creative) to the hand used (supporting offhand use), and SHALL NOT fire a second bonemeal event with an empty stack. Right-clicking a grounded sapling on the client SHALL NOT fall through to fluid placement. Using an Ammonium Nitrate Bucket on a sapling SHALL grow at most one tree (never invoking `advanceTree` a second time on top of a grown trunk and respecting canceled `BlockGrowFeatureEvent`s): for Oak, Birch, and Mangrove saplings it SHALL prefer their vanilla large tree variants (`FANCY_OAK` or `FANCY_OAK_BEES_005` near flowers, `SUPER_BIRCH_BEES_0002`, and `TALL_MANGROVE`) and fall back to a single normal `advanceTree` call if space blocks the large variant; for other and modded saplings it SHALL invoke a single unbiased `advanceTree` call with `STAGE = 1` without injecting biased `0.0F` decorator rolls (such as forcing 100% Cherry beehives).

#### Scenario: Aluminum Pickaxe tries to harvest Obsidian
- **WHEN** a survival player mines Obsidian with an Aluminum Pickaxe
- **THEN** the Obsidian does not drop

#### Scenario: Using Ammonium Nitrate Bucket underwater in survival
- **WHEN** a survival player uses an Ammonium Nitrate Bucket on underwater sand to grow seagrass
- **THEN** the player receives an empty Bucket back in the used hand

#### Scenario: Using Ammonium Nitrate Bucket on an Oak or Birch sapling in open space
- **WHEN** a player uses an Ammonium Nitrate Bucket on an Oak Sapling or Birch Sapling with room above it
- **THEN** a single large Oak (`FANCY_OAK`) or tall Birch (`SUPER_BIRCH`) grows with an intact base log, no sapling left underneath the trunk, and no Ammonium Nitrate Solution fluid placed beside it

#### Scenario: Using Ammonium Nitrate Bucket from the offhand on a crop
- **WHEN** a survival player holds an Ammonium Nitrate Bucket in the offhand and right-clicks Wheat
- **THEN** the Wheat grows, one bucket is consumed, and an empty Bucket is returned to the offhand

### Requirement: Tools repair with their material

Each Voluminous Energy sword, pickaxe, axe, shovel, and hoe SHALL be repairable in an anvil with the
item of its material: Carbon Brick for Carbon tools, and the material's ingot for Aluminum,
Titanium, Tungsten, Tungsten Steel, Nighalite, Eighzo, and Solarium tools. The repair items SHALL
come from the item tag `voluminousenergy:repairs_<material>_tool`, which SHALL be non-replacing so a
datapack can add to it.

#### Scenario: Repairing a Titanium Pickaxe

- **WHEN** a player puts a Titanium Pickaxe with 500 damage in an anvil's first slot and a Titanium
  Ingot in its second
- **THEN** the anvil offers the pickaxe with less damage

#### Scenario: Repairing a Carbon Sword

- **WHEN** a player puts a damaged Carbon Sword and a Carbon Brick in an anvil
- **THEN** the anvil offers the repaired sword

#### Scenario: Another material's ingot

- **WHEN** a player puts a damaged Aluminum Pickaxe and a Titanium Ingot in an anvil
- **THEN** the anvil offers no result

#### Scenario: Datapack adds a repair item

- **WHEN** a datapack adds `minecraft:iron_ingot` to `voluminousenergy:repairs_aluminum_tool` and a
  player puts a damaged Aluminum Axe and an Iron Ingot in an anvil
- **THEN** the anvil offers the repaired axe, and an Aluminum Ingot still repairs it too
