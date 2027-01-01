# Desktop and Apps
CrazyOS is your computer's interface. You choose how it looks.

## The apps
| App | Purpose |
|---|---|
| Editor | write Lua files – with syntax colors and file tree |
| Files | create, move, delete folders and files |
| Terminal | the computer's screen with the command line |
| System | processor, memory, temperature and power as a history |
| Blueprint | click programs together from blocks – see [Blueprint Editor](blueprint) |
| Wiki | this manual |
| Settings (Einstellungen) | choose interface, wallpaper and color |

## Four interfaces
@items crazypc:interface_stick_1 crazypc:interface_stick_2 crazypc:interface_stick_3

A new computer only knows **Classic**. The other interfaces come with an **interface stick**: right-click the computer, the blade in the rack or a connected monitor with it. The stick is not used up and works for any number of computers.

- **Combine:** pick up a stick in your inventory and right-click it on another one. One stick then has the interfaces of both.
- The app [Building plans](drucker) has its own stick, it works the same way.
- If you break a computer, the installation is gone. Blades keep it.

Then choose the look under **Settings**. It only applies to you. If a computer does not have your interface, you see the highest one installed there.

| Interface | What it is like |
|---|---|
| Desktop (Schreibtisch) | movable windows, your files as icons, dock with start menu |
| Home (Startseite) | large tiles, readings, recent files, search – just start typing |
| Command center (Kommandozentrale) | editor, terminal, devices and readings side by side in one glowing color |
| Classic (Klassisch) | apps on the left, one app fills the screen |

## Windows on the desktop
- **Move:** drag the title bar. **Resize:** drag the bottom right corner.
- **Buttons:** yellow = minimize, green = maximize, red = close. Double-clicking the title bar maximizes too.
- **Files** on the desktop open with a double click.

In the command center, **Alt+1** to **Alt+6** switch between areas.

## Suggestions while writing
In Lua files the editor shows a list of matching functions, variables and building blocks while you type, with a short explanation next to it.

| Key | Effect |
|---|---|
| **↑** / **↓** | select |
| **Tab** or **Enter** | insert, a mouse click works too |
| **Esc** | close the list |
| **Ctrl+Space** | open the list at any time |

After a dot you get the functions of the library or device: after `local m = peripheral.find("monitor")`, typing `m.` suggests everything a monitor can do. Inside quotes you get sides, device types and [events](ereignisse). Inside the parentheses you see what the function needs.

## Editor shortcuts
| Key | Effect |
|---|---|
| Ctrl+S | save |
| F5 | run program |
| Ctrl+Z / Ctrl+Y | undo / redo |
| Ctrl+/ | comment out line |
| Ctrl+W | close tab |

> Tip: If the computer lacks parts or power, CrazyOS shows you exactly what's wrong.
