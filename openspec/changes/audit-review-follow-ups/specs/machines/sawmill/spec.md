## MODIFIED Requirements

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
