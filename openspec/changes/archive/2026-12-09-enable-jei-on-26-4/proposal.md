## Why

JEI has published 32.2.0.2 for Minecraft 26.4 (`jei-26.4-neoforge`, requiring NeoForge
`[26.4.0.0-beta,)`), so the follow-up that `port-to-26-4` promised can land. Until it does, a 26.4
player who installs JEI sees no Voluminous Energy categories, and every screen hides its own
progress tooltip because `VoluminousEnergy.JEI_LOADED` is true while no plugin answers in its place.

## What Changes

- With JEI 32.2.0.2 or later installed on 26.4, players see every Voluminous Energy recipe
  category, the machine catalysts, the info pages, the clickable progress areas, and the `+` recipe
  transfer, as on 26.3.
- `gradle.properties` sets `jei_enabled=true` and `jei_version=32.2.0.2`, so `compat/jei` is
  compiled again and JEI runs in the dev client. A trial
  `./gradlew compileJava -Pjei_enabled=true -Pjei_version=32.2.0.2` already succeeds with no source
  changes; the only output is `[removal]` deprecation warnings that JEI 31.17 already raised on 26.3.
- The `jei_enabled` switch stays in `build.gradle`, defaulting to on, for the next port to turn off.
- The autotest harness checks JEI again: T5.2 goes back to requiring that JEI starts without errors,
  and T0.4 scans `compat/` for removed APIs like the rest of `src/main/java`.
- `AGENTS.md` and `.serena/memories/core.md` stop saying JEI is switched off on this branch.

### Save compatibility and config

No registry ids, NBT, data components, attachments, or config options change. JEI is still an
optional client dependency; the `neoforge.mods.toml` entry is untouched.

### Follow-ups, not in scope

- Replacing the JEI APIs marked for removal (`RecipeType`, `addRecipeCatalyst(ItemStack, ...)`,
  `addIngredient`). They are deprecated on 26.3 too, so the work starts on the oldest branch whose
  JEI marks them and merges forward.
- Bumping NeoForge past `26.4.0.0-beta` (26.4.0.2-beta is out). JEI does not need it.
- Nothing needs porting to other branches; they already compile JEI.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `compat/jei`: adds the baseline requirement that the plugin loads and registers its categories,
  catalysts, and recipes when JEI is installed. The existing requirements hold on 26.4 again and
  are unchanged.

## Impact

- Build: `gradle.properties` (`jei_enabled`, `jei_version`, and the comment above them).
- Code: none expected. `compat/jei` already compiles against the 26.4 API.
- Tests: `src/gametest/autotest/autotest.py` (T0.4, T5.2).
- Docs: `AGENTS.md`, `.serena/memories/core.md`.
- Depends on the uncommitted `port-to-26-4` work in the tree; this change sits on top of it.
