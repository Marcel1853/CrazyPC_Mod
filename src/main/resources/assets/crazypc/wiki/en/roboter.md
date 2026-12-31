# Robot
It drives block by block, up and down as well, and it has a face too. Write a [program](lua), insert it, and it does exactly what the program says.

@items crazypc:robot crazypc:robot_battery crazypc:robot_radio crazypc:robot_chunks crazypc:robot_sensor

## Getting started
1. Put a storage medium into a [drive](laufwerk) next to a [computer](computer): floppy disk, USB stick, HDD, SSD or NVMe.
2. Type `edit disk/robot.lua` there and write the program. For example:
```lua
print("Here we go!")
robot.forward()
robot.turnRight()
```
3. Place the robot and charge it. A [power cable](stromnetz) or a power cell right next to it is enough.
4. **Right-click** opens its window. Insert the medium at the bottom left and press **Start**.

**Stop** halts it. Taking out the medium does the same. Processor and memory are built in, there is no CrazyOS on it.

## Logs
Everything the program outputs with `print` goes into the logs. The window already shows the last line, the **Logs** button shows the rest. Scroll back with the mouse wheel. You cannot type anything there.

Your program can open more tabs, up to six including “Log”:
```lua
local actions = robot.tab("Action Log")
for i = 1, 5 do
  if robot.forward() then
    actions.print("Block " .. i .. " done")
  end
end
print("Finished")
```
A tab can do everything [term](term) can, so colors and fixed positions work too: `actions.setTextColor(colors.lime)`. It is 52 characters wide and 17 lines high. After the program ends, the logs stay until the next start.

## What goes where
Left and right are always seen from the robot. The window shows it from above, the arrow points forward.

| Slot | What fits |
|---|---|
| left and right | tool or module |
| back | module |
| bottom left | storage medium with `robot.lua` |
| bottom right at the robot | [building plan](drucker) |
| 16 slots | everything else |

The tool hangs visibly at its side. Modules:

| Module | Effect |
|---|---|
| Battery Module | 60,000 FE more storage per module |
| Robot Radio Module | radio to computers, tablets and other robots, 128 blocks per module |
| Chunk Loader Module | keeps 3 × 3 chunks around it loaded, even on the move |
| Sensor Module | finds blocks, animals and monsters |

## Ready-made programs
Put a medium into the drive of a computer and copy a program onto it:

| Command | What the robot does then |
|---|---|
| `roboter new tunnel` | digs a tunnel, comes back and empties itself into the chest |
| `roboter new tree` | plants saplings, fells the trees and puts the wood into the chest |
| `roboter new radio` | can be remote-controlled and sends data back |
| `roboter new build` | builds the inserted building plan |

For the tunnel and the tree farm it stands with its back right in front of a chest. The tree needs a block of dirt in front of it. The settings are at the top of each file, for example the length of the tunnel. Of course you may change everything.

> The tree farm fells straight trunks such as birch and spruce. The branches of big oaks stay.

## Power
| What | Cost |
|---|---|
| one block | 40 FE |
| one turn | 10 FE |
| mining a block or attacking | 60 FE |
| placing, picking up or using a chest | 10 FE |
| placing from a building plan | 30 FE per block |
| searching for blocks | 20 FE per block of range |
| Robot Radio Module | 5 FE/t per module |
| Chunk Loader Module | 10 FE/t |

A running program uses a little power on top. Fully charged it holds 100,000 FE. When the battery is almost empty, its face gets tired.

## Driving
```lua
for i = 1, 5 do
  local ok, reason = robot.forward()
  if not ok then
    print(reason)
    break
  end
end
robot.turnRight()
```
There are `forward`, `back`, `up`, `down`, `turnLeft` and `turnRight`. They all wait until it has arrived. If it does not work you get `false` and the reason. `robot.isFree("front")` asks beforehand, also with `"back"`, `"up"` and `"down"`.

It drives through grass and water. It stops in front of blocks, players and animals, and where the world is not loaded.

## Mining and placing
```lua
robot.select(1)
while robot.dig() do
  robot.forward()
  robot.place("back")
end
```
`robot.dig()` mines the block in front of it, `robot.place()` places one from the selected slot. Both also take `"back"`, `"up"` and `"down"`.

- It picks the faster of its two tools on its own. The tool wears out and breaks at some point, enchantments work just like for you.
- If its tool would drop nothing, it leaves the block alone. It manages dirt and wood without a tool.
- Drops go into its slots. When everything is full, they stay on the ground.
- `robot.inspect()` tells you beforehand what is there: `robot.inspect("up").name`.

## Chests and items
```lua
robot.select(1)
local n, reason = robot.put("front")
if n then print("Stored " .. n) else print(reason) end
```
| Command | What it does |
|---|---|
| `robot.put("front", 16)` | puts up to 16 items from the selected slot into the chest |
| `robot.take("up", 16)` | takes up to 16 items from the chest |
| `robot.take("up", 16, "stone")` | takes only stone |
| `robot.drop()` | throws the selected slot onto the ground in front |
| `robot.collect()` | picks up everything lying around it |

Without a number it is up to 64. All of them return how many it really was, otherwise `false` and the reason. This also works with machines and other storage. As with [conduits](leitungen), the side it stands at matters there.

## Attacking
```lua
while true do
  if not robot.attack() then sleep(1) end
end
```
`robot.attack()` hits the animal or monster in front of it, also with `"back"`, `"up"` and `"down"`. It needs a sword or an axe on its left or right. With both it uses the one that deals more damage per second. After a hit it winds up for as long as you would.

- It leaves players, tamed animals and everything with a name tag alone.
- The weapon wears out, the loot goes into its slots.

## Remote control
1. Give the robot a **radio module** and start the `radio` program on it (see above).
2. Your computer needs a [radio device](funk). With the [tablet](tablet) it also works on the go.
3. Type `roboter drive` on the computer. The keys are shown on the screen.

If there are several robots, add the number: `roboter drive 12`. When you press a key, the robot takes **one** step and reports whether it worked.

It only listens to devices with your **network ID**. You can also set a key at the top of the file and add it on the computer: `roboter drive 12 secret`.

The range counts at the sender. To answer from far away, the robot needs several radio modules, or an antenna in between.

## Sending data back
`roboter status` asks the robot for power, used slots, facing and position. While you control it, it also reports on its own every 10 seconds. Set how often with `melden` at the top of the file.

It only knows its position with [GPS](gps). A computer must transmit the signal of a station for that, otherwise it stays unknown.

In your own programs you send whatever you like. On the robot:
```lua
enet.open()
while true do
  enet.broadcast(robot.getStatus(), "position")
  sleep(10)
end
```
On the computer:
```lua
enet.open()
while true do
  local from, s = enet.receive("position")
  print(from, s.energy, s.x, s.y, s.z)
end
```
Messages that arrive while it drives or works are not lost. Your program gets them afterwards. More at [enet](enet).

## Searching
```lua
local ores = robot.scan(8, "#c:ores")
if ores and ores[1] then
  local e = ores[1]
  print(e.name, e.front, e.right, e.up)
end
```
With the **sensor module**, `robot.scan` finds blocks up to 8 away, the nearest first. `front`, `right` and `up` tell how many blocks it is forward, right and up, negative numbers point the other way. `robot.getEntities(16, "monster")` finds monsters, with `"animal"` it is animals and with `"item"` items lying around. It does not reveal players.

## Building from a plan
1. [Print a building plan](drucker), hold it in your hand and pin the hologram with a right-click.
2. Put a chest with the material next to the site and the robot in front of it, facing the chest. A power cable or power cell next to it recharges it in between.
3. Put the plan into the robot, into the blue slot at the bottom right. The sheet knows what belongs where.
4. Copy the program onto its medium with `roboter new build` and press **Start**.

The program is simple and slow on purpose. It builds layer by layer from bottom to top and fetches supplies from the chest. If material is missing, it skips those blocks and tells you at the end what was missing. Add it and start again, then it catches up. If something is already built above a gap, it tries from the sides and from below. If it cannot reach a spot at all, the position is in the tab “Problems”.

Your own program can be faster:
```lua
local plan = robot.getPlan()
print(plan.name, plan.width, plan.height, plan.length)
for _, b in ipairs(robot.getPlanLayer(1)) do
  print(b.x, b.z, b.displayName)
end
local ok, reason = robot.build("down")
if not ok then print(reason) end
```
- `robot.getPlan()` also tells where the robot is: `x`, `y` and `z` count from 1 inside the plan. `x` grows to the east, `z` to the south.
- `robot.getPlanLayer(1)` returns what is still missing in the lowest layer. The material is in `items`: `b.items["minecraft:stone"]`. This way you can connect your own storage.
- `robot.build("down")` places the block that belongs there, correctly rotated, with material from all slots. `robot.build("down", 2)` reaches two blocks.

It uses real material. Blocks that only exist in creative mode are skipped.

## Staying awake on the way
With the **chunk loader module** it keeps driving where no player is around. It only works while the program runs and there is power, and counts as one device towards your chunk loader limit. If the limit is reached, the logs say so.

## With Blueprint
The [Blueprint editor](blueprint) has nodes for the robot and for radio. Save the plan on the medium as `robot`, and it becomes the `robot.lua`.

## Where it may not work
The robot acts on behalf of whoever placed it. What you may not do there, it may not do either:
- mine devices in someone else's [protected network](sicherheit)
- work inside the server's spawn protection
- build, mine, use chests or drive in on other people's claims, if the server has a mod for that

## Slots and equipment
```lua
robot.select(1)
local item = robot.getItem()
if item then print(item.displayName, item.count) end
robot.equip("left")
```
`robot.equip` swaps the selected slot with an equipment slot: `"left"`, `"right"` or `"back"`.

## Faces
Normally the robot picks its face on its own. You can also choose it:

| Name | Face |
|---|---|
| `auto` | it decides on its own |
| `normal` | ready |
| `work` | working |
| `tired` | tired |
| `error` | error |
| `off` | dark |

```lua
robot.face("work")
```

## Your own faces
Your own face consists of lines. Each character is one pixel: `0` to `f` are the colors as in [painting](malen), a space stays transparent. **26 × 22 pixels** fit, smaller pictures end up in the middle.

```lua
local open = {
  " 33      33 ",
  " 33      33 ",
  " 33      33 ",
  "            ",
  " 3        3 ",
  "  33333333  ",
}
local closed = {
  "            ",
  "            ",
  " 33      33 ",
  "            ",
  " 3        3 ",
  "  33333333  ",
}
while true do
  robot.face(open)
  sleep(2)
  robot.face(closed)
  sleep(0.2)
end
```
Add other shades after it: `robot.face(open, {["3"] = 0xFF66CC})`. A picture from `paintutils.loadImage` works too. When the program ends, the robot forgets your own face.

## Good to know
- After loading the world, a running program starts from the beginning. Use [fs](fs) to write to the medium whatever it should remember.
- If the program stops with an error, the robot shows the error face. The reason is in the logs.
- Your program reaches devices next to the robot just like on a computer, see [Peripherals](peripherie).
- If it would leave the loaded area, it stops at the edge. The chunk loader module or a [chunk anchor](chunk_anker) helps.
- When you break it, everything inside drops out.
