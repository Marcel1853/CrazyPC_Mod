# Terminal Commands
These programs come with every computer. Just type the name and press Enter.

## Type faster
While you type, the matching suggestion appears in **gray** behind the cursor: first commands you have entered before, then programs, files and folders.

| Key | Effect |
|---|---|
| Tab | accept the suggestion, again: next suggestion |
| → at the end of the line | accept the suggestion |
| ↑ / ↓ | browse earlier commands |

**Copy:** Hold **Shift** and drag the mouse over the text, or Shift-click a line. When you let go it is in the clipboard, without the `lua>` in front. In the editor, paste it with **Ctrl+V**. That way a test from the Lua console goes straight into your program.

`history` lists all commands since startup. In the `lua` console, Tab also completes names like `redstone.setOutput(`. Your own suggestions for your program: `shell.setCompletion("name", function(word) return {"endings"} end)`.

## Files
| Command | Effect |
|---|---|
| `ls` | shows what's in the folder |
| `cd <folder>` | changes the folder |
| `clone` | copy everything to a new drive – see [Hard Drives](speicher) |
| `mkdir`, `cp`, `mv`, `rm` | create, copy, move, delete |
| `cat <file>` | shows a file's content |
| `edit <file>` | opens the editor |

## Other programming languages
Add-on mods can bring more languages. CrazyOS tells them apart by the **file extension**: `game.bas` then runs just like `game.lua`, also as `startup.bas` and with `require`. The editor shows matching colors. `os.languages()` lists all languages on this computer.

> Want to write an add-on yourself? The guide with a complete example mod is [on GitHub](https://github.com/Marcel1853/CrazyPC_Mod/blob/master/docs/MOD_API.md).

## From the internet
| Command | Effect |
|---|---|
| `import <address> [file]` | loads a program from Pastebin or GitHub and saves it |
| `import run <address>` | starts it right away without saving |
| `pastebin get <code> [file]`, `pastebin run <code>`, `wget <address> [file]` | as in CC:Tweaked |

The address can be a Pastebin code, a GitHub page or simply `user/project/file.lua`. In the **Files** app the **Import** button does the same. Lua has `http.get(address)`; it returns a handle with `readAll()` and `readLine()`, or `nil` and the reason.

### Trying out examples
Ready-made example programs are not part of the mod, they are [on GitHub](https://github.com/Marcel1853/CrazyPC_Mod/tree/master/examples). Get them with `import` and the address of the file:

| Address | What it is |
|---|---|
| `Marcel1853/CrazyPC_Mod/examples/hologram/sonne.lua` | solar system as a [hologram](hologramm) |
| `Marcel1853/CrazyPC_Mod/examples/hologram/uhr.lua` | clock as a hologram |
| `Marcel1853/CrazyPC_Mod/examples/hologram/werte.lua` | readings as a hologram |
| `Marcel1853/CrazyPC_Mod/examples/web-live/live.lua` | connect computer and browser, see [web](web) |

Your own programs can also ask any website, see [web](web).

> Note: Programs from others only run on your computer in the game, but can change files there. Programs that need parts of CC:Tweaked that don't exist here won't run. Whoever runs the server sets the allowed sites in the configuration.

## System
| Command | Effect |
|---|---|
| `hw` | parts, power and temperature – `hw watch` updates continuously |
| `strom` | power usage of all devices in the network – `strom watch` updates continuously |
| `id`, `label <name>` | number and name of the computer, number of the drive |
| `peripherals` | which devices are attached |
| `time`, `clear`, `echo` | time, clear screen, print text |
| `reboot`, `shutdown` | restart, switch off |

## Devices and fun
| Command | Effect |
|---|---|
| `monitor <side> <program>` | runs a program on a monitor |
| `redstone` | shows all redstone inputs and outputs |
| `grafik [side]` | small demo of the [graphics card](gpu) |
| `musik [file]` | music player, needs a [sound card](soundkarte) |
| `gps`, `gps send` | show the position, transmit the signal of the [GPS station](gps) |
| `roboter new`, `roboter status`, `roboter drive` | programs, data and remote control for the [robot](roboter) |
| `zug`, `zug to`, `zug plan`, `zug stop` | show trains, send them off and give them timetables, see [Electric Trains](zuege) |
| `tv senden <frequency>` / `tv <frequency>` | send and watch moving pictures by radio, see [broadcast](broadcast) |
| `tuer [autostart]` | controls card readers and keypads, see [Keycard and Keypad](tueren) |
| `drucken <file> [copies]`, `faxen <number> <file>` | prints or faxes a file, see [Printer and Fax](drucker) |
| `lua` | Lua to try out, `exit()` quits |
| `help [topic]` | quick help |
