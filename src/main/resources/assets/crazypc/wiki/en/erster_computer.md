# Your First Computer
From raw materials to your first own program.

1. **Build a computer.** You need plastic sheets, iron plates, a glass pane and a circuit board – see [Machines](maschinen) for how to get there. Place it somewhere you can reach easily.
2. **Install parts.** Sneak + right-click opens the parts window. Without processor, memory and storage drive the computer won't start.
3. **Connect power.** Any energy source with FE or RF works. In creative mode the [Creative Energy Source](kreativ) right next to it is enough.
4. **Switch it on.** A right-click opens CrazyOS. If the computer is still off, click "Power on".
5. **Start writing.** In the terminal type `edit hello.lua` – and off you go.

## Parts you need at least
@items crazypc:cpu_1 crazypc:ram_1 crazypc:hdd

The HDD is the simplest [storage drive](speicher): you craft it right at the crafting table. An SSD boots faster but needs an assembler.

A [graphics card](gpu) is not required. But it brings colors and pixel graphics – at the latest for games you'll want one.

## Your first program
Write these lines in the editor:
```lua
local name = "Steve"
print("Hello " .. name .. "!")
print("Today is day " .. os.day())
```
Save with **Ctrl+S**, then simply type `hello` in the terminal:
```shell
hello
```

> Tip: If a program hangs, **Ctrl+T** stops it.

Learn how to continue in [Lua in 5 Minutes](lua). Everything about the programming language is in [The Lua Language](sprache).
