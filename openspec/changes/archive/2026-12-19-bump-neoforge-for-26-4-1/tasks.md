## 1. NeoForge bump and API changes

- [x] 1.1 Set `neo_version=26.4.0.25-beta`, `neo_version_range=[26.4.0.6-beta,)`, and `jei_version=32.5.0.15` in `gradle.properties`; verify the built jar's `neoforge.mods.toml` carries the new range
- [x] 1.2 Override `writeClientSideData(AbstractContainerMenu, RegistryFriendlyByteBuf)` in `VETileEntity` to write the block position, and drop the position argument from the `openMenu` calls in `VEFaceableMachineBlock` and `SawmillBlock`; verify `./gradlew compileJava` succeeds
- [x] 1.3 Replace the eight `BucketItem.content` reads with `getContent()` in `VETileEntity`, `VEItemStackHandler`, and the Dimensional Laser, Gas Fired Furnace, and Tooling Station validators; verify no `BucketItem.content` read remains under `src`
- [x] 1.4 Register the datagen providers by constructor reference in `OnDatagenEvent` and drop the mod id argument from `VETagDataGenerator` and `VEGlobalLootModifierData`; verify `./gradlew runClientData` succeeds

## 2. Tests

- [x] 2.1 Add a gametest to `MenuTests` that uses every block in `MachineKit.machineBlocks()` with a mock player whose connection records payloads, and checks that the menu opens and the open-screen payload carries that block's position; verify it passes in `./gradlew runGameTestServer`

## 3. Verification

- [x] 3.1 `./gradlew build` and `./gradlew runGameTestServer` pass on 26.4.0.25-beta
- [x] 3.2 Run `./gradlew runClientData` and verify `src/generated/resources` has no unexplained diff
- [x] 3.3 Start the built jar on throwaway dedicated servers with NeoForge 26.4.0.6-beta (minimum) and 26.4.1.3-beta (newest) and run the gametests there; verify startup and all required tests pass, and that 26.4.0.5-beta reports the required version
- [x] 3.4 In-game check on 26.4 with `./gradlew runClient`: open a Crusher, a Sawmill, a Distillation Unit, and an Aluminum Tank, and confirm each shows its own contents; put a Water Bucket in a bucket slot
- [x] 3.5 In-game check on 26.4.1: with the built jar, JEI 32.5.0.15, and Mezz Config 0.7.5 in a NeoForge 26.4.1.3-beta client, open a Crusher, a Sawmill, a Distillation Unit, and an Aluminum Tank, and look through the recipes in JEI
- [x] 3.6 In-game check on 26.4.1: look at a placed fluid and a gaseous fluid, including the overlay from inside them
