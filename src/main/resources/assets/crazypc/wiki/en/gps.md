# GPS Ground Station
With a GPS station your computers and your [tablet](tablet) know **where they are**. The station is a big build: a floor of 7 × 7 blocks, a mast and a turning dish on top.

## Blueprint as a hologram
Press a button, look at the ground and **right-click**. The blueprint then stands see-through in the world and you build it up. Only you can see it. Red means: a wrong block is in the way.

@plan gps

- **Step by step** only shows the next layer and tells you what is still missing.
- **Show everything** shows the whole station.
- Sneak + right-click cancels placing.

## Parts
| Part | Amount | Where |
|---|---|---|
| GPS Foundation | 48 | floor, 7 × 7 blocks |
| GPS Connection Block | 1 | in the floor, **anywhere** |
| GPS Control Desk | 1 | on the floor, **anywhere** there is room |
| Atomic Clock | 1 | on the centre of the floor |
| Signal Amplifier | 1 or 2 | above the atomic clock |
| Power Rail | 7 | above the second amplifier |
| GPS Mast Part | 52 | four legs and three rings of cross braces |
| Rotary Head | 1 | on top of the power rail |
| Dish Segment | 37 | one layer above the rotary head |

@items crazypc:gps_foundation crazypc:gps_port crazypc:gps_console crazypc:gps_clock crazypc:gps_amplifier crazypc:gps_rail crazypc:gps_mast crazypc:gps_head crazypc:gps_segment

You can **climb** the upright mast parts.

> Tip: Signal amplifiers and power rails stack by themselves. Right-click anywhere on the column or on the mast next to it, and the next piece goes on top, already facing the right way. If you only use one amplifier, an eighth power rail fills the free spot.

## Power and data
Both only go through the **connection block**. It replaces any foundation block, even at a corner, and takes [conduits](leitungen) from every side: from the side, from above and from below.

| State | Power |
|---|---|
| Atomic clock warming up (5 minutes, 2½ with two amplifiers) | 300 FE/t |
| Station running | 120 FE/t + 40 per amplifier |

If the power fails, the atomic clock cools down again. The **sky** above the dish must be open, except in the Nether and the End where it doesn't matter. As long as the station has power, its area stays loaded.

## Transmitting
The station itself does not transmit. It passes its signal through the data cable to a computer, and the computer sends it:
1. Connect the connection block to a [computer](computer) with a **data cable**.
2. Place a [radio device](funk) at the computer, for example a radio mast.
3. Type `gps send` on the computer. The program shows all stations on the cable and transmits as long as it runs.

With `gps send autostart` it starts on its own when the computer turns on.

Several stations may share one computer, or each gets its own. The computer must be in a loaded area. Right next to the station that is always the case, further away a [chunk anchor](chunk_anker) helps.

## Range and accuracy
The signal reaches the **entire world**, no matter which radio device is at the computer. **Nether and End** count separately: if you want GPS there, build stations there. The more stations you receive, the more accurate the position:

| Stations received | Accuracy |
|---|---|
| 1 | up to 50 blocks off |
| 2 | up to 10 blocks off |
| 3 or more | exact to the block |

## Who receives it?
What counts is the **network ID** of the radio device that transmits. Your radio devices have your own by default. Then these receive it:
- your tablet,
- computers and [robots](roboter) with a radio device of the same network ID,
- the computer on the cable, even without transmitting.

If the transmitting radio device is set to “Open network to everyone”, everyone receives it, even without a radio device.

## In a program
```lua
local x, y, z, accuracy = gps.locate()
if x then
  print("I am at " .. x .. " " .. y .. " " .. z)
  print("At most " .. accuracy .. " blocks off")
else
  print("No reception")
end
```
In the [Blueprint editor](blueprint) the node is called **Position (GPS)**. With the tablet in your hand, your position is shown above the hotbar.

`gps` alone shows the position in the terminal. To transmit yourself: `gps.broadcast(true)`.

A computer at the connection block can also watch the station:
```lua
local s = peripheral.find("gps_station")
print(s.getStatus(), s.getWarmth() .. " %")
for block, n in pairs(s.getMissing()) do print(n, block) end
```
