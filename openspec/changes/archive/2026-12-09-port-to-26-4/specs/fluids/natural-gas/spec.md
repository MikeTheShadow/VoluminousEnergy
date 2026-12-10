## MODIFIED Requirements

### Requirement: Natural Gas registry ids
The mod SHALL register Natural Gas under these ids: fluid `voluminousenergy:natural_gas`, fluid block
`voluminousenergy:natural_gas_block`, and bucket item `voluminousenergy:natural_gas_bucket`. The bucket
SHALL stack to 1 and leave an empty bucket when used as a crafting ingredient.

#### Scenario: Ids resolve on a dedicated server
- **WHEN** a dedicated server starts with the mod and an operator runs `/give @p voluminousenergy:natural_gas_bucket`
- **THEN** the server starts without errors and the player receives one Natural Gas Bucket

#### Scenario: Bucket appears in the creative tab
- **WHEN** a player opens the Voluminous Energy creative tab
- **THEN** the Natural Gas Bucket is listed alongside the other fluid buckets

### Requirement: Natural Gas names
The fluid, block, and bucket SHALL have English names "Natural Gas" and "Natural Gas Bucket",
and Japanese names "天然ガス" and "天然ガスバケツ".

#### Scenario: English tooltip
- **WHEN** a player with English (US) selected hovers over the bucket
- **THEN** the tooltip reads "Natural Gas Bucket"
