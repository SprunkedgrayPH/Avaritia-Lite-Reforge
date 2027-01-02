# Avaritia Lite Reforge

Avaritia's endgame, rebuilt with a pet black hole, for Minecraft 1.21.11 (Fabric). What it does: [specs/spec.md](specs/spec.md). How it works: [specs/architecture.md](specs/architecture.md). Uses the original Avaritia's art under its MIT License, but is not affiliated with it or its ports; credits are in [THIRD_PARTY.md](THIRD_PARTY.md).

## Play

1. Install [Fabric Loader](https://fabricmc.net/use/installer/) for Minecraft 1.21.11.
2. Put `avaritia-fabric-1.21.11-<version>.jar` and [Fabric API](https://modrinth.com/mod/fabric-api) for 1.21.11 in the `mods` folder (macOS: `~/Library/Application Support/minecraft/mods`).
3. Optional: for cheaper recipes and faster machines, start the game once, then set `grind = "LITE"` in `config/avaritia-common.toml`.
4. Start the Fabric profile. Everything is in the **Avaritia** creative tab.

## Develop

Gradle needs Java 25: point `JAVA_HOME` at it if it isn't the default. The game itself runs on Java 21, which Gradle finds or downloads.

```bash
./gradlew build                       # build/libs/avaritia-fabric-1.21.11-<version>.jar
./gradlew runClient                   # start the game with the mod
./gradlew runGametest                 # run the in-game tests
./gradlew runJarGametest              # the same with the finished jar
SCREENSHOTS=1 ./gradlew runJarClient  # save pictures of the mod to run/screenshots, then quit
```

If the screenshot run waits on the welcome screen, set `onboardAccessibility:false` in `run/options.txt`.

## Layout

- `src/main/java/reforge` - the mod; `client` holds rendering and screens, `mixin` the places where Fabric has no event of its own
- `src/main/resources/assets` - textures, models, names, the starfield shader
- `src/main/resources/data` - recipes, block drops, damage type and tags
- `src/test` - in-game tests, their empty arena, and the screenshot helper
