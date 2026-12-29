# Entropy

Endgame tools from the heat death of the universe, for Minecraft 1.20.1 (Forge 47.4.32). What it does: [specs/spec.md](specs/spec.md). How it works: [specs/architecture.md](specs/architecture.md).

## Play

1. Install [Forge 1.20.1 (47.4.32)](https://files.minecraftforge.net/net/minecraftforge/forge/index_1.20.1.html).
2. Put `entropy-<version>.jar` in the `mods` folder (macOS: `~/Library/Application Support/minecraft/mods`).
3. Start the Forge profile. The tools are in the **Entropy** creative tab.

## Develop

Needs Java 17. Point `JAVA_HOME` at it if it isn't the default.

```bash
./gradlew build                  # build/libs/entropy-<version>.jar (ignore the -unobfuscated one)
./gradlew runClient              # start the game with the mod
./gradlew runTestGameTestServer  # run the in-game tests
```

## Layout

- `src/main/java/entropy` - the mod; `client` holds rendering
- `src/main/resources/assets` - textures, models, names
- `src/main/resources/data` - recipes, damage type and its tags
- `src/test` - in-game tests and their empty arena
