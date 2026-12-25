# PortableContainers — Agent Specs

PaperMC 26.3 plugin (Java 25, Gradle Kotlin DSL), package `dev.huey.portableContainers`.
Players shift + right click a chest / copper chest (all variants) / barrel with both hands empty to pick it up.
Carried containers stack on the head as `ItemDisplay` passengers; more containers means slower movement.
Right click any block with both hands empty while carrying to put the last picked-up container down.

## Build
No wrapper script is checked in. Use any Gradle 9.x with a Java 25 JDK: `gradle build`.

## Code style
- 2-space indentation. Self-documenting code; comment only non-obvious logic.
- Everything `public`.
- Never pass the plugin through constructors; use `PortableContainers.inst`.
- Managers are static fields on `PortableContainers`: `configManager`, `translationsManager`, `carryManager`, `eventsManager`.
- No `SHOUTING_SNAKE_CASE`; constants are camelCase (`defaultLocale`).
- Abbreviations: player -> `pl`, event -> `ev`.
- **Managers** (`managers/`): long names, instance classes, hold the heavy logic.
- **Utils** (`utils/`): short names, `final`, private constructor, static methods delegating to managers (`Trans.$()` -> `translationsManager.get()`).
- **Bases**: abstract classes for future extension.
- Translation keys use kebab-case (`container.picked-up`).

## Architecture
| Class | Role |
| --- | --- |
| `ConfigManager` | Saves/loads `config.yml`. Getters: `getLocale`, `getMaxContainers`, `getSlownessPerContainer`, `reload()`. |
| `TranslationsManager` | Loads `lang/<locale>.yml` (bundled `en-us` is the fallback), parses MiniMessage. Missing key -> raw key as text. |
| `Trans` | `Trans.$("key", TagResolver...)` -> `Component`. |
| `CarryManager` | Carry state and logic: pick up, put down, head-stack displays, slowness, drop-all. |
| `Carry` | Static util over `CarryManager`. |
| `EventsManager` | Bukkit listener: interact (pick up / put down), quit, death, teleport. |

## Behaviour rules
- Only the main-hand interact event is handled, and both hands must be empty.
- Shift + right click on a container picks it up (limited by `max-containers`); any other right click on a block while carrying puts down the last one.
  Consequence: a carrying player can't open containers by right click.
- A carried container is an `ItemStack` with `BlockStateMeta`, so contents and custom name are kept.
  The live inventory is cleared before the block is removed so nothing drops.
- Put down: block placed against the clicked face (or in the clicked block if replaceable), facing the player. Chests connect to a single same-type, same-facing neighbour like vanilla unless the player is sneaking. Refused if the spot is occupied or overlaps the player.
- Carried containers are saved in the player's PersistentDataContainer (`carried-containers`, serialized items) on every change. On quit / plugin disable the displays and slowness are removed; on join (and plugin enable) they are restored. Containers are never dropped on logout. On death they drop as marked items (`dropped-container`, unlimited lifetime, invulnerable, hoppers ignore them); a player who picks one up carries it on their head again instead of receiving the item, if under `max-containers`.
- Head-stack `ItemDisplay`s are non-persistent passengers of the player; `CarryManager.refresh(pl)` rebuilds them (also after teleports).
- Slowness is a `MOVEMENT_SPEED` modifier (key `carry-slowness`, `MULTIPLY_SCALAR_1`), capped at -90%.

## Not handled yet
Region protection (no break/place events fired), trapped chests, hoppers/redstone interaction with carried containers.
