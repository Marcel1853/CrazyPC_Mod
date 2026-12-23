# Peripherals
Everything you place next to the computer that it can control is called a peripheral: [monitors](monitor), [drives](laufwerk) and [speakers](lautsprecher). Devices further away are attached via the [network](netzwerk) – they are then called e.g. `monitor_0` instead of `top`.

## What is attached where?
```lua
for _, side in ipairs(peripheral.getNames()) do
  print(side .. ": " .. peripheral.getType(side))
end
```

## Using a device
```lua
local mon = peripheral.wrap("top")
mon.write("Hello from above!")

local box = peripheral.find("speaker")
box.playNote("bell")
```

## The functions
| Function | Effect |
|---|---|
| `getNames()` | all occupied sides and devices on the network |
| `getType(side)` | e.g. `"monitor"`, `"drive"`, `"speaker"` |
| `wrap(side)` | table with the device's functions |
| `find(type)` | the first device of this type |
| `getMethods(side)` | which functions the device has |
| `call(side, name, …)` | call a function directly |
