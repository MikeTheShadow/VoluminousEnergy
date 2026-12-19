## Why

The released 26.4 jar (0.5 Alpha 4a) crashes at startup on every Minecraft 26.4.1 NeoForge build, and
on Minecraft 26.4 from NeoForge 26.4.0.6-beta onward, with
`NoClassDefFoundError: net/neoforged/neoforge/network/IContainerFactory`. It was built against
26.4.0.0-beta, and the NeoForge betas have since removed API that it calls. Its declared range
(`[26.4.0.0-beta,)`) accepts those builds, so players get a crash instead of a version message.

## What Changes

- One Voluminous Energy jar loads and plays on Minecraft 26.4 and 26.4.1.
- **BREAKING** for installs on NeoForge 26.4.0.0-beta to 26.4.0.5-beta: the minimum becomes
  26.4.0.6-beta, and older builds show NeoForge's missing dependency screen.
- Three uses of changed NeoForge API are replaced:

  | API used by the released jar | Changed in | Effect on players |
  |---|---|---|
  | `Player.openMenu(MenuProvider, BlockPos)` | removed in 26.4.0.2 | Opening any machine or tank fails |
  | `IContainerFactory` | replaced by `ExtendedMenuSupplier` in 26.4.0.6 | Crash at startup |
  | public `BucketItem.content` | protected from 26.4.0.25 | Crash when a machine slot checks a bucket |

- The dev environment builds and runs on NeoForge 26.4.0.25-beta with JEI 32.5.0.15, the first NeoForge
  build that JEI version accepts. The minimum for players stays at 26.4.0.6-beta.
- Datagen moves to the provider API that NeoForge 26.4.0.17-beta and later use. Its output is unchanged.
- A gametest opens every machine and tank through its block.

### Save compatibility and config

No registry ids, NBT, data components, attachments, or config options change.

### Follow-ups, not in scope

- Building against Minecraft 26.4.1.
- Releasing the fixed jar, and a note on the 0.5 Alpha 4a release page. The release notes should say that
  26.4.1 players need a newer JEI than 32.2.0.2, which accepts Minecraft 26.4 only; 32.5.0.15 accepts both.
  That JEI also needs the separate Mezz Config mod, and on 26.4.1 it has to be 0.7.5 or later.
- `GeyserFeature` reads and places blocks outside its chunk's write radius, which logs errors on
  26.4.0.6-beta and 26.4.1.3-beta alike.
- Nothing needs porting. The removals are specific to NeoForge 26.4.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `core/lifecycle-and-data`: adds which Minecraft and NeoForge versions one jar supports.
- `machines/gui-and-networking`: adds that a machine's screen opens for the machine that was clicked.

## Impact

- Build: `gradle.properties` (`neo_version`, `neo_version_range`, `jei_version`).
- Code: `VETileEntity`, `VEFaceableMachineBlock`, `SawmillBlock`, `VEItemStackHandler`, and the
  Dimensional Laser, Gas Fired Furnace, and Tooling Station inventory validators.
- Datagen: `VoluminousEnergy.OnDatagenEvent`, `VETagDataGenerator`, `VEGlobalLootModifierData`.
- Tests: `MenuTests`.
