# Laying Conduits
You lay water, power, items, redstone and network like in Ender IO: several lines share one block and run neatly side by side. Up to **4 lines** fit into one block. Every kind has the same fixed place everywhere, even when it lies alone – so runs, corners and branches always continue straight. The lines are dark tubes with a stripe: blue for water, orange for power, teal for items, red slashes for redstone, and the conduit color for network.

@items crazypc:network_cable_red crazypc:network_cable_blue crazypc:water_pipe crazypc:item_pipe crazypc:redstone_conduit crazypc:wrench crazypc:facade crazypc:conduit_upgrade_1

## How it works
1. Take a conduit in your hand and click a block. A conduit bundle appears there.
2. If you click the bundle with another line, it is simply added.
3. Lines connect by themselves to neighboring bundles and to devices next to them. At devices you see a connector plate with a small box for each line.
4. Where several lines turn or branch off, there is a dark box.

## The fixed places
| Place | Line |
|---|---|
| 1 | Water conduit **or** redstone conduit |
| 2 | Power conduit |
| 3 | Network conduit white, orange, magenta, light blue, yellow, lime, pink, grey |
| 4 | Network conduit light grey, cyan, purple, blue, brown, green, red, black **or** the item conduit |

So one network conduit from each colour group fits into a block – for example lime and red, but not lime and yellow.

## Removing lines
| Action | Effect |
|---|---|
| Sneak + right-click with a line | place the line next to it, also at devices with a window |
| Sneak + right-click with the wrench | take out the line you are aiming at |
| Break it (left-click) | only the outlined line drops out |

## Setting up connectors
Right-click a connector with the **wrench** (or an empty hand) to open its window. Every line has its own tab there.

| Line | Switches |
|---|---|
| Power conduit, item conduit, water conduit at a tank | **Insert** (into the device) and **extract** (out of the device) |
| Redstone conduit | **Send signal** (to the device) and **read signal** (from the device) |
| Network conduit, water conduit at pump, radiator, computer | **Connected** on or off |

The arrow on the box shows the direction. With both switches off, the line is disconnected from this device.

| Setting | Effect |
|---|---|
| **Redstone** (every line except the redstone conduit) | *always on*, only *with signal* or only *without signal*. The signal has to reach the conduit block with this connector, from outside or through the redstone conduit in the same block. |
| **Distribution** (items, water) | which target comes first when extracting: *in turn*, *nearest*, *farthest* or *random* |
| **Filter** (items, water) | up to 9 items; *only these* or *all except*. For water, click with a full bucket. The item is not used up. |
| **Upgrade** (items, water) | conduit upgrade I, II or III at the extracting connector: 4, 16 or 64 times the amount |
| **Upgrade** (power) | one conduit upgrade at one connector makes the whole [power network](stromnetz) 1.5, 2 or 3 times as fast |

> Tip: This way you cut single devices off the network without relaying the line.

## Moving items
The **item conduit** connects to anything with an inventory: chests, furnaces, hoppers and machines from other mods.
1. Connect the inventories with the conduit. At first every connector is set to **insert**.
2. Open the connector at the chest to take from, switch **extract** on and **insert** off.
3. The conduit moves up to **16 items per second** per extracting connector and hands them out in turn.

A connector set to both makes the chest a buffer: it takes what fits nowhere else and fills the targets. The side you connect matters – a furnace takes ingredients from the top, fuel from the side and gives results at the bottom.

## Pumping from tank to tank
Connect both tanks with the water conduit and set the connector at the full tank to **extract only**. Then **1 bucket per second** flows into the other tanks, including tanks and machines from other mods. If every connector is set to both, nothing flows – so a cooling loop is left alone.

## Passing on redstone
The **redstone conduit** carries a signal any distance without losing strength. The strongest signal going in anywhere applies to the whole network. It connects by itself to levers, dust, lamps, doors, pistons, computers and other redstone blocks.
- For other blocks, such as stone or machines from other mods, click the side of the block next to the conduit with the **wrench**.
- Dust and ordinary blocks pass their signal to the conduit 1 weaker. This keeps it from feeding itself.
- If it shares a block with other lines, its signal switches their connectors set to *with signal* or *without signal*.

### Switching separately with a mini PC
A **mini PC** in the connector of the redstone conduit belongs to the computer alone. This way you trigger exactly one crafter in a whole row, all on the same conduit.
1. Run a network cable to the computer through the same conduit block.
2. Click the connector with the wrench and put the mini PC into the green slot.

```lua
local r = peripheral.find("redstone_conduit")
r.setName("crafter_1", "Planks")
r.pulse("Planks")                -- short signal, only here
r.setOutput("redstone_lamp_1", true)  -- on until you switch it off
print(r.getInput("lever_1"))     -- signal from the block
```

| Function | Effect |
|---|---|
| `getPlaces()` | all connectors: `{name, block, input, output, canInput, canOutput}` |
| `setName("crafter_1", "Planks")` | a name of your own |
| `setOutput(name, on)`, `setAnalogOutput(name, strength)` | signal on, off or with strength 0 to 15 |
| `pulse(name[, seconds])` | short signal, 0.1 seconds by default |
| `getInput(name)`, `getAnalogInput(name)` | signal from the block |
| `getOutput(name)`, `getAnalogOutput(name)` | what is being sent right now |

- When switching, `"*"` for all or a list like `{"crafter_1", "crafter_2"}` works instead of a name.
- When an input changes, the event `redstone` arrives with the device name.
- Connectors **without** a mini PC keep using the shared signal of the conduit.

## Hiding conduits
A **facade** makes conduits look like a normal block. You can walk on it, too.

| Action | Effect |
|---|---|
| Sneak + right-click a block with the facade | copies its look, the block stays |
| Right-click conduits with the facade | covers them |
| Break the facade | removes only the facade, the conduits stay |

All full blocks without a window of their own work, including grass blocks. Behind glass you still see the conduits.

While you hold the **wrench**, all facades become invisible and you see the conduits. Sneak + right-click the air switches between all conduits and just one kind, for example power only. Then you cannot break the others by accident.

## Which lines are there?
| Line | Purpose |
|---|---|
| Network conduit (16 colors) | connects computers, servers and devices – see [Network](netzwerk) |
| Water conduit | connects pump, radiator, water block and tank – see [Water Cooling](wasserkuehlung) |
| Item conduit | brings items from chest to chest or machine |
| Redstone conduit | brings a redstone signal to lamps, doors, computers and machines |
| Power conduit | brings power to computers, racks and pumps – see [Power Conduit](stromnetz) |

You recolor conduits with dye: one conduit and one dye, or eight conduits around one dye.
