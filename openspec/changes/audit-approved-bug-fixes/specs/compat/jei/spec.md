## ADDED Requirements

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
