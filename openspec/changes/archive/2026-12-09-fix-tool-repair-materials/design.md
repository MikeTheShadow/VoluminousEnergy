## Context

`VETools` defines one `ToolMaterial` per material, each with `TagKey<Item>`
`voluminousenergy:repairs_<material>_tool` as its repair items. `Item.Properties.sword`, `pickaxe`,
and the rest copy that tag into each tool's `minecraft:repairable` component, and the anvil checks
`ItemStack.isValidRepairItem` against it. The branch has no file for any of the eight tags, so each
resolves empty. Other hand-written mod item tags live in
`src/main/resources/data/voluminousenergy/tags/item/` (`charcoal_grade_fuels.json`,
`machine_upgrades.json`); there is no item tag datagen provider. `VETagDataGenerator` covers block
tags only.

Multitool bits take a `ToolMaterial` for speed and attack damage only, not repairability, and are not
affected.

## Goals / Non-Goals

**Goals:**
- Restore 1.21.1's repair items for all eight materials.
- Cover every tool with a gametest.

**Non-Goals:**
- Accepting other mods' ingots through `c:ingots/*`. 1.21.1 named the mod's own items, and the tags
  are non-replacing, so a pack can add them.
- An item tag datagen provider.

## Decisions

### 1. Hand-written tag files listing the mod's items

Each of the eight files lists one item id, with `"replace": false`, beside the other hand-written
item tags. This matches 1.21.1, which repaired with `Ingredient.of` the mod's own ingot, and the
26.4 branch, which already has the files (empty) at the same path. `VETools` keeps its tag keys
unchanged.

Alternative: add an `ItemTagsProvider` and generate them. That adds a datagen class and registration
for eight one-line files.

### 2. The gametest enumerates tools from the registry

The test walks every item in `VEItems.VE_ITEM_REGISTRY` that has a `minecraft:repairable` component
and asserts its repair set is not empty, so a tool added later without a tag file fails. It then
checks each material's pickaxe against its own repair item, and that an Aluminum Pickaxe refuses a
Titanium Ingot, through `ItemStack.isValidRepairItem`, the call the anvil makes.

## Risks / Trade-offs

- [The merge into `26.4-dev` conflicts on the eight files, which 26.4 adds empty] → Resolve by taking
  this branch's contents.
