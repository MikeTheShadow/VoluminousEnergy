## ADDED Requirements

### Requirement: Each mod fluid has a single id
Each Voluminous Energy fluid SHALL be registered once, as `voluminousenergy:<name>`, covering both its
source and flowing states. No `voluminousenergy:flowing_<name>` fluid SHALL be registered.

#### Scenario: Flowing crude oil
- **WHEN** a player looks at the fluid in a flowing, non-source Crude Oil block
- **THEN** the fluid is `voluminousenergy:crude_oil`

#### Scenario: A removed id
- **WHEN** a datapack tag requires `voluminousenergy:flowing_diesel`
- **THEN** the server log reports the unknown fluid

### Requirement: Fluids from a 26.3 world carry over
A world saved on 26.3 SHALL keep its mod fluids when opened on 26.4: placed fluid blocks with their
levels, machine and tank contents, buckets, and scanned chunk fluid amounts.

#### Scenario: Opening an upgraded world
- **WHEN** a world with a placed Crude Oil source, a tank holding 4000 mB of Diesel, and a Naphtha
  Bucket in a chest is saved on 26.3 and opened on 26.4
- **THEN** the source is still a Crude Oil source, the tank still holds 4000 mB of Diesel, and the
  chest still holds the Naphtha Bucket
