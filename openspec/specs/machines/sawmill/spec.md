# machines/sawmill Specification

## Purpose

Defines what the Sawmill shows players about its recipes, starting with the fluid each sawing operation
produces.

## Requirements

### Requirement: JEI shows the fluid produced per operation

When JEI is installed, the Sawmill category SHALL print the mB of fluid one operation produces under the
fluid output tank: the recipe's own amount, or the "Fluid Amount" config value for logs sawn without a
recipe.

#### Scenario: Log without a recipe

- **WHEN** a player opens the generic log page of the Sawmill in JEI with default config
- **THEN** "mB:" is followed by 250 under the fluid output tank

#### Scenario: Bamboo

- **WHEN** a player opens the Sawmill bamboo page in JEI
- **THEN** "mB:" is followed by 25 under the fluid output tank

### Requirement: Sawmill honors configured fluid output, log rate, and generic log sawing toggle
When sawing logs without a dedicated recipe, the Sawmill SHALL insert the fluid and amount configured by `SAWMILL_FLUID_LOCATION` and `SAWMILL_FLUID_AMOUNT` (producing no fluid output when `SAWMILL_FLUID_AMOUNT` is 0, without encoding `FluidStack.EMPTY` during recipe sync or deadlocking when the output tank holds another fluid), require and consume `SAWMILL_LOG_CONSUMPTION_RATE` logs per craft, and refuse to run generic log sawing when `SAWMILL_ALLOW_NON_SAWMILL_RECIPE_LOGS_TO_BE_SAWED` is `false`.

#### Scenario: Custom Sawmill fluid output config
- **WHEN** `SAWMILL_FLUID_LOCATION` is set to `minecraft:water` and `SAWMILL_FLUID_AMOUNT` is 100, and the Sawmill saws two Oak Logs in sequence
- **THEN** both crafts succeed and produce 200 mB of Water without deadlocking

#### Scenario: Generic log sawing disabled in config
- **WHEN** `SAWMILL_ALLOW_NON_SAWMILL_RECIPE_LOGS_TO_BE_SAWED` is `false` and Oak Logs are placed in slot 0
- **THEN** the Sawmill stays idle and does not consume logs or void outputs

#### Scenario: Log consumption rate greater than 1
- **WHEN** `SAWMILL_LOG_CONSUMPTION_RATE` is 2 and 1 Oak Log is placed in slot 0
- **THEN** the Sawmill does not start until at least 2 Oak Logs are present, and consumes 2 logs per craft

#### Scenario: Sawmill fluid amount configured to zero
- **WHEN** `SAWMILL_FLUID_AMOUNT` is set to 0, the Sawmill's fluid output tank holds 100 mB of Water, and an Oak Log is sawed (or the generic Sawmill recipe is synced over the network)
- **THEN** recipe sync succeeds without `EncoderException` and the Oak Log saws into planks and sawdust without deadlocking on the Water in the tank

### Requirement: Sawmill saws stripped logs, refuses output-slot insertion, and JEI shows the logs it takes
Generic log sawing SHALL accept and saw a stripped log exactly as it does the log it was stripped from, producing that log's planks, sawdust, and fluid. The Sawmill SHALL reject player or pipe insertion into its item output slots of anything other than the planks and sawdust it produces. When JEI is installed, the generic Sawmill log entry SHALL show each log and stripped log it takes paired with its own planks and SHALL be omitted when generic log sawing is disabled.

#### Scenario: Stripped Birch Log in the Sawmill
- **WHEN** a hopper inserts a Stripped Birch Log into the Sawmill input slot and the Sawmill is powered
- **THEN** the Sawmill accepts it and saws it into Birch Planks and Sawdust, the same as a Birch Log

#### Scenario: Stray item offered to an output slot
- **WHEN** a hopper tries to insert Cobblestone into the Sawmill's plank output slot
- **THEN** the insertion is refused

### Requirement: Sawmill matches logs by full id, publishes its cache thread-safely, and lets explicit log recipes take precedence
Generic log sawing SHALL pair each log with the planks from the same namespace, so a log from another mod that shares a vanilla log's name does not replace the vanilla pairing. `SawmillParser.cache` SHALL be published atomically as an immutable `Map` via a `volatile` reference so concurrent access from the integrated server and client/JEI threads never races. `SawmillParser.canCompleteRecipe()` SHALL guard against a null plank lookup, and `canInsertItem()` SHALL dispatch on `recipe.isLogRecipe()` so disabling generic log sawing does not fall through to the placeholder recipe's output slots. A log that has its own Sawmill recipe SHALL run that recipe instead of being refused because the generic log recipe also matches it.

#### Scenario: Datapack adds a Sawmill recipe for Oak Logs
- **WHEN** a datapack adds a `voluminousenergy:sawmilling` recipe for `minecraft:oak_log` and Oak Logs are placed in slot 0
- **THEN** the Sawmill runs the datapack recipe

#### Scenario: Another mod adds its own oak_log
- **WHEN** another mod registers `othermod:oak_log` and `othermod:oak_planks`, and `minecraft:oak_log` is sawed
- **THEN** the Sawmill produces `minecraft:oak_planks`
