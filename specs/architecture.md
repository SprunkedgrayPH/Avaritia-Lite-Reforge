# Entropy: technical design

- **Last Word** deals a custom damage type, `entropy:last_word`, tagged to bypass every defence. Going through normal damage keeps loot, XP and advancements working. If something still survives, health is set to 0 directly. The ender dragon is the exception: it keeps 1 health during its death flight, so it is left to finish.
- **Unmaker and unbreakable blocks:** the game reports zero mining progress for bedrock, so a survival player can never finish breaking it. `LeftClickBlock` is handled on the server instead. That event fires before the game's reach check, so the handler checks reach itself.
- **Unmaker 9x9x9** runs from `onBlockStartBreak` and fires the normal break event per block, so land-claim mods can refuse. Items that appear in the area in the same tick (chest contents, popped-off torches) are swept into the Remnant.
- **Remnant** stores amounts as integers beside each stack, because a saved stack count is a single byte.
- **Redshift** arrows divide speed out of the vanilla damage formula so only distance counts. They disappear on hitting a block or after 10 seconds.
- **Stillness** uses Forge's `Entity.canUpdate(false)`, which stops the server ticking an entity. That flag is saved with the world, so `Freezer` also thaws on load, on death (a corpse must tick to disappear) and on timeout. Motion is zeroed while frozen because the client keeps simulating.
- **Tests** are Forge game tests in `src/test`, so they are not in the released jar.
