## ADDED Requirements

### Requirement: Guaranteed secondary outputs always drop and unused output slots never deadlock completion
In recipes with chanced secondary outputs, any secondary output whose chance is 1.0 (or omitted, defaulting to 1.0) SHALL always be inserted on completion. Across all machines with variable-length item outputs (Hydroponic Incubator, Crusher, Centrifugal Separator, Electrolyzer), an occupied output slot that the current recipe does not produce into SHALL NOT block the recipe from completing.

#### Scenario: Incubating Torchflower produces guaranteed Torchflower Seeds
- **WHEN** a powered Hydroponic Incubator completes a cycle on a Torchflower with Ammonium Nitrate Solution
- **THEN** the secondary output slot receives 2 Torchflower Seeds on every cycle

#### Scenario: Crusher runs a single-output recipe with a leftover secondary item
- **WHEN** a Crusher holds a leftover secondary item in its second output slot and runs a recipe that only defines one primary output
- **THEN** the recipe completes at 100% and produces the primary output without stalling at 99%
