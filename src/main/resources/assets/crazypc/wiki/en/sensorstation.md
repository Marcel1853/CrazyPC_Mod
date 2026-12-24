# Sensor Station
Weather, time of day, players, animals and ores: the station tells your computer what is going on around it.

@items crazypc:sensor_station

Right-click opens the window: it shows the readings, and you set the range for players there.

## Weather and surroundings
| Function | Result |
|---|---|
| `getWeather()` | `"clear"`, `"rain"` or `"thunder"` |
| `getTime()`, `isDay()` | time of day from 0 to 23999, is it bright? |
| `getMoon()` | moon phase as name and number |
| `getBiome()`, `getDimension()` | biome and world |
| `getLight()` | light from lamps and from the sky |

## Who is there?
- `getPlayers([range])` returns `{name, x, y, z, distance}` per player, counted from the station.
- `getEntities([range][, kind])` returns animals, monsters and items. The kind is `"animal"`, `"monster"`, `"item"` or a name like `"minecraft:cow"`.
- `setWatchRange(range)` sets when the events `player_enter` and `player_leave` arrive. It starts at 16 blocks.

```lua
while true do
  local event, player = os.pullEvent()
  if event == "player_enter" then print(player .. " is here") end
  if event == "player_leave" then print(player .. " is gone") end
end
```

> Note: The station sees at most 64 blocks far. It doesn't notice invisible players and spectators.

## Searching blocks
```lua
local s = peripheral.find("sensor_station")
local ores, count = s.scan(8, "#c:ores")
print(count .. " ores found")
if ores[1] then print(ores[1].name, ores[1].x, ores[1].y, ores[1].z) end
```
The range goes up to **10 blocks**, the nearest results come first. Afterwards the station needs a break of 3 seconds and uses more power during that time: 10 FE/t for every block of range. Instead of `#c:ores` you can use a single block like `"minecraft:diamond_ore"`.
