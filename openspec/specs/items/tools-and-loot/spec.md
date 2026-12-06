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
Each Solarium tool SHALL absorb only incremental durability damage from `SOLARIUM_DURABILITY_BONUS` before `ItemStack.hurtAndBreak` checks whether the tool breaks (so a tool at 1 remaining durability with active sheath hits does not shatter), SHALL pass repairs (`damage < currentDamage`) straight through to durability, SHALL zero the sheath when exhausted instead of writing `damage - bonus`, and SHALL NOT mutate item data components during tooltip rendering.

#### Scenario: Damaged Solarium Pickaxe regenerates 1 sheath hit outdoors
- **WHEN** a Solarium Pickaxe at 500 damage regenerates 1 sheath point outdoors and mines two stone blocks
- **THEN** the first block consumes the 1 sheath point (staying at 500 damage) and the second block advances damage to 501 instead of repairing to 1

#### Scenario: Solarium Pickaxe at 1 remaining durability with active sheath
- **WHEN** a Solarium Pickaxe at `maxDamage - 1` damage regenerates sheath hits outdoors and mines a stone block
- **THEN** the sheath absorbs the durability hit and the pickaxe remains intact at `maxDamage - 1` damage

### Requirement: Tool tiers enforce vanilla and Tungsten harvest restrictions and Ammonium Nitrate Bucket returns its bucket underwater and favors large trees
Carbon tools SHALL use `minecraft:incorrect_for_stone_tool`, Aluminum tools SHALL use `minecraft:incorrect_for_iron_tool`, and Tungsten tools SHALL have a generated `voluminousenergy:incorrect_for_tungsten_tool` tag preventing them from harvesting Netherite and higher tiers. Using an Ammonium Nitrate Bucket underwater SHALL return an empty bucket in survival (and preserve the item in creative). Using an Ammonium Nitrate Bucket on a sapling SHALL grow at most one tree (never invoking `advanceTree` a second time on top of a grown trunk): for Oak, Birch, and Mangrove saplings it SHALL prefer their vanilla large tree variants (`FANCY_OAK` or `FANCY_OAK_BEES_005` near flowers, `SUPER_BIRCH_BEES_0002`, and `TALL_MANGROVE`) and fall back to a single normal `advanceTree` call if space blocks the large variant; for other and modded saplings it SHALL pass a biased `RandomSource` favoring secondary/large variants into a single `advanceTree` call with `STAGE = 1` (without forcing 2x2 Spruce from `MEGA_SPRUCE` to `MEGA_PINE`, and without spawning 2x2 mega trees unless 2x2 saplings are placed), falling back to a single normal `advanceTree` call if unplaced.

#### Scenario: Aluminum Pickaxe tries to harvest Obsidian
- **WHEN** a survival player mines Obsidian with an Aluminum Pickaxe
- **THEN** the Obsidian does not drop

#### Scenario: Using Ammonium Nitrate Bucket underwater in survival
- **WHEN** a survival player uses an Ammonium Nitrate Bucket on underwater sand to grow seagrass
- **THEN** the player receives an empty Bucket back

#### Scenario: Using Ammonium Nitrate Bucket on an Oak or Birch sapling in open space
- **WHEN** a player uses an Ammonium Nitrate Bucket on an Oak Sapling or Birch Sapling with room above it
- **THEN** a single large Oak (`FANCY_OAK`) or tall Birch (`SUPER_BIRCH`) grows with an intact base log and no sapling left underneath the trunk
