# Terminal Commands
These programs come with every computer. Just type the name and press Enter.

## Files
| Command | Effect |
|---|---|
| `ls` | shows what's in the folder |
| `cd <folder>` | changes the folder |
| `mkdir`, `cp`, `mv`, `rm` | create, copy, move, delete |
| `cat <file>` | shows a file's content |
| `edit <file>` | opens the editor |

## From the internet
| Command | Effect |
|---|---|
| `import <address> [file]` | loads a program from Pastebin or GitHub and saves it |
| `import run <address>` | starts it right away without saving |
| `pastebin get <code> [file]`, `pastebin run <code>`, `wget <address> [file]` | as in CC:Tweaked |

The address can be a Pastebin code, a GitHub page or simply `user/project/file.lua`. In the **Files** app the **Import** button does the same. Lua has `http.get(address)`; it returns a handle with `readAll()` and `readLine()`, or `nil` and the reason.

> Note: Programs from others only run on your computer in the game, but can change files there. Programs that need parts of CC:Tweaked that don't exist here won't run. Whoever runs the server sets the allowed sites in the configuration.

## System
| Command | Effect |
|---|---|
| `hw` | parts, power and temperature – `hw watch` updates continuously |
| `strom` | power usage of all devices in the network – `strom watch` updates continuously |
| `id`, `label <name>` | number and name of the computer |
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
| `tv senden <frequency>` / `tv <frequency>` | send and watch moving pictures by radio, see [broadcast](broadcast) |
| `lua` | Lua to try out, `exit()` quits |
| `help [topic]` | quick help |
