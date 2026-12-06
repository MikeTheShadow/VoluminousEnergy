## MODIFIED Requirements

### Requirement: Water crops never waterlog their dry upper half, ignore the WATERLOGGED property, or delete their water source
A placed or grown Rice Crop SHALL keep `WATERLOGGED = false` on its upper half (rejecting upper-half waterlogging in both `canPlaceLiquid` and `placeLiquid`) and SHALL derive its fluid state from its `WATERLOGGED` blockstate property so players cannot scoop infinite water buckets from the crop. Breaking either half of a Rice Crop SHALL leave a water source where the waterlogged lower half stood.

#### Scenario: Using an empty bucket on the upper half of a Rice Crop
- **WHEN** a player right-clicks the air-exposed upper half of a Rice Crop with an empty Bucket
- **THEN** no Water Bucket is produced

#### Scenario: Direct placeLiquid call on the upper half of a Rice Crop
- **WHEN** a structure or fluid handler calls `placeLiquid` with Water on the upper half of a Rice Crop
- **THEN** the call returns `false` and the upper half stays `WATERLOGGED = false`

#### Scenario: Breaking the upper half of a Rice Crop
- **WHEN** a player breaks the upper half of a mature Rice Crop planted in a water source
- **THEN** the crop drops and a water source remains where the lower half stood
