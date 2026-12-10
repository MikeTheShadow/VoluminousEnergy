## MODIFIED Requirements

### Requirement: A fluid is hot enough when it reaches the recipe's minimum heat

A heat-source fluid SHALL be hot enough for an `industrial_blasting` recipe when its temperature is
at or above that recipe's `minimum_heat_kelvin`. A fluid's temperature SHALL be the value in the
`neoforge:fluid_temperatures` data map, or 300 K when the data map has none. The Blast Furnace, its
screen, and the JEI page SHALL apply the same value.

#### Scenario: Fluid exactly at the threshold

- **WHEN** a datapack recipe has `minimum_heat_kelvin` 1300 and the heat tank holds lava (1300 K)
- **THEN** the Blast Furnace processes the recipe
- **AND** the recipe's JEI page lists lava as a heat-source fluid

#### Scenario: Fluid below the threshold

- **WHEN** the heat tank holds water (300 K) and the recipe needs 900 K
- **THEN** the Blast Furnace does not process the recipe

#### Scenario: Datapack heats a fluid

- **WHEN** a datapack gives `voluminousenergy:crude_oil` a temperature of 1000 in the
  `neoforge:fluid_temperatures` data map and the heat tank holds Crude Oil
- **THEN** the Blast Furnace runs the 900 K steel recipe
