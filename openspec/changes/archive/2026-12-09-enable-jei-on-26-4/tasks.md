## 1. Build (design decisions 1 and 2)

- [x] 1.1 Set `jei_enabled=true` and `jei_version=32.2.0.2` in `gradle.properties` and reword the
  comment above them to say that `false` leaves `compat/jei` out of the build while JEI has no build
  for the Minecraft version; verify `./gradlew compileJava` succeeds, prints no error naming
  `compat/` or `mezz.jei`, and leaves `compat/jei` classes under `build/classes/java/main`
- [x] 1.2 Run `./gradlew build` and verify the jar holds the `compat/jei` classes and no JEI library
  classes (`unzip -l build/libs/*.jar | grep -c mezz/jei` is 0)

## 2. Autotest (design decision 3)

- [x] 2.1 In `src/gametest/autotest/autotest.py`, drop the `compat` skip and its comment from T0.4;
  verify `python3 -I src/gametest/autotest/autotest.py --dir <scratch dir> t0` passes T0.4
- [x] 2.2 Restore `26.3-dev`'s T5.2 check (the client log names JEI and holds no JEI line with
  `ERROR` or `Exception`) in place of the `info` record; verify with `git diff 26.3-dev` on those
  lines that only the surrounding 26.4 context differs

## 3. Docs

- [x] 3.1 Shorten the JEI bullet in `AGENTS.md` back to `26.3-dev`'s two lines and drop the JEI
  sentence from `.serena/memories/core.md`, which repeats `AGENTS.md`; the switch is documented
  in `gradle.properties`. Verify `grep -rn 'jei_enabled' AGENTS.md .serena/memories` prints nothing

## 4. Verification

- [x] 4.1 `./gradlew runGameTestServer` passes with JEI on the classpath
- [x] 4.2 `python3 -I src/gametest/autotest/autotest.py --dir <scratch dir> t5` passes T5.1, T5.2,
  T5.4, and T5.5
- [x] 4.3 In-game check via `./gradlew runClient`, by a human: Crusher uses open the Crushing
  category with the Crusher as catalyst; clicking a Crusher's progress arrow opens it; a fluid
  category (Distilling, Centrifugal Agitation) shows each mod fluid once, rendered with its texture;
  the Aqueoulizer `+` button fills slot 4; and an incomplete Blast Furnace offers no clickable
  progress area. Every check passed except the Aqueoulizer, which shows no `+` button; the
  maintainer accepted that as a known gap for a follow-up change. Its transfer handler registration
  is identical to `26.3-dev`'s, and whether 26.3 shows the button is unchecked
