# Network
With network cables you connect devices that don't stand right next to each other. A computer then reaches monitors, drives and speakers at the other end of the room – and can talk to other computers.

@items crazypc:network_cable_white crazypc:network_cable_lime crazypc:network_cable_orange

## Colors separate networks
Same color, same network. A red and a blue cable don't connect to each other, even if they lie in the same bundle. That way you build several separate networks side by side.

> Tip: Give every area of your base its own color, for example red for storage management and green for the farm.

You can join colors with a [switch or router](netzwerkgeraete).

## Devices on the network
Devices on the cable get a fixed name like `monitor_0`, `drive_2` or `speaker_1`. You use them exactly like devices right next to the computer:

```lua
for _, name in ipairs(peripheral.getNames()) do
  print(name .. ": " .. peripheral.getType(name))
end

local mon = peripheral.wrap("monitor_0")
mon.write("Hello over the cable!")
```

> Note: The [graphics card](gpu) also counts monitors on the cable. Without a graphics card a computer drives only one monitor.

## Computers talk to each other
Computers on the same network send each other messages – more under [network – Messages](network).

```lua
network.broadcast("Hello everyone!")
local from, text = network.receive()
print(from .. " says: " .. text)
```
