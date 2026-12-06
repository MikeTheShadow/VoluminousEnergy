## ADDED Requirements

### Requirement: JEI clickable progress areas hide over invalid-multiblock banners
When JEI is installed, the Blast Furnace, Distillation Unit, and Dimensional Laser container handlers SHALL return no clickable progress areas or progress tooltips while the multiblock structure is invalid, matching the screens' own invalid-multiblock warning banner behavior.

#### Scenario: Hovering the progress area on an incomplete Blast Furnace with JEI installed
- **WHEN** a player opens an Industrial Blast Furnace missing casing blocks while JEI is installed and hovers over the warning banner where the progress arrow normally sits
- **THEN** no JEI `"Show Recipes"` or progress tooltip appears and clicking does not open JEI
