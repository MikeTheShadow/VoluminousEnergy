## ADDED Requirements

### Requirement: Voluminous Energy registers with JEI when JEI is installed

When a JEI build published for the running Minecraft version is installed, Voluminous Energy SHALL
register with it on the client: one recipe category for each of its recipe types, listing every
loaded recipe of that type, each machine block as a catalyst for the categories it processes, and
clickable progress areas on the machine screens. JEI SHALL start without errors naming Voluminous
Energy. Without JEI, the mod SHALL load and the machine screens SHALL show their own progress
tooltips.

#### Scenario: Looking up Crusher recipes on 26.4

- **WHEN** a player on Minecraft 26.4 with JEI 32.2.0.2 installed shows the uses of the Crusher block
- **THEN** JEI opens the Crushing category listing the mod's crushing recipes, with the Crusher as
  its catalyst

#### Scenario: Clicking a machine's progress arrow

- **WHEN** a player with JEI installed opens a Crusher and clicks its progress arrow
- **THEN** JEI opens the Crushing category

#### Scenario: Playing without JEI

- **WHEN** a player without JEI installed opens a Crusher and hovers over its progress arrow
- **THEN** the screen shows its own progress tooltip and no error is logged
