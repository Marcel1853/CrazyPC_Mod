## 0.0.2 (Alpha)

For Minecraft 26.3 and 1.21.1 (NeoForge). Both have the same features.

**Please note when updating**
- Ender transmitters now send to one world each, chosen by the item inside: blaze rod for the Nether, ender pearl for the End, grass block for the Overworld. Ender pearls no longer reach the Overworld.
- The demo programs are no longer on every computer. You find them in the showcase and on disks in the data bunker.

**New**
- World Shard: right-click it in any world, including modded ones, and an ender transmitter can send there. Its tooltip shows the target world
- Heat Generator and Void Generator: power from lava, fire and magma, or from the open void below. No fuel needed
- Booting takes as long as the drive needs, with its own sounds, and CrazyOS has its own boot screen
- A broken version of each type of computer part, and a rare hard drive crash with a restart
- Creative computer and creative parts
- One more advancement
- Two large Lua pages in the in-game wiki, and web links in it open your browser after asking. The wiki is also online: https://github.com/Marcel1853/CrazyPC_Mod/wiki

**For mod and modpack authors**
- Mod API: add programming languages by file extension, with editor colours, and add commands for blocks of any mod. Guide and example mod: https://github.com/Marcel1853/CrazyPC_Mod/blob/master/docs/MOD_API.md
- KubeJS: server scripts can use the `CrazyPC` object (tested on 1.21.1; for 26.3 there was no KubeJS to test with yet)
- Data packs can give every world its own item for the ender transmitter

**Fixed**
- Replies in the Ender network no longer use fuel for worlds they do not need to reach
- `/crazypc showcase` replaces blocks that are in the way
- Pasting replaces a selected file name

This mod is made with AI: Claude Opus 5.6 by Anthropic, using Claude Code.

Known limits: ores and rubber trees only appear in new chunks; multiplayer has only been tested automatically.
