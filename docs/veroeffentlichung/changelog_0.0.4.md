## 0.0.4 (Alpha)

For Minecraft 26.3 and 1.21.1 (NeoForge). Both have the same features.

**Please note when updating**
- Radios, wireless bridges and other wireless devices now have a network ID. Only devices with the same ID hear each other, and every player starts with an ID of their own. Existing devices join the network of their owner.
- Wireless bridges and network storage now need energy.
- Computers now belong to the player who places them. In a network with a security block, computers of players without permission stay disconnected.
- `/crazypc sound` is gone. All settings are now in the new settings menu.

**New: robot**
- Drives, digs, places blocks, fills chests, fights with a sword or axe and shows faces, including your own
- Runs `robot.lua` from a floppy disk, USB stick or hard drive, written in Lua or with blueprint nodes
- Modules for radio, battery, chunk loading and a sensor; remote control from any computer with a radio
- Ready-made programs for tunnels and trees
- Acts on behalf of its owner, so security blocks, spawn protection and claims apply

**New: GPS**
- Ground station made of foundation, mast, atomic clock, amplifiers and dish. Connect a computer with a radio and run `gps send`
- One, two or three stations locate you to within 50, 10 or 0 blocks, anywhere in the same dimension
- The in-game wiki projects the building plan into the world as a hologram

**New: typing and playing**
- Connect a keyboard to its computer over a network cable
- Wireless keyboard: sneak and right-click a computer to bind it, then type from up to 32 blocks away
- Use the mouse on expandable monitors while typing: point, click, drag and scroll. New event `monitor_move`
- Left Alt lets you walk around for a moment without leaving typing mode

**New: settings and security**
- Settings menu in the main and pause menu, for players and server owners, effective without a restart
- Security block with four levels per player: blocked, listen, view, use
- Security cards let you add players who are offline

**Better**
- The phone shows with two bars who is talking
- Power rails and amplifiers can be stacked with a click
- Devices copied with `/clone` get their own network name

This mod is made with AI: Claude Opus 5.6 by Anthropic, using Claude Code.

Known limits: ores and rubber trees only appear in new chunks; multiplayer has had little testing by real players so far.
