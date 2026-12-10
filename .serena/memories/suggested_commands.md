## Commands and done criteria

Always `./gradlew`, never a global `gradle`.
- `compileJava` / `build`: compile check / jar.
- `runClientData`: regenerates `src/generated/resources` (committed output).
- `runClient`, `runServer`: dev game.
- `runGameTestServer`: runs the gametests in `src/gametest/` (machines, items, loot, deposits); optional failures mark known gaps.
- `python3 -I src/gametest/autotest/autotest.py --dir <scratch> t0..t5|all`: the port test plan in throwaway worlds.
- `--stop`: run first if `clean` fails with "Unable to delete build".
- `compileGametestJava`: compile check for `src/gametest`, which `build` does not cover.
- While NeoForge is a beta, `neo_version_range` must start at the beta version: Maven sorts `x.y.0.0-beta` below `x.y`.

No unit tests, lint, or formatter. A task is done when:
1. `./gradlew compileJava` passes.
2. Registry, tag, loot, or model changes: `runClientData` run and its diff included.
3. Rendering, GUI, or machine-behaviour changes: report that an in-game `runClient` check is still needed.
