# CrazyPC

**English** · [Deutsch](README.de.md)

Real computers for Minecraft: put a processor, memory, a drive and a graphics card into a case, connect power and program it in Lua or with visual blueprint nodes.

> **Made with AI.** Large parts of the code, textures, models, texts and demo programs were generated with **Claude Opus 5.6** by Anthropic, using Claude Code. Ideas, direction and testing in the game: Marcel1853.

| Video in English | Video in German |
| --- | --- |
| [![Video in English](docs/veroeffentlichung/screenshots/video_en.jpg)](https://www.youtube.com/watch?v=n-1LTMpAe60) | [![Video in German](docs/veroeffentlichung/screenshots/video_de.jpg)](https://www.youtube.com/watch?v=2q5qIR76G6k) |

![Blocks](docs/veroeffentlichung/screenshots/blocks.png)

## What is in it
- **Computers and servers** with exchangeable parts, energy (FE), heat and cooling by air or water
- **CrazyOS** with editor, files, terminal, blueprint editor and in-game wiki, in four interface styles
- **Monitors** that join into large touch screens, with pixel graphics
- **Networks**: colored conduits, switch, router, wireless bridge, network storage, radio
- **Devices for programs**: printer, phone, tablet, chat station, sensor station, power meter, card reader, keypad and more
- **Robot** that drives, digs, builds and shows faces, programmed in Lua or with blueprint nodes and steered by radio
- **Tech armor** with modules, your own programs and a screen helmet that shows faces
- **Building plans**: print schematics, place them as a hologram, let the robot build them
- **GPS** ground stations for computers, robots and tablets
- **Keyboards** at the computer, over a cable or wireless, with mouse support for your own games
- **Railroad**: switch, track sensor, stop rail and signal for ordinary rails, all controlled by your program
- **Electric trains** (beta, can be switched off in the settings): a locomotive to drive yourself and an automatic one that runs your own `train.lua`, in six looks with six train cars, with stations, timetables, train control, cart loaders and powered rails
- **Level crossing and tickets**: barriers, ticket machine and ticket gate
- **Create** (optional, only 1.21.1): read and control its machines, displays and trains
- **From ore to computer**: tin, silver, rubber trees, crusher, press and assembler
- **Smelter**: a 2 × 2 × 2 multiblock in three tiers, smelts up to six stacks at once

![Robots](docs/veroeffentlichung/galerie/11_robots.jpg)

![Smelter tiers](docs/bilder/schmelzofen.png)

## See everything at once: the showcase
One command builds an exhibition with all blocks, all parts, 24 running computers and a data center:

```
/crazypc showcase
```

- Stand on flat ground first. **Whatever stands there is replaced**; the command only asks first if there are filled chests or devices from mods. It needs 81 × 165 blocks and goes **north** from you. A superflat creative world is ideal.
- You need cheats or operator rights.
- `/crazypc showcase remove confirm` removes it again, **including everything you built or stored there**.

The programs are meant as examples to learn from: a flappy-bird-style game, Four in a Row, a Mandelbrot viewer, weather station, picture printer, chat robot, railroad control and more. Every computer has its program as an editable file on its own drive. They are also on floppy disks at the entrance. A few of them can be found in the data bunker, too.

## Requirements
| Minecraft | NeoForge | Java |
|---|---|---|
| **26.3** | 26.3.0.113 or newer | 25 |
| **1.21.1** | 21.1.80 or newer | 21 |

Both versions have the same features; only the rubber wood shelf is missing in 1.21.1, because that Minecraft version has no shelves, and the support for Create exists only there. Install the matching file on client and server. JEI and Simple Voice Chat are supported but optional.

The electric trains are still in **beta**. Back up your world before updating. Ores and rubber trees only appear in newly generated chunks.

## Performance
In a test, almost 400 computers, 75 robots and 24 trains ran at the same time at 20 TPS: 27 ms per tick on a Ryzen 7 5700G, 33 ms with short stutters on a small Intel N150 server. Measured with the development version for Minecraft 26.3. See the [performance test](docs/PERFORMANCE.md) for all numbers.

## Building
```
./gradlew build
```
The mod file ends up in `build/libs`. Each Minecraft version has its own branch; the one for 1.21.1 is called `1.21.1`. `./gradlew runGameTestServer` runs the automated tests.

## For mod developers
Other mods can add programming languages, Lua libraries, programs and commands for any block, modpacks can use KubeJS scripts. See the [guide](docs/MOD_API.md) and the [example mod](docs/beispiel-mod).

## Example: connect Minecraft and your browser
[CrazyPC live](examples/web-live/README.md) shows what programs can do with the internet: switch lamps from the browser, draw together, play the piano, fetch the weather. The internet feature arrives with the next version after 0.2.0.

[Hologram examples](examples/hologram/README.md) are small programs for the Hologram Table and Hologram Projector: a solar system, a clock and live readings. They also need the next version.

## License
All rights reserved, see [LICENSE](LICENSE). Contains the MP3 decoder JLayer (LGPL) as a separate, unmodified library.
