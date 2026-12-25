# PortableContainers

Pick up chests, copper chests and barrels **with their contents**, stack them on your head, and carry them wherever you go. The more you carry, the slower you move.

No commands, no GUI, no items to craft. Everything is done with your bare hands.

<!-- SCREENSHOT: add a screenshot or GIF of a player carrying a stack of containers here -->
![Screenshot](screenshot.png)

## How to use

| Action | Result |
| --- | --- |
| **Shift + right click** a container with both hands empty | Pick it up onto your head |
| **Right click** a block with both hands empty while carrying | Put down the last container you picked up |
| **Sneak** while putting down a chest | Place it as a single chest instead of connecting it to a neighbour |

Supported containers: chests, all copper chests (every oxidation stage, waxed or not) and barrels.

## Features

- **Contents are kept.** Items and custom names travel with the container, and nothing drops on the ground.
- **Stack them up.** Carried containers are displayed on your head and are sized to their real models, so they stack with no gaps. Each one sits at a slightly different angle.
- **Heavier is slower.** Every container you carry slows you down. The limit and the slowness are both configurable.
- **Chests connect like vanilla.** Put a chest down next to another one and they form a double chest. Sneak to keep it single.
- **Safe across logouts.** Log off and your containers disappear from the world, then reappear on your head when you rejoin. They survive server restarts and crashes too.
- **Death drops them.** If you die, your containers drop where you died. They never despawn and can't be destroyed. Whoever walks over one picks it straight back onto their head.

## Configuration

`plugins/PortableContainers/config.yml`

```yaml
# Language file to use, loaded from plugins/PortableContainers/lang/<locale>.yml
locale: en-us

# How many containers a player can carry at once
max-containers: 5

# Fraction of walking speed lost per carried container (0.1 = 10%)
slowness-per-container: 0.1
```

Slowness is capped at 90% no matter how high you set it.

## Translations

Messages are stored in `plugins/PortableContainers/lang/<locale>.yml` and use [MiniMessage](https://docs.advntr.dev/minimessage/format.html) formatting. `en-us` is bundled.

To add a language, copy `lang/en-us.yml` to `lang/<your-locale>.yml`, translate it, and set `locale` in `config.yml`. Any key missing from your file falls back to the English text.

```yaml
container:
  picked-up: "<green>Picked up <container>."
  put-down: "<yellow>Put down <container>."
  limit-reached: "<red>You can't carry any more containers."
```

`<container>` is replaced with the container's name, in the player's own client language.

## Requirements

- Paper 26.3
- Java 25

## Good to know

- While carrying, a right click on any block with empty hands puts a container down. That includes right clicking a chest, so put your containers down before opening one.
- Region and claim protection plugins are not consulted when picking up or placing containers. Take that into account on servers that rely on them.
- Trapped chests and ender chests are not supported.

## Building from source

```
gradle build
```

The plugin jar is written to `build/libs/`.

## Author

Made by zHueyz.
