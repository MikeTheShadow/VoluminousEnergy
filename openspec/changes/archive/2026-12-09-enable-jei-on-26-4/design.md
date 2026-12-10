## Context

`port-to-26-4` (design decision 1) added `jei_enabled` to `gradle.properties`. When it is false,
`build.gradle` declares no JEI dependencies and excludes `compat/jei/**` from the main source set.
The port also relaxed two autotest checks: T0.4 skips `compat/` when scanning for removed APIs, and
T5.2 records an `info` line instead of checking the client log for JEI errors.

JEI 32.2.0.2 is on Jared's maven as `jei-26.4-common-api`, `jei-26.4-neoforge-api`, and
`jei-26.4-neoforge`. Its `neoforge.mods.toml` asks for NeoForge `[26.4.0.0-beta,)` and Minecraft
`[26.4]`. `./gradlew compileJava -Pjei_enabled=true -Pjei_version=32.2.0.2` compiles all 38
`compat/jei` sources (59 classes) with no errors and 100 `[removal]` warnings: `RecipeType` (48),
`IIngredientAcceptor.addIngredient` (32), and `IRecipeCatalystRegistration.addRecipeCatalyst` (20).
JEI 31.17.0.109, used on `26.3-dev`, already marks `RecipeType` and `addRecipeCatalyst` for removal.

## Goals / Non-Goals

**Goals:**
- Compile and run `compat/jei` on 26.4 with no source changes.
- Restore the autotest checks the port relaxed.

**Non-Goals:**
- Migrating off the deprecated JEI APIs (proposal, follow-ups).
- Changing the dependency declarations in `build.gradle` or the optional `jei` entry in
  `neoforge.mods.toml` (`versionRange = "[18,)"`, client side).

## Decisions

### 1. Keep the `jei_enabled` switch, defaulting to on

`26.4-dev` is the branch the next port is cut from, and JEI again will lag the new Minecraft
version. Keeping the switch lets that port turn JEI off with one property instead of re-adding the
`build.gradle` block. `gradle.properties` sets it to `true`, and its comment says what turning it off
does.

Alternative: remove the switch and the `if (jeiEnabled)` blocks, matching `26.3-dev`. That makes the
branches' `build.gradle` files agree but means the next port writes the same block again. A forward
merge from `26.3-dev` touching those lines conflicts either way.

### 2. Pin 32.2.0.2, the only 26.4 build published

Earlier branches pin an exact JEI build in `jei_version`; this follows them. NeoForge stays at
`26.4.0.0-beta`, which JEI accepts.

### 3. Restore T0.4 and T5.2 as they are on `26.3-dev`

T5.2 goes back to `26.3-dev`'s check: the client log names JEI and holds no JEI line with `ERROR`
or `Exception`. T0.4 drops the `compat` skip, so a removed NeoForge or vanilla API under `compat/jei`
fails like anywhere else. The removed-API names do not appear in `compat/` today.

## Risks / Trade-offs

- [JEI code drifted while uncompiled, and could compile but misbehave against the 26.4 fluid model
  (one id per fluid) or GUI changes] → The client autotest (T5) and an in-game check of the fluid
  categories cover it. A fault found there gets a task in this change before it is applied.
- [A JEI build that is broken on 26.4 ends up in every dev client run] → Set `jei_enabled=false`
  locally; the switch exists for this.
- [Gametests run with JEI on the classpath] → `26.3-dev` runs them the same way. JEI's server side
  loads on a dedicated server, so `runGameTestServer` is expected to pass unchanged.
