# Avaritia Lite Reforge: product spec

An absurd-endgame mod. The starting point is meant to look and feel exactly like Avaritia, using its original art. Our own ideas go on top; the first is the pet black hole.

## The look

The sword, bow, armor and Matter Cluster show a moving starfield. Infinity tools and ingots shimmer through the rainbow. In the inventory, singularities, the catalyst, Infinity Ingots and the Endest Pearl have a dark halo, and neutronium a noisy one. Infinity names are red, and the sword's damage reads "Infinity" in moving rainbow letters. Machines face whoever placed them.

## Crafting

Nine crafting tables make a Compressed Crafting Table, and nine of those a Double Compressed one. Surrounded by Crystal Matrix Ingots, that becomes the **Extreme Crafting Table**: a 9x9 grid that keeps its contents when closed. One player can use it at a time.

Materials: Diamond Lattice, Crystal Matrix, Neutronium (pile, nugget, ingot, block), Record Fragment, Infinity Catalyst, Infinity (ingot, block).

Everything can be made in survival. The path is: Neutron Collector, Neutronium, Neutronium Compressor, singularities, Infinity Catalyst, Infinity Ingot, tools and armor. The catalyst takes one of each singularity, an Ultimate Stew, Cosmic Meatballs, an Endest Pearl, a Record Fragment and an Emerald Block.

## Machines

Hoppers can fill and empty both. Breaking one drops everything inside.

- **Neutron Collector:** makes a Pile of Neutrons every 5 seconds from nothing, and stops at a full stack. 81 piles make a Neutronium Ingot.
- **Neutronium Compressor:** swallows one block a tick until it has enough for a singularity. It sticks to one material until that singularity is done.

| Singularity | Blocks needed |
|---|---|
| Iron, Copper, Redstone, Nether Quartz, Amethyst | 64 |
| Golden, Lapis | 48 |
| Diamond, Emerald | 16 |
| Netherite | 2 |

## Tools

Infinity tools never break and don't burn in lava.

| Tool | What it does |
|---|---|
| **Sword of the Cosmos** | Kills any living thing in one hit, ignoring armor, shields, totems and invulnerability. Spares players in creative or spectator mode and respects the server's PvP setting and mods that protect players or areas. |
| **World Breaker** (pickaxe) | Breaks any block instantly, bedrock included. Unbreakable blocks drop themselves. Sneak + right-click switches between single-block and 9x9x9 mode. |
| **Planet Eater** (shovel) | Digs instantly. Sneak + right-click switches between single-block and 9x9x9 mode. |
| **Nature's Ruin** (axe) | Fells the whole tree, leaves included. Sneak to chop one log. |
| **Hoe of the Green Earth** | Tills 9x9. Sneak to make the crops in that field grow. |
| **Longbow of the Heavens** | Hold right-click: it draws and fires by itself, with no arrows. Where a shot lands on a block, 35 more arrows rain down. |
| **Skullfire Sword** | Sets targets on fire. Skeletons it kills drop a wither skeleton skull. Not an Infinity tool, so it wears out. |

**Matter Cluster:** mining many blocks at once packs all drops, chest contents included, into a Matter Cluster. Right-click unpacks it into the inventory; whatever doesn't fit stays inside. Very large hauls make more than one, and shulker boxes drop loose. Liquids and command blocks are left alone.

## Armor

A full set of Infinity armor stops all damage except the Sword of the Cosmos. Each piece also works alone:

| Piece | What it does |
|---|---|
| **Helmet** | Never hungry, never out of air |
| **Breastplate** | Flight, with wings, and no harmful effects |
| **Pants** | Puts out fire |
| **Boots** | Faster and higher jumps |

## Food and the Endest Pearl

- **Ultimate Stew** and **Cosmic Meatballs** fill the whole hunger bar and give 15 seconds of Regeneration II or Strength II.
- **Endest Pearl:** opens a black hole where it lands. It grows to 10 blocks wide in about 9 seconds, pulls in everything within 20 blocks, eats weak blocks, then explodes. It hurts its thrower too. Turning the `mobGriefing` game rule off protects blocks.

## Pet black hole

Our own idea. It is crafted from an Endest Pearl, Neutronium Ingots and Crying Obsidian. Right-click lets it out, and it follows its owner. Only the owner can touch it.

- **Feeding:** it eats only what its owner throws, so mined blocks, loot and items dropped on death are safe. It grows from 0.2 to 3.2 blocks wide.
- **Hunting:** once it has eaten 512 items it also eats monsters, stronger ones as it grows. Named monsters are safe.
- **Reward:** every 1024 items it spits out a random singularity.
- **Overfeeding:** it digests 5 items a second. With more than 512 in its belly it flickers and collapses after 10 seconds, opening the same black hole as an Endest Pearl. Petting it (right-click with an empty hand) calms it in time. After a collapse the pet is gone.
- **Carrying:** sneak + right-click with an empty hand picks it up, and it keeps its size.
