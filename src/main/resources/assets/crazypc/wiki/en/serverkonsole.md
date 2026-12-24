# Server Console
Once you have many servers, you control them from one place. The control comes in two tiers:

| | Server Console | Holo Control Table |
|---|---|---|
| Look | rack with a pulled-out console drawer | base with a floating hologram |
| Servers in the list | up to 16 | all |
| Power | 10 FE/t + 1 per server | 30 FE/t + 1 per server |
| Buttons "Alle an" / "Alle aus" (all on/off) | – | yes |
| Lua `startAll`, `stopAll`, `runAll` | – | yes |

@items crazypc:server_console crazypc:holo_console

## Setting up
Connect the console with a **network conduit** to the same network as your [server racks](server) and computers. A rack, a computer or a second console right next to it connects without a conduit. Right-click opens the overview.

The console passes the network on: one conduit in on one side, another out on a different side. Different conduit colours stay separate.

It also needs **power**. Without power the window stays dark and commands do nothing. The servers keep running and the network stays connected.

## The overview
One row for every computer and every blade in the network:

| Column | Meaning |
|---|---|
| Dot | green = running, grey = off, red = crashed |
| Load | processor load |
| Temp. | temperature – yellow from 60 °C, red from 80 °C |
| Drop | blue = coolant flowing, yellow = water block without water |

Top right: how many servers are running and their average load. Scroll with the mouse wheel.

## Buttons
- **On / Off** – start or shut down the server
- **Neu** – reboot
- **>_** – open the server's console, **no matter how far away the rack is**, as long as you stand at the console (8 blocks)

## Lua
A computer in the same network finds the console as peripheral `server_console`:

```lua
local k = peripheral.find("server_console")
for _, s in ipairs(k.list()) do
  print(s.id, s.label, s.on, s.cpu .. " %", s.temperature .. " °C", s.water)
end
k.start(12)              -- start server 12
k.stop(12)               -- shut down
k.reboot(12)             -- reboot
k.run(12, "backup")      -- run a program on server 12 (must be running)

-- Holo Control Table only: return the count
k.startAll()
k.stopAll()
k.runAll("update")       -- distribute a program to all running servers
```

`list()` returns per server: `id`, `label`, `on`, `state` ("off", "running", "crashed"), `cpu` (percent), `temperature`, `water` ("none", "dry", "flowing") and `blade` (blade in a rack). You can't start or stop your own computer.

For power: `isPowered()`, `getEnergy()`, `getEnergyCapacity()` and `getEnergyUsage()` (FE/t). Without power `list()` is empty.
