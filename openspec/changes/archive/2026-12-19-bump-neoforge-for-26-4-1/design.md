## Context

See proposal.md for the failures. The jar is compiled against one NeoForge build and has to link against
others, so every API it calls in game must exist, with the same signature and access, from 26.4.0.6-beta
to 26.4.1.x.

The jar built on 26.4.0.25-beta was compared with both ends of that range for missing classes and
members, lost access, and overrides that no longer match, then run on each:

| Check | 26.4.0.6-beta | 26.4.0.25-beta (build) | 26.4.1.3-beta |
|---|---|---|---|
| Gametests | 251 run, all pass | 252 required, all pass | 251 run, all pass |
| Missing members | Datagen only | None | None |
| Lost access | None | None | None |

The outer columns are dedicated servers, with NeoForge's production gate on gametests switched off in the
scratch copies. No client has been started.

## Goals / Non-Goals

**Goals:**
- One jar for Minecraft 26.4 and 26.4.1.

**Non-Goals:**
- Compiling the source against 26.4.1.x. The scratch build failed while NeoGradle recompiled Minecraft,
  before reaching mod code, with the `Blender` class missing. This change does not need it.

## Decisions

### Build version and minimum version differ

`neo_version` is 26.4.0.25-beta because JEI 32.5.0.15, used in the dev client, requires it.
`neo_version_range` starts at 26.4.0.6-beta, the first build with `ExtendedMenuSupplier` and so the lowest
that a jar working on 26.4.1 can support. Raising the minimum to the build version was rejected: nothing
the jar calls in game needs it.

The cost is that the compiler no longer proves the minimum. The jar is run on 26.4.0.6-beta instead.

`minecraft_version` and `minecraft_version_range` stay at `26.4` and `[26.4,26.5)`.

### Datagen registers constructor references

`GatherDataEvent.addProvider` now takes a factory and supplies the pack output and registries, so
`OnDatagenEvent` passes `VETagDataGenerator::new` and `VEGlobalLootModifierData::new`. The providers take
the mod id from the pack output.

### `VETileEntity` writes its position in `writeClientSideData`

NeoForge now asks the `MenuProvider` for the data that `openMenu` used to take as an argument.
`VETileEntity` is the `MenuProvider` for every machine and tank, so one override covers them all. The
three `openMenu` calls in `VEFaceableMachineBlock` and `SawmillBlock` drop the position argument. The
client side in `VEBlocks.BlockTileMenuRegistry` still reads one `BlockPos`, and its lambda compiles to
`ExtendedMenuSupplier` without a source change.

The two-argument `writeClientSideData(menu, buffer)` is overridden because the player is not needed.

### `BucketItem.getContent()` replaces the `content` field

`getContent()` is a vanilla method, public in both versions, and returns the same field. An access
transformer in the mod would also work but would keep a dependency on a field NeoForge chose to close.

## Risks / Trade-offs

- [A later 26.4.x NeoForge beta removes more API] → The range has no upper bound, so this can recur.
  Run the jar on the newest build before each release.
- [The client is checked only by linking] → In-game checks on both versions are in tasks.md.
- [Code that needs an API newer than 26.4.0.6-beta compiles without warning] → Run the jar on the minimum
  build before each release, or raise the minimum.
- [The datagen calls do not exist on 26.4.0.6-beta] → They run only under `runClientData`, which uses the
  build version. The 26.4.0.6-beta server starts with them in the jar.
