## Why

Since the 26.1 port no Voluminous Energy tool can be repaired with its material. An anvil shows no
result for a damaged Titanium Pickaxe and a Titanium Ingot, and the same holds for all 40 tools. On
1.21.1 each tier named its repair item directly. The 26.1 port moved the tiers to vanilla's
`ToolMaterial`, which reads repair items from an item tag, and pointed each tier at
`voluminousenergy:repairs_<material>_tool`. None of those eight tags has a file, so each is empty and
nothing repairs.

## What Changes

- Each Voluminous Energy tool repairs in an anvil with its material, as on 1.21.1:

  | Tools | Repair item |
  |---|---|
  | Carbon | Carbon Brick |
  | Aluminum | Aluminum Ingot |
  | Titanium | Titanium Ingot |
  | Tungsten | Tungsten Ingot |
  | Tungsten Steel | Tungsten Steel Ingot |
  | Nighalite | Nighalite Ingot |
  | Eighzo | Eighzo Ingot |
  | Solarium | Solarium Ingot |

- The eight `voluminousenergy:repairs_<material>_tool` item tags ship with those items, non-replacing,
  so a datapack can add more repair items.
- A gametest checks every tool against its repair item.

### Save compatibility and config

No registry ids, NBT, data components, attachments, or config options change. Existing tools carry
the repairable component already and start repairing once the tags have contents.

### Follow-ups, not in scope

- Merge forward to `26.2-dev`, `26.3-dev`, and `26.4-dev`. `26.4-dev` ships the eight tag files
  empty, so that merge conflicts on them and takes this branch's contents.
- `1.21.1-dev` repairs correctly and needs nothing.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `items/tools-and-loot`: adds the requirement that each tool repairs with its material.

## Impact

- Data: eight new item tag files under `src/main/resources/data/voluminousenergy/tags/item/`.
- Code: none in `src/main`.
- Tests: `src/gametest/java/com/veteam/voluminousenergy/gametest/ItemTests.java`.
