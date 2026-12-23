# Redstone
Switch lamps, open doors, trigger traps: the computer reads and sets redstone signals on all six sides.

```lua
rs.setOutput("back", true)           -- signal on
print(rs.getInput("left"))           -- true or false
rs.setAnalogOutput("top", 7)         -- strength 0 to 15
print(rs.getAnalogInput("front"))
```
`rs` is just short for `redstone` – both work.

## Waiting for signals
```lua
while true do
  os.pullEvent("redstone")
  if rs.getInput("left") then
    print("Someone pressed the button!")
  end
end
```

> Tip: In the terminal the command `redstone` shows all sides at a glance.
