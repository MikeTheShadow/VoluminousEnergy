## ADDED Requirements

### Requirement: Animal fat global loot modifier handles environmental deaths without crashing
When an animal covered by `AnimalFatLootModifier` dies without an attacking entity (such as fall damage, drowning, lava, fire, suffocation, entity cramming, or `/kill`), loot generation SHALL complete without throwing `NoSuchElementException`.

#### Scenario: Cow dies from fall damage
- **WHEN** a cow dies from fall damage with no attacking entity and the animal fat loot modifier rolls active
- **THEN** the server does not crash and loot drops cleanly with default 1.0x looting multiplier

### Requirement: Solarium protective sheath absorbs delta damage without self-repair exploits or tooltip mutation
Each Solarium tool SHALL absorb only incremental durability damage (`damage - currentDamage`) from `SOLARIUM_DURABILITY_BONUS`, SHALL pass repairs (`damage < currentDamage`) straight through to durability, SHALL zero the sheath when exhausted instead of writing `damage - bonus`, and SHALL NOT mutate item data components during tooltip rendering.

#### Scenario: Damaged Solarium Pickaxe regenerates 1 sheath hit outdoors
- **WHEN** a Solarium Pickaxe at 500 damage regenerates 1 sheath point outdoors and mines two stone blocks
- **THEN** the first block consumes the 1 sheath point (staying at 500 damage) and the second block advances damage to 501 instead of repairing to 1

### Requirement: Tool tiers enforce vanilla and Tungsten harvest restrictions and Ammonium Nitrate Bucket returns its bucket underwater
Carbon tools SHALL use `minecraft:incorrect_for_stone_tool`, Aluminum tools SHALL use `minecraft:incorrect_for_iron_tool`, and Tungsten tools SHALL have a generated `voluminousenergy:incorrect_for_tungsten_tool` tag preventing them from harvesting Netherite and higher tiers. Using an Ammonium Nitrate Bucket underwater SHALL return an empty bucket in survival (and preserve the item in creative), and sapling fertilization SHALL apply the updated `STAGE = 1` state.

#### Scenario: Aluminum Pickaxe tries to harvest Obsidian
- **WHEN** a survival player mines Obsidian with an Aluminum Pickaxe
- **THEN** the Obsidian does not drop

#### Scenario: Using Ammonium Nitrate Bucket underwater in survival
- **WHEN** a survival player uses an Ammonium Nitrate Bucket on underwater sand to grow seagrass
- **THEN** the player receives an empty Bucket back
