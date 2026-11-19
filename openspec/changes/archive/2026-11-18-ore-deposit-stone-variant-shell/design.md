## Context

`VEOreDepositFeature` is a copy of the pre-1.18 vanilla lake algorithm. It builds its own boolean
blob mask, then makes four passes over the 16 by 8 by 16 box: a rejection pass over the shell, a
pass writing the raw core, a grass and mycelium pass over the core's upper half (which also reads
sky light per position), and a shell pass writing one `BlockStateProvider` ore. Its only surface
guard is `worldIn.canSeeSky(origin)`.

The oil rework (`archive/2026-10-12-rework-overworld-oil-worldgen`) already extracted the same blob
into `LakeMask` (`generate`, `isInside`, `isBorder`) and added per-position shell selection through
`LakeMask.perimeterState` over a `perimeter_targets` list decoded with
`OreConfiguration.TargetBlockState.CODEC`. `VEFluidDepositFeature` is the closest model: mask,
`canPlace`, one placement pass.

`canSeeSky` is `getBrightness(SKY, pos) >= 15`. In the chunk pipeline the features step runs before
`initialize_light`, so during generation it reads sky light that has not been computed yet; its
answer depends on how the light engine treats unlit sections, which is not something worldgen
should rely on and differs between versions. It also samples one column of a 16 by 16 footprint.

Deposits are placed by `VEAndedMultiBiomeModifier` (height range, rarity, `InSquarePlacement`), so
the box can reach one chunk into the +x and +z neighbours, which the `WorldGenRegion` allows.

## Goals / Non-Goals

**Goals:**

- One rewritten `VEOreDepositFeature` built on `LakeMask` and `LakeMask.perimeterState`, with the
  same deposit shapes for the same world seed wherever a deposit is still accepted.
- An exposure check that costs at most one heightmap read per footprint column, runs before any
  block read, and adds no block reads to accepted deposits.
- No new rejections for deposits that are not open to the sky.

**Non-Goals:**

- Changing heights, biome filters, or the raw core blocks. Rarity changes only to undo the old
  sky check's false rejections (see below).
- Respecting `minecraft:features_cannot_replace` for the core (the core overwrites whatever it
  occupies today, bedrock and spawners included). See Open Questions.
- Touching `VEFluidDepositFeature`, `VELakesFeature`, or the oil specs.

## Decisions

### Rebuild the feature on `LakeMask` rather than patching the private mask

The private mask and `LakeMask.generate` draw the same random calls in the same order (ellipsoid
count, then size and centre per ellipsoid) and only differ in array index layout, so swapping them
keeps shapes. The feature becomes: read `raw_block_state`, `LakeMask.generate(random)`, exposure
check, `canPlace`, then one pass writing the core and shell, iterating x, z, y as both the old shell
pass and `VEFluidDepositFeature` do. The upper-shell one-in-two roll stays ahead of the solidity
test so every upper border position consumes one `nextInt(2)` in the same order as before, which is
what keeps the patchy top identical for a given seed.

Alternative: keep the private mask and only swap the ore provider. Rejected; it leaves two copies of
the blob and the duplicated six-way border expression three times in one method.

### `perimeter_targets` replaces `ore_block_state`

Configuration becomes `Configuration(BlockStateProvider rawBlockState,
List<OreConfiguration.TargetBlockState> perimeterTargets)` with JSON fields `raw_block_state` and
`perimeter_targets`, the latter required. A required field makes an outdated datapack fail loudly at
load with the field named, instead of silently generating something. The record components move to
camelCase like `VELakesFeature.Configuration`, since the record is being redefined anyway.

Overworld deposits use the tags vanilla's own ore features use:

```json
"perimeter_targets": [
  { "target": { "predicate_type": "minecraft:tag_match", "tag": "minecraft:stone_ore_replaceables" },
    "state": { "Name": "voluminousenergy:galena_ore" } },
  { "target": { "predicate_type": "minecraft:tag_match", "tag": "minecraft:deepslate_ore_replaceables" },
    "state": { "Name": "voluminousenergy:deepslate_galena_ore" } }
]
```

Eighzo uses one `minecraft:block_match` on `minecraft:end_stone`. There is no fallback target, so a
shell position holding dirt or gravel keeps it, as with vanilla ore blobs. The shell pass still
requires the existing block to be solid before writing, so a datapack using `always_true` cannot
put ore into the air an upper shell may meet.

Alternative: a `minecraft:always_true` stone-ore fallback to keep today's "any solid becomes ore".
Rejected in review in favour of vanilla parity.

### Exposure measured with the `OCEAN_FLOOR_WG` heightmap

For each footprint column, find from the mask alone the highest protected position: a core position
or a shell position in layers 0 to 3. The deposit is exposed if that position's world y is at least
`level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z) - 1`, meaning it is the topmost
motion-blocking block of the column, or sits above it. Anything solid higher in the column is
either outside the box (untouched) or an upper-shell position, which the feature only ever replaces
solid with solid, so it still covers the protected block afterwards.

`OCEAN_FLOOR_WG` is what vanilla `FossilFeature` uses to keep fossils buried. A `ProtoChunk` keeps
the `_WG` heightmaps updated through the carvers step and freezes them when features begin, so they
describe the terrain after caves and ravines are cut. A ravine therefore counts as open sky, while a
cave with a solid roof does not, which is the spec's cave behaviour without reading a block.
`OCEAN_FLOOR` rather than `WORLD_SURFACE` means grass, flowers, and snow layers do not count as
cover, and water above a deposit counts as open (that case is already rejected by the fluid rule).

The check runs before `canPlace`, so a rejected surface attempt does no block reads at all. It is
skipped entirely when "Disallow surface ore deposits" is false.

Alternatives:

- Keep `canSeeSky` and sample every column. Rejected: still reads unlit sky light during
  generation, and a light query costs more than a heightmap read.
- Scan upward from each protected position for a solid block. Rejected: up to a few hundred block
  reads per column near the surface.
- `WORLD_SURFACE_WG`. Rejected: a tuft of grass or a snow layer would count as cover.

### Remove the grass and mycelium pass

It existed so lake basins open to the sky regrow grass. Deposits under the new rule never remove
the block above protected positions, and the pass cost one block read and one sky-light read per
upper core position on every accepted deposit.

### Rarity keeps the old frequency without the surface deposits

Measured during generation, `canSeeSky(origin)` returned true for about 17% of buried deposits,
including deposits at y -48, and its answer changed between runs of the same seed. Dropping it
would therefore raise deposit frequency well beyond what removing surface deposits takes away.
The target is the old frequency with only the surface-exposed deposits removed. Over three seeds,
each placement attempt was classified by the old check, the new exposure rule, and `canPlace`. Each
overworld rarity is multiplied by (accepted under the new rule) / (accepted by the old check and not
exposed), since `RarityFilter` frequency is proportional to one over rarity:

| Deposit | Old rarity | Factor | New rarity |
|---|---|---|---|
| Bauxite | 64 | 1.236 | 79 |
| Cinnabar | 56 | 1.198 | 67 |
| Copper | 26 | 1.211 | 31 |
| Galena | 78 | 1.239 | 97 |
| Gold | 112 | 1.247 | 140 |
| Iron | 56 | 1.216 | 68 |
| Rutile | 128 | 1.242 | 159 |

Only Cinnabar and Copper lost measurable numbers of surface deposits (7 of 254 and 24 of 1300); the
others never reached the surface, so their factor is all false-rejection correction. Eighzo keeps
192: the End has no sky light, so the old check accepted every End attempt, and the new rule only
removes exposed ones.

Alternative: keep the old rarity and accept about 20% more deposits. Rejected by the maintainer in
favour of the frequency players have had, less the surface deposits.

### Cost per placement attempt

| Step | Before | After |
|---|---|---|
| Surface guard | 1 sky-light read | up to 256 heightmap reads (array lookups), early exit |
| Rejection pass | 1 block read per shell position, early exit | same |
| Core write | 1 write per core position | same |
| Grass pass | 1 block read + 1 sky-light read per upper core position | removed |
| Shell pass | 1 block read + 1 write per shell position | same, plus 1 or 2 tag lookups per read |

The tag lookups are `Holder` set membership tests, the same work every vanilla ore feature does per
block. Accepted deposits do strictly fewer world reads than before; rejected surface attempts stop
before the first block read.

## Risks / Trade-offs

- [Features earlier in the same chunk, such as surface oil lakes, change terrain without updating
  `OCEAN_FLOOR_WG`] → The heightmap can be a few blocks stale beside such a feature. Deposits that
  reach the surface are rare and the same limitation applies to vanilla fossils.
- [Oil geysers run in `fluid_springs`, after deposits, and can bore their shaft through a deposit
  already placed] → The raw core is then visible at the bottom of a crude oil column. Seen once in
  about 1000 deposits on seed 9705; the deposit cannot foresee a later feature, so this is left to
  the geyser.
- [`/place feature` on a loaded chunk primes `OCEAN_FLOOR_WG` from current blocks once and does not
  update it] → The in-game check uses freshly generated chunks or a fresh `/place` target; noted in
  tasks.
- [Fewer surface-adjacent deposits than before] → Intended. Cinnabar and Copper near the surface
  lose those placements that would have exposed raw blocks; the raised rarity keeps every deposit's
  overall frequency at the old level minus those.
- [Rarity factors come from three seeds at 48 chunk radius] → Per-seed factors agree within about
  0.1 for the common deposits; Rutile and Bauxite vary most (1.17 to 1.36) because they have the
  fewest attempts.
- [Datapacks overriding deposit features break] → Load error names `perimeter_targets`; called out
  as breaking in the proposal and release notes.

## Migration Plan

No world migration. New chunks get the new deposits; existing chunks keep theirs. Rollback is a
revert of the feature class and the eight JSON files.

## Open Questions

- Whether the core should also respect `minecraft:features_cannot_replace` as
  `VEFluidDepositFeature` does. It would cost one block read per core position and is independent
  of this change; it can be a follow-up without changing these specs.
