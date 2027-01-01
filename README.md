# Avaritia Lite Reforge

Avaritia's endgame, rebuilt with a pet black hole, for Minecraft 26.4.1 (NeoForge 26.4.1.12-beta). What it does: [specs/spec.md](specs/spec.md). How it works: [specs/architecture.md](specs/architecture.md). Uses the original Avaritia's art under its MIT License, but is not affiliated with it or its ports; credits are in [THIRD_PARTY.md](THIRD_PARTY.md).

## Play

1. Install [NeoForge](https://neoforged.net) 26.4.1.12-beta or newer for Minecraft 26.4.1.
2. Put `avaritia-neoforge-26.4.1-<version>.jar` in the `mods` folder (macOS: `~/Library/Application Support/minecraft/mods`).
3. Optional: for cheaper recipes and faster machines, start the game once, then set `grind = "LITE"` in `config/avaritia-common.toml`.
4. Start the NeoForge profile. Everything is in the **Avaritia** creative tab.

## Develop

Needs Java 25. Point `JAVA_HOME` at it if it isn't the default.

```bash
./gradlew build                        # build/libs/avaritia-neoforge-26.4.1-<version>.jar
./gradlew runClient                    # start the game with the mod
./gradlew runGameTestServer            # run the in-game tests
SCREENSHOTS=1 ./gradlew runClient      # save pictures of the mod to run/screenshots, then quit
```

If the screenshot run waits on the welcome screen, set `onboardAccessibility:false` in `run/options.txt`.

## Layout

- `src/main/java/reforge` - the mod; `client` holds rendering and screens
- `src/main/resources/assets` - textures, models, names, the starfield shader
- `src/main/resources/data` - recipes, block drops, damage type and tags
- `src/test` - in-game tests, their empty arena, and the screenshot helper
