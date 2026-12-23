# Autostart
Should a program start right when the computer is switched on – say a clock on the monitor? Then call it `startup.lua`.

## Where the computer looks
1. `startup.lua` or `startup` on the computer
2. `disk/startup.lua` or `disk/startup` on a medium in the [drive](laufwerk)

The first program it finds is started.

## Example
```lua
-- startup.lua
shell.run("monitor", "right", "clock")
```

> Tip: A USB stick with `startup.lua` is handy for setting up several computers the same way: plug in, restart, done.
