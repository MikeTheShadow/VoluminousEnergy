## ADDED Requirements

### Requirement: Oxidizer lookups initialize fluid data before burning and reject invalid entries
Looking up an oxidizer's multiplier or per-burn amount SHALL initialize the oxidizer cache if it has not yet been built, and reload SHALL clear previous raw entries so removed definitions do not persist. A Combustion Generator SHALL NOT start a burn when the resolved oxidizer amount, oxidizer multiplier, or fuel energy rating is 0 or negative.

#### Scenario: Combustion Generator runs immediately on singleplayer world load
- **WHEN** a singleplayer world loads with a Combustion Generator holding 1 000 mB Diesel and 1 000 mB Oxygen before JEI or any other oxidizer query runs
- **THEN** the generator burns 250 mB Diesel and 125 mB Oxygen and produces 320 FE/t instead of 0 FE/t

#### Scenario: Datapack reload removes a custom oxidizer
- **WHEN** a datapack entry for a custom oxidizer is removed and `/reload` runs
- **THEN** the removed oxidizer is no longer present in the rebuilt oxidizer cache

### Requirement: Combustion Generator accepts buckets while burning after reload and maintains valid burn length and lit state
After a chunk or world reload while a burn is active, the Combustion Generator SHALL still accept valid fuel and oxidizer buckets. The `Fixed Process Time` config option SHALL enforce a minimum of 1 tick so burns cannot run indefinitely, the block's `LIT` state SHALL reflect whether a burn is active, and the combustion recipe type SHALL return a valid toast icon.

#### Scenario: Inserting fuel bucket after reloading a burning Combustion Generator
- **WHEN** a burning Combustion Generator is unloaded and reloaded mid-burn and a player inserts a Diesel Bucket into the fuel bucket slot
- **THEN** the bucket is accepted into the slot immediately without waiting for the burn to finish

#### Scenario: Combustion Generator lights up while burning
- **WHEN** a Combustion Generator starts burning fuel and later runs out of fuel
- **THEN** its block state is `LIT = true` during the burn and `LIT = false` once the burn ends
