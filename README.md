# Avaritia Lite Reforge

Avaritia's endgame, rebuilt with a pet black hole, for Minecraft 1.20.1 (Forge 47.4.32). What it does: [specs/spec.md](specs/spec.md). How it works: [specs/architecture.md](specs/architecture.md). Uses the original Avaritia's art under its MIT License, but is not affiliated with it or its ports; credits are in [THIRD_PARTY.md](THIRD_PARTY.md).

## Play

1. Install [Forge 1.20.1 (47.4.32)](https://files.minecraftforge.net/net/minecraftforge/forge/index_1.20.1.html).
2. Put `avaritia_reforge-<version>.jar` in the `mods` folder (macOS: `~/Library/Application Support/minecraft/mods`). Remove any old `entropy-*.jar`.
3. Optional: for cheaper recipes and faster machines, start the game once, then set `grind = "LITE"` in `config/avaritia_reforge-common.toml`.
4. Start the Forge profile. Everything is in the **Avaritia Lite Reforge** creative tab.

## Develop

Needs Java 17. Point `JAVA_HOME` at it if it isn't the default.

```bash
./gradlew build                        # build/libs/avaritia_reforge-<version>.jar (ignore the -unobfuscated one)
./gradlew runClient                    # start the game with the mod
./gradlew runTestGameTestServer        # run the in-game tests
SCREENSHOTS=1 ./gradlew runTestClient  # save pictures of the mod to run/screenshots, then quit
```

If the screenshot run waits on the welcome screen, set `onboardAccessibility:false` in `run/options.txt`.

## Layout

- `src/main/java/reforge` - the mod; `client` holds rendering and screens
- `src/main/resources/assets` - textures, models, names, the starfield shader
- `src/main/resources/data` - recipes, block drops, damage type and tags
- `src/test` - in-game tests, their empty arena, and the screenshot helper
