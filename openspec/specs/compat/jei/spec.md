# compat/jei Specification

## Purpose
Defines what players see in JEI when it is installed: recipe transfer into machine input slots, the
ingredient alternatives each category lists, and how Sawmill entries link logs to their planks.

## Requirements

### Requirement: JEI recipe transfer targets only actual item input slots
When JEI is installed, the `+` recipe transfer handler SHALL map only item input slots for the Aqueoulizer (`slot 4, count 1`), Blast Furnace (`slot 2, count 2`), Sawmill (`slot 0, count 1`), and Primitive Blast Furnace (`slot 0, count 1`), never targeting bucket output slots or recipe output slots.

#### Scenario: Transferring an Aqueoulizer recipe via JEI
- **WHEN** a player clicks the JEI `+` button on an Aqueoulizer recipe while holding the required item
- **THEN** JEI places the item ingredient into item input slot 4 rather than bucket output slot 3

### Requirement: Aqueoulizer JEI category registers every item and fluid tag alternative
When JEI is installed, `AqueoulizingCategory` SHALL add all items in each item ingredient tag and all fluids in each fluid ingredient tag rather than only index 0, and SHALL not crash on empty tags.

#### Scenario: Looking up a modded sulfur dust in JEI
- **WHEN** another mod adds an item to `c:dusts/sulfur` and a player checks its JEI uses
- **THEN** the Aqueoulizer sulfuric acid recipe appears in JEI uses

### Requirement: Generic Sawmill JEI entries focus-link each log with its matching planks
When JEI is installed, `SawmillCategory` SHALL create a focus link between the log input slot and the primary plank output slot on generic log recipes so focusing a single log displays only its matching planks.

#### Scenario: Viewing Sawmill uses of Oak Log in JEI
- **WHEN** a player checks JEI uses for `minecraft:oak_log` in the Sawmill category
- **THEN** the generic log recipe shows `minecraft:oak_planks` in the output slot rather than cycling through every wood type

### Requirement: JEI clickable progress areas hide over invalid-multiblock banners
When JEI is installed, the Blast Furnace, Distillation Unit, and Dimensional Laser container handlers SHALL return no clickable progress areas or progress tooltips while the multiblock structure is invalid, matching the screens' own invalid-multiblock warning banner behavior.

#### Scenario: Hovering the progress area on an incomplete Blast Furnace with JEI installed
- **WHEN** a player opens an Industrial Blast Furnace missing casing blocks while JEI is installed and hovers over the warning banner where the progress arrow normally sits
- **THEN** no JEI `"Show Recipes"` or progress tooltip appears and clicking does not open JEI
