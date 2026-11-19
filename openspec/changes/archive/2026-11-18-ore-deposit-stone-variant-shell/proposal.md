## Why

Ore deposits always build their shell from the stone variant of the ore, so a Galena deposit at y -30
is a ring of stone Galena Ore set into deepslate, and Gold and Rutile deposits (y -64 to -48) never
show their deepslate ores at all. Separately, the surface guard only asks whether the deposit's origin
column can see the sky, so deposits still break the surface elsewhere in their 16 by 16 footprint
and leave raw ore blocks lying in the open; this is worse on the 26.2+ branches.

## What Changes

- Each shell block of an ore deposit picks its ore variant from the block it replaces: stone-type
  blocks (`minecraft:stone_ore_replaceables`) get the stone ore, deepslate and tuff
  (`minecraft:deepslate_ore_replaceables`) get the deepslate ore, and end stone gets Eighzo Ore. A
  shell position holding any other block (dirt, gravel, calcite, sandstone) keeps that block, as
  vanilla ores do. Today such blocks turn into stone ore.
- **BREAKING** (datapacks): the `voluminousenergy:ve_ore_deposit_feature` configuration replaces
  `ore_block_state` with `perimeter_targets`, the same rule-test list the underground oil lakes use.
  A datapack that overrides one of the eight `*_deposit` configured features must move to the new
  field. `raw_block_state` is unchanged.
- With "Disallow surface ore deposits" on (the default), a deposit does not generate if any of its
  raw-block core or its lower shell would be open to the sky from directly above. The patchy upper
  shell may still sit at the surface, exposure from the side (cliff faces, cave walls) is still
  allowed, and deposits under cave ceilings are unaffected. This replaces the single-column
  sky-visibility check.
- The surface grass and mycelium regrowth step, left over from the lake feature the deposit was
  copied from, is removed. Deposits that are allowed near the surface never hollow out ground for it
  to act on.
- Deposit shapes are unchanged: the feature reuses the oil lakes' blob mask, which draws the same
  random sequence as the deposit's private copy of it, and placement cost per deposit does not rise.
- The old sky check read sky light before the light step had run and also rejected about one in six
  buried deposits, some as deep as y -48. Removing it would raise deposit frequency by about 20%, so
  each overworld deposit's rarity rises to keep the old frequency minus the surface-exposed deposits
  the new rule rejects: Bauxite 64 to 79, Cinnabar 56 to 67, Copper 26 to 31, Galena 78 to 97, Gold
  112 to 140, Iron 56 to 68, Rutile 128 to 159. Eighzo keeps 192, since the End has no sky light and
  the old check never rejected it there.

## Capabilities

### New Capabilities

- `worldgen/ore-deposits`: where ore deposits generate, their raw-block core and ore shell, how the
  shell's ore variant follows the replaced block, and when a deposit refuses to generate (cave
  contact and surface exposure).

### Modified Capabilities

None. `worldgen/oil-lakes` and the other petroleum capabilities keep their requirements; the oil
features keep sharing the mask class without behaviour change.

## Impact

- Code: `world/feature/VEOreDepositFeature.java` (rewritten on `LakeMask`, new configuration record),
  `world/feature/LakeMask.java` (reused, possibly one small read-only helper).
- Data: the eight hand-written configured features in
  `src/main/resources/data/voluminousenergy/worldgen/configured_feature/*_deposit.json`, and the
  `rarity` of the seven overworld `*_deposit_overworld.json` biome modifiers. Placement heights are
  untouched. No datagen output changes.
- Save compatibility: none affected. No block, item, or registry id changes, no NBT or attachments.
  Worldgen changes apply only to newly generated chunks, so existing worlds keep their old deposits
  and new chunks beside them get the new shells.
- Config: no new keys. The "Disallow surface ore deposits" startup option keeps its name and default;
  its effect changes from the origin-column sky check to the per-column exposure rule above.
- Follow-up, not in scope: merge forward to `26.1-dev`, `26.2-dev`, and `26.3-dev`, and confirm there
  that the heightmap and `BlockState` calls the feature uses still have the same names and meaning.
