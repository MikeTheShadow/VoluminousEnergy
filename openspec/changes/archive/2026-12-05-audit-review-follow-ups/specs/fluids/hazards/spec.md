## MODIFIED Requirements

### Requirement: Fuming nitric acids ignite
White and Red Fuming Nitric Acid SHALL also set non-fire-immune entities in them on fire on the server for the `Acid Fire Duration` config value, in ticks (default 80), refreshing only once fire ticks have ticked down by at least 20 ticks (or keeping fire ticks off multiples of 20 without dropping to 0 on refresh, including when `Acid Fire Duration` is 20 or when an entity enters already burning at a higher fire tick count) so fire damage does not trigger every tick, flicker out on tick 19, lose afterburn at `Acid Fire Duration = 20`, or override acid damage and death messages on unresisted mobs. When `Acid Fire Duration` is 0 or less, fuming nitric acids SHALL NOT ignite entities or reset their fire-immunity grace ticks. Fire-immune entities SHALL NOT be ignited, and Sulfuric Acid SHALL NOT set entities on fire.

#### Scenario: Stepping into white fuming nitric acid
- **WHEN** a player without Fire Resistance steps into White Fuming Nitric Acid and straight back out with `Acid Fire Duration` at 80
- **THEN** they are on fire for about 4 seconds after leaving

#### Scenario: Standing in fuming acid preserves acid damage and death message
- **WHEN** a low-health mob without Fire Resistance stands in Red Fuming Nitric Acid until it dies (including if it entered already on fire)
- **THEN** `onFire` hits do not override the `voluminousenergy:acid` death message

#### Scenario: Fuming acid with Acid Fire Duration set to 20
- **WHEN** `Acid Fire Duration` is set to 20 and a mob without Fire Resistance steps into Red Fuming Nitric Acid and back out
- **THEN** the mob takes afterburn damage after leaving and does not flicker out of fire every 19 ticks while inside

#### Scenario: Fuming acid fire disabled by config
- **WHEN** `Acid Fire Duration` is set to 0 and a survival player stands in Red Fuming Nitric Acid
- **THEN** the player takes acid damage, is not ignited, and retains their fire-immunity grace ticks

#### Scenario: Fire-immune mob in fuming acid is not set on fire
- **WHEN** a Blaze stands in White Fuming Nitric Acid
- **THEN** it takes acid damage and is not set on fire

#### Scenario: Sulfuric acid does not ignite
- **WHEN** a player steps into Sulfuric Acid and straight back out
- **THEN** they are not on fire
