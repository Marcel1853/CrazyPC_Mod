# Network
With network conduits you connect devices that don't stand right next to each other. A computer then reaches monitors, drives and speakers at the other end of the room – and can talk to other computers.

@items crazypc:network_cable_white crazypc:network_cable_lime crazypc:network_cable_orange crazypc:cable_adapter

## Colors separate networks
Same color, same network. A red and a blue conduit don't connect to each other, even if they lie in the same bundle. That way you build several separate networks side by side.

> Tip: Give every area of your base its own color, for example red for storage management and green for the farm.

## Changing the color
If a red conduit should go on in black in the next room, use the **color adapter**:
1. Lay the red conduit up to the wall and continue with the black one right in the next block.
2. Click the end of either conduit with the color adapter.

From then on both are one network. The adapter needs no power. Sneak + right-click with a color adapter takes it out again.

To join several colors, switch them one by one or let only certain things through, use a [switch or router](netzwerkgeraete).

## Devices on the network
Devices on the conduit get a fixed name like `monitor_0`, `drive_2` or `speaker_1`. You use them exactly like devices right next to the computer:

```lua
for _, name in ipairs(peripheral.getNames()) do
  print(name .. ": " .. peripheral.getType(name))
end

local mon = peripheral.wrap("monitor_0")
mon.write("Hello over the network!")
```

> Note: The [graphics card](gpu) also counts monitors on the conduit. Without a graphics card a computer drives only one monitor.

## Computers talk to each other
Computers on the same network send each other messages – more under [network – Messages](network).

```lua
network.broadcast("Hello everyone!")
local from, text = network.receive()
print(from .. " says: " .. text)
```
