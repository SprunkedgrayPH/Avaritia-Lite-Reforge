# Avaritia Lite Reforge

Avaritia's endgame, rebuilt with a pet black hole, for Minecraft 1.16.5 (Forge 36.2.42). What it does: [specs/spec.md](specs/spec.md). How it works: [specs/architecture.md](specs/architecture.md). Uses the original Avaritia's art under its MIT License, but is not affiliated with it or its ports; credits are in [THIRD_PARTY.md](THIRD_PARTY.md).

## Play

1. Install [Forge 1.16.5 (36.2.42)](https://files.minecraftforge.net/net/minecraftforge/forge/index_1.16.5.html).
2. Put `avaritia-<version>.jar` in the `mods` folder (macOS: `~/Library/Application Support/minecraft/mods`). Remove any old `avaritia_reforge-*.jar` or `entropy-*.jar`.
3. Optional: for cheaper recipes and faster machines, start the game once, then set `grind = "LITE"` in `config/avaritia-common.toml`.
4. Start the Forge profile. Everything is in the **Avaritia** creative tab.

## Develop

Needs Java 17 to build. Point `JAVA_HOME` at it if it isn't the default. Gradle fetches the Java 8 that the game runs on.

```bash
./gradlew build                        # build/libs/avaritia-<version>.jar (ignore the -unobfuscated one)
./gradlew runClient                    # start the game with the mod
./gradlew runTestData        # run the in-game tests
SCREENSHOTS=1 ./gradlew runTestClient  # save pictures of the mod to run/screenshots, then quit
```

If the screenshot run waits on the welcome screen, set `onboardAccessibility:false` in `run/options.txt`.

## Layout

- `src/main/java/reforge` - the mod; `client` holds rendering and screens
- `src/main/resources/assets` - textures, models, names, the starfield shader
- `src/main/resources/data` - recipes, block drops and tags
- `src/test` - in-game tests, their empty arena, and the screenshot helper
