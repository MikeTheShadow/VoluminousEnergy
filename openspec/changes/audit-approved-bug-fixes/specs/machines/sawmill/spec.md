## ADDED Requirements

### Requirement: Sawmill honors configured fluid output, log rate, and generic log sawing toggle
When sawing logs without a dedicated recipe, the Sawmill SHALL insert the fluid and amount configured by `SAWMILL_FLUID_LOCATION` and `SAWMILL_FLUID_AMOUNT`, require and consume `SAWMILL_LOG_CONSUMPTION_RATE` logs per craft, and refuse to run generic log sawing when `SAWMILL_ALLOW_NON_SAWMILL_RECIPE_LOGS_TO_BE_SAWED` is `false`.

#### Scenario: Custom Sawmill fluid output config
- **WHEN** `SAWMILL_FLUID_LOCATION` is set to `minecraft:water` and `SAWMILL_FLUID_AMOUNT` is 100, and the Sawmill saws two Oak Logs in sequence
- **THEN** both crafts succeed and produce 200 mB of Water without deadlocking

#### Scenario: Generic log sawing disabled in config
- **WHEN** `SAWMILL_ALLOW_NON_SAWMILL_RECIPE_LOGS_TO_BE_SAWED` is `false` and Oak Logs are placed in slot 0
- **THEN** the Sawmill stays idle and does not consume logs or void outputs

#### Scenario: Log consumption rate greater than 1
- **WHEN** `SAWMILL_LOG_CONSUMPTION_RATE` is 2 and 1 Oak Log is placed in slot 0
- **THEN** the Sawmill does not start until at least 2 Oak Logs are present, and consumes 2 logs per craft

### Requirement: Sawmill input validation and JEI display reject stripped logs and output-slot insertion
The Sawmill SHALL reject stripped logs in the generic log input slot and SHALL reject player or pipe insertion into its item output slots. When JEI is installed, the generic Sawmill log entry SHALL show only valid paired logs and planks and SHALL be omitted when generic log sawing is disabled.

#### Scenario: Stripped Oak Log offered to Sawmill
- **WHEN** a hopper tries to insert a Stripped Oak Log into the Sawmill input slot or an item into output slot 1
- **THEN** both insertions are refused

### Requirement: Sawmill matches logs by full id and explicit log recipes take precedence over generic sawing
Generic log sawing SHALL pair each log with the planks from the same namespace, so a log from another mod that shares a vanilla log's name does not replace the vanilla pairing. A log that has its own Sawmill recipe SHALL run that recipe instead of being refused because the generic log recipe also matches it.

#### Scenario: Datapack adds a Sawmill recipe for Oak Logs
- **WHEN** a datapack adds a `voluminousenergy:sawmilling` recipe for `minecraft:oak_log` and Oak Logs are placed in slot 0
- **THEN** the Sawmill runs the datapack recipe

#### Scenario: Another mod adds its own oak_log
- **WHEN** another mod registers `othermod:oak_log` and `othermod:oak_planks`, and `minecraft:oak_log` is sawed
- **THEN** the Sawmill produces `minecraft:oak_planks`
