# CrazyPC – performance test

**English** · [Deutsch](LEISTUNGSTEST.md)

As of 2026-12-28, development version after 0.0.4 (with electric trains), Minecraft 26.3, NeoForge 26.3.0.113. The version for Minecraft 1.21.1 was not measured.

**Result:** the PC runs almost 400 computers, 75 robots and 24 trains at the same time at a full 20 TPS. A tick takes 27 of the allowed 50 milliseconds on average. A mini PC with an Intel N150 handles the same setup as a server at 33 milliseconds, but with short stutters.

## The setup

A flat world, 512 × 512 blocks, all of it loaded all the time:

- 25 chunk anchors with 7 × 7 chunks each (1,225 chunks in total)
- 6 complete showcases (`/crazypc showcase`), each with all devices and programs of the mod
- 200 computers running nonstop, 25 each: prime numbers without a break, user interface with bars, redstone and files, network broadcasts; plus 50 each with moving graphics (20 frames per second) and with a blueprint program
- 36 robots finding their way (A*) through mazes they do not know, 12 robots placing and breaking blocks
- 24 oval tracks with 4 stations each, with a programmed automatic locomotive pulling 6 chest minecarts

Counted in the finished world: 397 computers, 54 server racks, 75 robots, 1,566 monitor blocks, 1,891 conduits, 1,296 solar panels, 162 speakers and subwoofers; 6,992 functional CrazyPC blocks in total.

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
| Empty world | 4.04 | 5.09 | 10.3 | 20 | 1.4 | 2.2 GB |
| + 25 chunk anchors | 3.41 | 4.4 | 13.8 | 20 | 1.34 | 2.2 GB |
| + 1 showcase | 5.4 | 7.23 | 16.3 | 20 | 1.92 | 2.3 GB |
| + 6 showcases | 12.08 | 15.63 | 25.3 | 20 | 2.63 | 3.2 GB |
| + 200 computers | 22.52 | 29.29 | 35.4 | 20 | 4.05 | 3.2 GB |
| + 48 robots | 22.73 | 29.28 | 35.9 | 20 | 4.26 | 3.2 GB |
| + 24 trains = **everything** | 26.78 | 33.89 | 121.9 | 20 | 4.25 | 3.2 GB |
| everything, 5 minutes nonstop | 27.15 | 34.88 | 130.9 | 20 | 3.69 | 3.2 GB |

"Cores" is the load of the whole game, server and graphics together. RAM is all memory used by the game.

**Frame rate with everything running:** 89 FPS looking over the showcases, 429 FPS over the computer field, 551 FPS over the tracks. The processor reached 69 °C. The five-minute run had no error and no "Can't keep up" message.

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
| Empty world | 0.63 | 0.85 | 7.6 | 20 | 0.06 | 0.9 GB |
| + 25 chunk anchors | 6.25 | 7.47 | 97.5 | 20 | 0.16 | 1.2 GB |
| + 1 showcase | 10.08 | 14.5 | 34.2 | 20 | 0.8 | 1.3 GB |
| + 6 showcases | 21.65 | 33.21 | 54.0 | 20 | 2.14 | 1.6 GB |
| + 200 computers | 26.81 | 42.6 | 212.1 | 20 | 2.73 | 1.6 GB |
| + 48 robots | 28.28 | 46.62 | 76.2 | 20 | 2.36 | 1.6 GB |
| + 24 trains = **everything** | 28.56 | 44.53 | 78.2 | 20 | 2.98 | 1.6 GB |
| everything, 1 player online, 5 minutes | 33.17 | 51.09 | 198.0 | 20 | 2.84 | 1.7 GB |

On average the N150 also keeps 20 TPS. With a player online it is close to its limit: about one tick in twenty takes longer than 50 ms, and single stutters last up to 0.2 seconds. There is no room left for many players or a big modpack on top. The processor reached 69 °C. "Can't keep up" appeared once, for 2.5 seconds, while 1,024 new chunks were generated at once.

The player's PC showed 105 to 657 FPS meanwhile, because the server does the work of the computers.

## Comparison

| Everything, five minutes with one player | Ryzen 7 5700G, single player | Intel N150, server |
|---|---|---|
| Average time per tick | 27.2 ms | 33.2 ms |
| 95 % of ticks below | 34.9 ms | 51.1 ms |
| RAM | 3.2 GB (game and world) | 1.7 GB (world only) |

Programs that calculate nonstop get less processor time on the N150. They do not slow down the tick, but they finish later. How much later was not measured.

## Measure it yourself

The tools are in the branch [`entwicklung`](https://github.com/Marcel1853/CrazyPC_Mod/tree/entwicklung/tools/leistung), because the setup needs the electric trains. The steps are described in the [German version](LEISTUNGSTEST.md#selbst-nachmessen).

The numbers are valid for this one setup and one player. Like the mod, the test, its programs and the evaluation were made by Claude Opus 5.6 (Anthropic) using Claude Code.
