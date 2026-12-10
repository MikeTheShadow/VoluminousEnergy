## ADDED Requirements

### Requirement: Mod fluids have real densities
Every Voluminous Energy liquid SHALL have a density derived from the real substance, in kg/m³ where
water is 1000, and entities and dropped items SHALL sink or float according to it. Gaseous fluids
SHALL have a density of 0 or less, which marks them as lighter than air and is not a measured value.

| Fluid | Density | Fluid | Density |
|---|---|---|---|
| Hydrogen | -1 | Diesel | 840 |
| Natural Gas | -1 | Biofuel | 880 |
| Ammonia | -1 | Ammonium Nitrate Solution | 1230 |
| Nitrogen | 0 | White Fuming Nitric Acid | 1510 |
| Oxygen | 0 | Red Fuming Nitric Acid | 1550 |
| Compressed Air | 0 | Sulfuric Acid | 1830 |
| Light Fuels | 0 | Nitroglycerin | 1600 |
| Gasoline | 740 | Crude Oil | 900 |
| Naphtha | 720 | Tree Sap | 1050 |
| Treethanol | 789 | Liquefied Coal | 1200 |
| Dinitrogen Tetroxide | 1440 | Liquefied Coke | 1250 |
| Mercury | 13534 | | |

#### Scenario: Denser than water
- **WHEN** a player stops all input while fully submerged in a deep pool of Liquefied Coke
- **THEN** they are pushed toward the surface

#### Scenario: Lighter than water
- **WHEN** a player drops an item into a pool of Gasoline
- **THEN** the item sinks

### Requirement: Gaseous fluids are tagged lighter than air
The fluid tag `c:lighter_than_air` SHALL contain Hydrogen, Natural Gas, Ammonia, Nitrogen, Oxygen,
Compressed Air, and Light Fuels, and no other Voluminous Energy fluid. The tag SHALL be
non-replacing.

#### Scenario: Another mod asks whether hydrogen rises
- **WHEN** another mod checks whether `voluminousenergy:hydrogen` is in `#c:lighter_than_air`
- **THEN** it is

#### Scenario: A liquid
- **WHEN** another mod checks whether `voluminousenergy:crude_oil` is in `#c:lighter_than_air`
- **THEN** it is not

## REMOVED Requirements

### Requirement: Fluid types report real density and viscosity
**Reason**: NeoForge 26.4 removes fluid types and has no density or viscosity for a fluid to report.
**Migration**: Mods that asked whether a gaseous fluid is lighter than air check `#c:lighter_than_air`. Density
stays as mod behaviour (see "Mod fluids have real densities"). Viscosity has no replacement; it did
not affect gameplay.
