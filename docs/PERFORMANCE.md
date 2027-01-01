# CrazyPC – performance test

**English** · [Deutsch](LEISTUNGSTEST.md)

As of 2026-12-31, development version after 0.1.0 (first test: 2026-12-28), Minecraft 26.3, NeoForge 26.3.0.113. The version for Minecraft 1.21.1 was not measured.

**Result:** the PC runs about 430 computers, 66 robots and 24 trains at the same time at a full 20 TPS. A tick takes 26 of the allowed 50 milliseconds on average. A mini PC with an Intel N150 handles the same setup as a server at 33 milliseconds, but with short stutters.

## The setup

A flat world, 512 × 512 blocks, all of it loaded all the time:

- 25 chunk anchors with 7 × 7 chunks each (1,225 chunks in total)
- 6 complete showcases (`/crazypc showcase`), each with all devices and programs of the mod
- 200 computers running nonstop, 25 each: prime numbers without a break, user interface with bars, redstone and files, network broadcasts; plus 50 each with moving graphics (20 frames per second) and with a blueprint program
- 36 robots finding their way (A*) through mazes they do not know, 12 robots placing and breaking blocks
- 24 oval tracks with 4 stations each, with a programmed automatic locomotive pulling 6 chest minecarts
- 24 computers, each controlling a level crossing, a ticket machine and a ticket gate

Counted in the finished world: 431 computers, 54 server racks, 66 robots, 1,590 monitor blocks, 1,891 conduits, 1,296 solar panels, 162 speakers and subwoofers; 7,181 functional CrazyPC blocks in total.

![Robots finding their way through the mazes](bilder/leistungstest_roboter.jpg)

## Single player on the PC

| | |
|---|---|
| Processor | AMD Ryzen 7 5700G, 8 cores, 16 threads |
| Graphics | AMD Radeon Graphics (built into the processor), 2 GB reserved |
| Memory | 16 GB, 13.5 GB of it usable by the system; 4 GB for Minecraft |
| Mainboard | Gigabyte A320M-S2H |
| Drive | Samsung SSD 970 EVO Plus 1 TB (NVMe) |
| System | Linux Mint 22.3, kernel 7.0, Mesa, OpenGL 4.6 |
| Java | 25.0.1 |
| Game | full screen 1920 × 1080, render distance 12, simulation distance 12, no VSync |
| Other mods | AppleSkin, Cloth Config, FerriteCore, Jade, JEI, Lithium, Pipez, Simple Voice Chat, Xaero's Minimap and World Map |

Everything was added step by step. All times are milliseconds per tick, 50 is the limit for 20 TPS.

| Setup | Average | 95 % | Worst value (P99) | TPS | Cores | RAM |
|---|---|---|---|---|---|---|
| Empty world | 4.5 | 5.28 | 21.4 | 20 | 1.14 | 2.2 GB |
| + 25 chunk anchors | 3.4 | 3.98 | 10.9 | 20 | 0.85 | 2.4 GB |
| + 1 showcase | 6.87 | 8.88 | 27.3 | 20 | 1.24 | 2.5 GB |
| + 6 showcases | 16.46 | 20.76 | 29.4 | 20 | 2.14 | 3.2 GB |
| + 200 computers | 24.64 | 33.17 | 42.9 | 20 | 3.38 | 3.2 GB |
| + 48 robots | 25.34 | 33.67 | 38.4 | 20 | 3.69 | 3.2 GB |
| + 24 trains | 26.56 | 34.71 | 42.8 | 20 | 3.7 | 3.2 GB |
| + 24 level crossings, ticket machines and gates = **everything** | 26.6 | 34.71 | 42.4 | 20 | 3.6 | 3.2 GB |
| everything, 5 minutes nonstop | 26.49 | 34.11 | 128.8 | 20 | 4.15 | 3.2 GB |

"Cores" is the load of the whole game, server and graphics together. RAM is all memory used by the game.

**Frame rate with everything running:** 98 FPS looking over the showcases, 427 FPS over the computer field, 517 FPS over the tracks. The processor reached 71 °C. The five-minute run had no error and no "Can't keep up" message.

## Server on the mini PC

| | |
|---|---|
| Processor | Intel N150, 4 cores, up to 3.6 GHz |
| Memory | 8 GB, 4 GB of it for the server |
| Drive | 256 GB SSD |
| System | Ubuntu 24.04.4, kernel 6.8, server in a container (Pelican panel) |
| Java | 25 |
| Mods | same as in single player |
| Also running | two small bots, about 1 % load together |

Same setup, same order. Except for the last row no player was online; only the chunk anchors kept the chunks loaded.

| Setup | Average | 95 % | Worst value (P99) | TPS | Cores | RAM |
|---|---|---|---|---|---|---|
| Empty world | 0.42 | 0.57 | 7.1 | 20 | 0.04 | 0.8 GB |
| + 25 chunk anchors | 5.97 | 7.65 | 10.0 | 20 | 0.13 | 1.1 GB |
| + 1 showcase | 10.93 | 15.22 | 61.5 | 20 | 0.83 | 1.4 GB |
| + 6 showcases | 22.85 | 34.34 | 65.5 | 20 | 1.82 | 1.6 GB |
| + 200 computers | 28.3 | 37.84 | 244.8 | 20 | 2.43 | 2.0 GB |
| + 48 robots | 29.52 | 42.21 | 56.6 | 20 | 2.43 | 2.0 GB |
| + 24 trains | 30.39 | 45.05 | 66.6 | 20 | 2.47 | 2.0 GB |
| + 24 level crossings, ticket machines and gates = **everything** | 30.55 | 45.61 | 68.7 | 20 | 2.62 | 2.0 GB |
| everything, 1 player online, 5 minutes | 33.02 | 50.12 | 263.3 | 20 | 2.58 | 2.0 GB |

On average the N150 also keeps 20 TPS. With a player online it is close to its limit: about one tick in twenty takes longer than 50 ms, and single stutters last up to 0.26 seconds. There is no room left for many players or a big modpack on top. The processor reached 68 °C. "Can't keep up" appeared once, for 2.6 seconds, while 1,024 new chunks were generated at once.

In the first test the player's PC showed 105 to 657 FPS meanwhile, because the server does the work of the computers.

## Comparison

| Everything, five minutes with one player | Ryzen 7 5700G, single player | Intel N150, server |
|---|---|---|
| Average time per tick | 26.5 ms | 33.0 ms |
| 95 % of ticks below | 34.1 ms | 50.1 ms |
| RAM | 3.2 GB (game and world) | 2.0 GB (world only) |

Programs that calculate nonstop get less processor time on the N150. They do not slow down the tick, but they finish later. How much later was not measured.

## Compared with the first test

| Everything, five minutes with one player | 2026-12-28 | 2026-12-31 |
|---|---|---|
| Ryzen 7 5700G, single player | 27.2 ms | 26.5 ms |
| Intel N150, server | 33.2 ms | 33.0 ms |

The mod is as fast as before, even with 24 more computers running new devices. The load is not exactly the same: since 0.1.0 trains drive only half as fast.

On the PC some steps differ from the first run, for example 16.5 instead of 12.1 ms with six showcases. As a check, the same setup also ran with the older mod files on the same day: 17.0 ms with the version of 2026-12-28, 17.0 ms with 0.1.0 and 16.9 ms with the new version. So the mod is not the reason. The actual reason is unknown.

The first report said 75 robots. That was a counting mistake, there were 66 back then as well.

## Measure it yourself

The tools are in both development branches: [26.3](https://github.com/Marcel1853/CrazyPC_Mod/tree/entwicklung/tools/leistung) and [1.21.1](https://github.com/Marcel1853/CrazyPC_Mod/tree/entwicklung-1.21.1/tools/leistung). All results above are from Minecraft 26.3; for 1.21.1 only the setup itself has been checked so far. The steps are described in the [German version](LEISTUNGSTEST.md#selbst-nachmessen).

The numbers are valid for this one setup and one player. Like the mod, the test, its programs and the evaluation were made by Claude Opus 5.6 (Anthropic) using Claude Code.
