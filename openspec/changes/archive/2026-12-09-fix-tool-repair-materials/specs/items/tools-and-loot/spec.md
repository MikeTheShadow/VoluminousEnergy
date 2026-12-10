## ADDED Requirements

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
