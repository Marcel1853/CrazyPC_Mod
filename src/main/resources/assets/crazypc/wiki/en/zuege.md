# Electric Trains (Beta)
A battery-powered locomotive that pulls minecarts. Drive it yourself or let your program drive.

@items crazypc:locomotive crazypc:auto_locomotive crazypc:wagon crazypc:coupler crazypc:station_rail crazypc:electric_rail crazypc:fast_rail crazypc:train_control crazypc:cart_loader crazypc:cart_unloader

> Note: Trains are still in **beta** and may change. If you don't want them, switch them off in the [settings](einstellungen) under “Trains (Beta)”.

## Your first train
1. Lay rails and place the **locomotive** on them. Its front points where you look.
2. Place **train cars** or minecarts right behind it, without a gap.
3. Click the locomotive with the **coupler**. Up to 12 cars are then firmly linked.
4. Get in: **W** drives forward, **S** brakes and drives backwards. Without a key the train slowly rolls to a stop.

Sneak + right-click with the coupler splits the train: on the locomotive everything, on a minecart from that minecart on. Sneak + right-click the locomotive with an empty hand to see speed and battery. When you break the locomotive, the item keeps its name and charge.

## Choosing a look
Locomotives and train cars come in six shapes. Hold the item and **right-click the air**: click a shape in the window or press 1 to 6. Without the window, use **sneak + mouse wheel**. Then place it on the rail as usual. When you break it, the item keeps its shape.

| Locomotive | Matching car |
|---|---|
| Box | Boxcar |
| Freight Engine | Container Car |
| Flatbed Engine | Flatcar |
| Steam Engine | Coal Car |
| Retro Diesel | Passenger Car |
| Snowplow | Service Car |

All locomotives are equally fast, and you can mix everything.

## Train cars
Every car holds as much as a large chest, right-click opens it. The **passenger car** seats two: right-click to get in, sneak + right-click to open its cargo space. You can still attach normal minecarts and chest minecarts.

## Power
The battery holds 200,000 FE. More minecarts and more speed need more power. It charges on the **station rail**, which you connect to a power cable.

If an **electric rail** reaches a powered station rail without a gap, the locomotive also charges while driving, up to 256 rails away. The **high-speed rail** does the same and allows 12 instead of 6 blocks per second (43 instead of 22 km/h). On normal rails the locomotive runs on battery only.

## Station
Right-click the station rail to give the station a name. The locomotive stops with its center exactly on this rail. Station rails are always level.

## Train control
Right-click opens the window: pick a train, pick a destination, start. You only see your own locomotives, in the same dimension and while they are loaded. Next to the computer or on a [network cable](leitungen), your program controls it.

| Function | Effect |
|---|---|
| `getTrains()`, `getTrain(train)` | locomotives with `name`, `x`, `y`, `z`, `speed`, `energy`, `state`, `station`, `target`, `wagons` |
| `getStations()` | stations with `name`, `x`, `y`, `z`, `energy` and `train` |
| `sendTo(train, station, percent)` | drive to the station, speed 5 to 100 percent |
| `drive(train, "forward", percent)` | drive until the track ends; `"back"` = backwards |
| `stop(train)` | stop and clear the timetable |
| `setTimetable(train, list)` | timetable that repeats forever |
| `shuttle(train, seconds, percent)` | visit all stations |
| `send(train, text)` | message to the program of the automatic locomotive |
| `couple(train)`, `uncouple(train, keep)` | couple and uncouple |
| `setName(train, name)` | rename the locomotive |

With only one locomotive, `train` may be `nil`. To try things out, use the program `zug`: `zug to Mine`, `zug plan`, `zug stop`.

## The automatic locomotive
It has no seat and drives **by itself** as soon as it has power: it stops at every station, waits a moment, drives on and turns around at the end of the track. Right-click opens its window. There you set the stop per station, couple minecarts, stop it or open the program.

### Write your own program
1. Write a program on a computer and save it as `train.lua` on a storage medium.
2. Insert it into the locomotive in the window **Open program** and press **Start**.
3. **Logs** shows what your program prints.

From then on only your program drives:
```lua
train.couple()
while true do
  train.goTo("Mine")
  repeat
    sleep(1)
    local cargo, full = train.getCargo()
    print(full .. " % full")
  until full == 100
  train.goTo("Storage", 50)
  sleep(20)
end
```

| Function | Effect |
|---|---|
| `train.goTo(station, percent)` | drive there and wait for the arrival; otherwise `false` and the reason |
| `train.drive(percent)`, `train.stop()` | drive until the track ends; negative = backwards |
| `train.shuttle(seconds, percent)` | visit all stations |
| `train.setTimetable(list, percent)` | timetable as on the train control |
| `train.getInfo()` | everything at once, like `getTrain()` |
| `train.getState()`, `getStation()`, `getTarget()`, `getEnergy()` | single values |
| `train.getStations()` | all stations |
| `train.getCargo()` | cargo of all minecarts and how full they are, in percent |
| `train.couple()`, `train.uncouple(keep)` | couple and uncouple |
| `train.setName(name)`, `train.tab(name)` | rename, another tab in the logs |
| `train.send(text)` | message to your train controls |

The locomotive and a computer talk through the train control: `train.send(text)` raises `train_message` there with train and text, `send(train, text)` on the train control raises `train_message` with the text on the locomotive. If the program stops with an error, the locomotive stops too.

## Timetable
This train shuttles between mine and storage:
```lua
local z = peripheral.find("train_control")
z.setTimetable("Coal train", {
  {station = "Mine", wait = "full"},
  {station = "Storage", wait = "empty"},
})
```
`wait` is a number of seconds, `"full"` (all chest minecarts full) or `"empty"` (all empty). The timetable lives in the locomotive and keeps running when the computer is off.

## Switches and obstacles
The locomotive does not search for a route. It follows the track the way the [switches](eisenbahn) are set: **wrong switch, wrong way.** When the track ends, it turns around once. If its destination is not there either, it reports `train_stuck` and stops.

- It brakes in time for other minecarts and trains on the track.
- At a [stop rail](eisenbahn) that is set to stop, it waits for `send()`.
- [Signals](eisenbahn) are only a display.

| Event | Values |
|---|---|
| `train_arrived` | train, station |
| `train_departed` | train, station, only with a timetable |
| `train_stuck` | train, destination |
| `train_message` | train, text |

## Cart loader and cart unloader
Both stand next to the track with the chute facing the chest minecart or train car. When one stops there, they move up to 40 items per second. The **cart loader** fills the minecart from its stock, the **cart unloader** empties it. Hoppers and [item pipes](leitungen) fit both. A program turns them off with `setEnabled(false)`.

The first minecart stands about one and a half blocks behind the locomotive, each further one another one and a half blocks back. With train cars it is just under two blocks each, measured from center to center.

## Long distances
The train stands still in areas that are not loaded. Right-click the locomotive with a **Chunk Loader Module** (from the [robot](roboter)) and it keeps exactly the chunks loaded that the train is in, plus the short piece of track right in front of it. The rest of the line stays unloaded, and crops and monsters rest even near the train. This lasts as long as the locomotive is on its way or its own program is running. This counts towards your chunk loader limit.
