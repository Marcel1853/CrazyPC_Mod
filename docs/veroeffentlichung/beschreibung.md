**English** · [Deutsch](https://github.com/Marcel1853/CrazyPC_Mod/blob/master/docs/veroeffentlichung/beschreibung.de.md)

Put a processor, memory, a drive and a graphics card into a case, connect power and switch it on. Your computer starts CrazyOS, where you write Lua programs or click them together from blueprint nodes.

| Video in English | Video in German |
| --- | --- |
| [![Video in English](https://raw.githubusercontent.com/Marcel1853/CrazyPC_Mod/master/docs/veroeffentlichung/screenshots/video_en.jpg)](https://www.youtube.com/watch?v=n-1LTMpAe60) | [![Video in German](https://raw.githubusercontent.com/Marcel1853/CrazyPC_Mod/master/docs/veroeffentlichung/screenshots/video_de.jpg)](https://www.youtube.com/watch?v=2q5qIR76G6k) |

![Blocks of the mod](https://raw.githubusercontent.com/Marcel1853/CrazyPC_Mod/master/docs/veroeffentlichung/screenshots/blocks.png)

| CrazyOS desktop | CrazyOS command center |
| --- | --- |
| ![CrazyOS desktop](https://raw.githubusercontent.com/Marcel1853/CrazyPC_Mod/master/docs/veroeffentlichung/screenshots/os_desktop.png) | ![CrazyOS command center](https://raw.githubusercontent.com/Marcel1853/CrazyPC_Mod/master/docs/veroeffentlichung/screenshots/os_command_center.png) |

| Conduits sharing one block | Network devices |
| --- | --- |
| ![Conduits sharing one block](https://raw.githubusercontent.com/Marcel1853/CrazyPC_Mod/master/docs/veroeffentlichung/screenshots/conduits.png) | ![Network devices](https://raw.githubusercontent.com/Marcel1853/CrazyPC_Mod/master/docs/veroeffentlichung/screenshots/network_devices.png) |

## What you can do
- **From raw materials to a computer:** mine tin and silver, tap resin from rubber trees and turn it all into circuit boards, chips and parts with crusher, press and assembler.
- **Smelter:** a 2 × 2 × 2 multiblock in three tiers. Tier 1 burns coal, tiers 2 and 3 run on power and smelt titanium too. One connection block takes power, items, redstone and network.
- **Computers and servers:** all-in-ones, towers and server racks with exchangeable parts. They need energy (FE), get warm and need cooling, by air or water.
- **Expansion unit:** extra slots for memory, a graphics card, sound cards, a drive and cooling.
- **CrazyOS:** editor, files, terminal, system monitor, blueprint editor and an in-game wiki. Choose from four interfaces; new computers start with the classic one, interface sticks add the others.
- **Monitors:** place monitors side by side to form large touch screens.
- **Networks:** colored network conduits, switch, router, wireless bridge, network storage and radio between dimensions.
- **Conduits:** network, energy, water, item and redstone conduits share one block.
- **Security:** network IDs keep wireless devices private, and a security block decides per player who may listen, view or use your network.
- **Robot:** drives, digs, builds, fills chests and shows faces. Program it in Lua or with blueprint nodes, extend it with modules and steer it by radio.
- **Tech armor:** a computer to wear, with modules, your own programs on an NVMe and a screen helmet that shows faces.
- **Building plans:** print schematics, place them as a hologram and let the robot build them.
- **Holograms:** a table and a projector show 3D pictures up to 16 blocks wide, drawn by your own program. The computer needs a graphics card.
- **Internet for your programs:** load pages, send data, keep connections open. Server operators decide who may use it.
- **GPS:** build ground stations and let computers, robots and tablets find their position. The in-game wiki shows the plan as a hologram.
- **Keyboards:** at the computer, over a network cable or wireless, with mouse support for your own games on big monitors.
- **Music and radio:** sound cards, radios, broadcasts and twelve kinds of speakers, from shelf speaker to stage speaker. Cones move to the music, and every speaker has its own volume, bass and treble.
- **Microphone:** stand in front of it, talk, and your voice comes out of the computer's speakers (needs Simple Voice Chat).
- **Simple Voice Chat** is supported but not required. With it you can also play songs from your own PC. Server owners can turn it off or limit it to certain players with `/crazypc voice`.
- **Settings menu:** one button in the main and pause menu for everything, for players and server owners.
- **Office and communication:** printer, fax, phone, tablet and a chat station your programs can use.
- **Doors and access:** card reader, keycards and keypad.
- **Railroad:** switch, track sensor, stop rail and signal for ordinary rails, all controlled by your program.
- **Electric trains (beta):** a locomotive to drive yourself and an automatic one you can program, in six looks with six matching train cars, plus stations, timetables, electric rails, loaders and unloaders. They can be switched off in the settings.
- **Crossings and tickets:** level crossing with barriers, ticket machine and ticket gate.
- **Create (optional, only 1.21.1):** read and control machines, displays and trains of the mod Create.
- **Serious cooling:** pumps, radiators, tanks and coolant for whole server rooms.
- **Advancements:** more than 30 of them lead you from the first tin ore to your own data center.
- **Showcase:** `/crazypc showcase` builds an exhibition with all blocks and running example programs (needs operator rights and an empty, flat area).

## Good to know
- The electric trains are still in **beta** and may change. Everything else is ready to use; a backup of your world before updating is still a good idea.
- Ores and rubber trees only appear in newly generated chunks.
- Machine recipes are listed in the in-game wiki and in JEI (optional).
- Multiplayer has been tested with two players on one server so far.
- **Internet access:** computers can download text files when a player asks for it (`import`, `pastebin`, `wget`, `http.get`). Only Pastebin and GitHub are allowed by default, over https and read-only. CrazyPC adds no telemetry. Server owners can turn this off or change the list in the config.
- **Performance:** in a test, almost 400 computers and 75 robots ran at the same time at 20 TPS, on a Ryzen 7 5700G and, with short stutters, on a small Intel N150 server (development version for 26.3). All numbers: [performance test](https://github.com/Marcel1853/CrazyPC_Mod/blob/master/docs/PERFORMANCE.md).
- **AI disclosure:** large parts of the code, textures, models and texts were created with AI (Claude Opus 5.6 by Anthropic, using Claude Code), directed and tested by the author.
- Contains the MP3 decoder JLayer (LGPL) as a separate, unmodified library.

## Versions
| Minecraft | NeoForge | Java |
|---|---|---|
| 26.3 | 26.3.0.113 or newer | 25 |
| 1.21.1 | 21.1.80 or newer | 21 |

Both versions have the same features and are developed side by side. The only differences: the rubber wood shelf exists only in 26.3, because Minecraft 1.21.1 has no shelves yet, and the support for Create only in 1.21.1. Download the file for your Minecraft version and install it on client and server.
