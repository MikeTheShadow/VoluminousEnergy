# machines/hydroponic-incubator Specification

## Purpose

Defines which plant items the Hydroponic Incubator duplicates and the main and chance outputs it
produces for each, using Ammonium Nitrate Solution without consuming the input plant.

## Requirements

### Requirement: Incubator duplicates mushrooms

The Hydroponic Incubator SHALL accept Brown Mushroom and Red Mushroom. Each cycle SHALL take 200
ticks, consume 250 mB of Ammonium Nitrate Solution, leave the input in place, and yield 9 of the
same mushroom with a 33% chance of 9 more, like the existing flower recipes.

#### Scenario: Incubating a Red Mushroom

- **WHEN** a powered Hydroponic Incubator has 1 Red Mushroom in its input slot and at least 250 mB
  of Ammonium Nitrate Solution in its tank
- **THEN** after 200 ticks the primary output holds 9 Red Mushroom, not Brown Mushroom, the tank has
  250 mB less, and the Red Mushroom is still in the input slot

### Requirement: Guaranteed secondary outputs always drop and unused output slots never deadlock completion
In recipes with chanced secondary outputs, any secondary output whose chance is 1.0 (or omitted, defaulting to 1.0) SHALL always be inserted on completion. Across all machines with variable-length item outputs (Hydroponic Incubator, Crusher, Centrifugal Separator, Electrolyzer), an occupied output slot that the current recipe does not produce into SHALL NOT block the recipe from completing.

#### Scenario: Incubating Torchflower produces guaranteed Torchflower Seeds
- **WHEN** a powered Hydroponic Incubator completes a cycle on a Torchflower with Ammonium Nitrate Solution
- **THEN** the secondary output slot receives 2 Torchflower Seeds on every cycle

#### Scenario: Crusher runs a single-output recipe with a leftover secondary item
- **WHEN** a Crusher holds a leftover secondary item in its second output slot and runs a recipe that only defines one primary output
- **THEN** the recipe completes at 100% and produces the primary output without stalling at 99%
