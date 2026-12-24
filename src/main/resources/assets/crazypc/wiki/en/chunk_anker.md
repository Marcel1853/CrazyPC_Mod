# Chunk Anchor and Data Bunker
The **chunk anchor** keeps **1 to 49 chunks** around it loaded – even when no player is nearby. Machines, computers and radio devices keep running there.

@items crazypc:chunk_anchor

## Operation
- Needs a **running computer**: right next to it or connected by network conduit. Without one it switches off.
- Needs a lot of [power](strom): **60 FE/t per chunk** (9 chunks = 540 FE/t, 49 chunks = 2940 FE/t). Without power it switches off.
- The computer itself has to stand in a selected chunk, otherwise everything stops once no player is nearby.
- While running, the core and lamps glow and a grid of 3 × 3 fields floats above it.
- Right-click opens the window: click chunks on the map, pick a size, switch it on and off.
- With Lua: `peripheral.find("chunk_anchor")`, then for example `setRadius(2)`, `setChunk(1, 0, true)`, `setEnabled(false)` or `getStatus()`.

> Note: The chunk anchor **cannot be crafted**. It only exists in the data bunker.

## The data bunker
An abandoned CrazyPC bunker, rare in **plains, forests, taigas and meadows** of the Overworld. On top stands a small concrete house with the stump of a radio mast – below it lie three levels:

| Level | What's there |
|---|---|
| 1 – Server hall | rows of gutted server racks, control desk, zombie spawner |
| 2 – Technical | old cooling plant, tanks, flooded area, storage room, skeleton spawner |
| 3 – Vault | vault door (button next to it), two cave spider spawners, the loot chest in an iron-bar cage |

With some luck **(15 %) the vault chest contains the chunk anchor**, plus one or two computer parts and materials. The barrels in the storage room hold odds and ends.
Sometimes there is a floppy disk, USB stick or HDD with a **ready-made program** among it; the item shows its name. You only find out whether it keeps its promise when you start it – it never breaks anything. Really good programs like `radiosender` (see [ui](ui)) are extremely rare: you may never find one in your world.

> Tip: Most devices in the bunker are just empty shells – you have to build useful tech yourself.
