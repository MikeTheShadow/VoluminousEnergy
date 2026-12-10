## 1. Repair tags (design decision 1)

- [x] 1.1 Add `repairs_<material>_tool.json` under `src/main/resources/data/voluminousenergy/tags/item/`
  for carbon (`voluminousenergy:carbonbrick`), aluminum, titanium, tungsten, tungsten_steel,
  nighalite, eighzo, and solarium (`voluminousenergy:<material>_ingot`), each `"replace": false`
  with one value

## 2. Gametest (design decision 2)

- [x] 2.1 Add `item_tools_repair_with_their_material` to `ItemTests`: every item in
  `VE_ITEM_REGISTRY` with a `minecraft:repairable` component has a non-empty repair set; each
  material's pickaxe accepts its repair item through `isValidRepairItem`; an Aluminum Pickaxe
  refuses a Titanium Ingot. Name the spec requirement in the class Javadoc's list

## 3. Verification

- [x] 3.1 `./gradlew compileJava` succeeds
- [x] 3.2 `./gradlew runClientData` leaves `src/generated/resources` unchanged
- [x] 3.3 `./gradlew runGameTestServer` passes, including the new test; with the tag files moved
  aside it fails
- [x] 3.4 In-game check via `./gradlew runClient`, by a human: a damaged Titanium Pickaxe and a
  Titanium Ingot in an anvil offer a repaired pickaxe, and a damaged Carbon Sword repairs with a
  Carbon Brick
