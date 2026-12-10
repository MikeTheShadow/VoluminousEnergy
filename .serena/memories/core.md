## Voluminous Energy (`26.4-dev`)

NeoForge mod for Minecraft 26.4, mod id `voluminousenergy`, Java 25 toolchain, official Mojang names (no Parchment: it stopped dev worlds loading on 26.1+ and stopped at 1.21.11).
Resource ids are `Identifier`.
Fluids are single `VEFlowingFluid` registrations (`VEFlowingGasFluid` for gaseous fluids); there are no fluid types
or `flowing_` ids, and `state.is(fluid)` matches source and flowing alike.
Menu screens and block entity renderers register in `client/VEClientRegistry`.

- Code, comment, and commit style: `AGENTS.md` at the repo root. It is authoritative; memories do not repeat it.
- Agent changes go through OpenSpec (`openspec/`, workflow in AGENTS.md). Behaviour specs live in
  `openspec/specs/`; read the relevant capability before changing an area.
- Source root `src/main/java/com/veteam/voluminousenergy/`. Entrypoint `VoluminousEnergy.java` registers every
  `VE_*_REGISTRY` on the mod event bus under comment banners.
- Machine wiring across `blocks`, `recipe/processor`, and `setup`: `mem:blocks_structure`.
- Build, datagen, run commands and done criteria: `mem:suggested_commands`.
- Cutting a release from this branch: `mem:release_process`.
