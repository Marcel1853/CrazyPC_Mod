# Switch, Router, Wireless Bridge and Network Storage
These four devices turn single conduits into a real network. Right-click opens the window.

@items crazypc:network_switch crazypc:network_router crazypc:network_bridge crazypc:network_storage crazypc:security_block

## Block or rack module
You can simply place each device – or click a [server rack](server) with it to insert it as a module. All conduits attached to the rack then count. Settings and drives stay in the item when you break or remove it.

## Power
| Device | Usage |
|---|---|
| Switch | 5 FE/t |
| Router | 10 FE/t |
| Wireless bridge | 10 FE/t (both ends) |
| Security block | 5 FE/t |
| Network storage | 5 FE/t, plus 3 per HDD, 2 per NVMe and 1 FE/t per SSD |
| Wireless bridge | none |

Connect the block to a [power conduit](stromnetz); in a server rack the power comes from the rack. Without power, switch and router pass nothing on, and the folder of the network storage is empty. The files stay on the disks and are back as soon as there is power. Each network on its own keeps running. Just changing the color works without power using the [color adapter](netzwerk).

## Switch
Different conduit colors are normally separate. A switch joins all colors attached to it into one network. In the window you turn each color on and off.

## Router
A router connects two networks that should stay separate. Put each conduit color on **side A** or **side B** and decide what may pass:

| Rule | Allows |
|---|---|
| Messages (Nachrichten) | computers find each other and send messages |
| Devices (Geräte) | use monitors, drives and speakers of the other side, control servers with the [server console](serverkonsole) |
| Storage (Speicher) | network storage of the other side appears as a folder |

> Note: A new router lets nothing through until you have assigned the conduits. After that only messages are allowed at first.

## Wireless Bridge
Two bridges connect two networks without a conduit in between, up to 128 blocks apart in the same dimension. Give both the same code (1 to 9999). Equal conduit colors find each other. If each side has only one conduit, the color does not matter.

> Warning: A code belongs to exactly two bridges. If a third one in range uses it, all of them are disconnected.

**Make it private:** A new bridge is public – anyone who knows the code can connect. Right-click with a **diamond** makes it private (also possible in the window). Then it only connects to bridges you placed yourself, and only you can open and break it. If you make it public again, you get the diamond back.

## Security Block
The security block decides who may use the devices in its network: computers, racks, consoles, monitors and network devices. Connect it to a network conduit and to power. It belongs to the player who places it.

In the window you give each player a level, and one for **Everyone else**:

| Level | May |
|---|---|
| **Blocked** | do nothing |
| **Listen** | receive public broadcasts on a frequency, with their own [radio](radio) or computer |
| **View** | also look at screens and files, but not type or change anything |
| **Use** | use and change everything except the list |

- New players must be online before you can set them. The × removes them from the list.
- A new block shuts everyone else out. Levels apply at once: a blocked player is thrown out of an open computer.
- Strangers cannot break protected devices either.
- [Radio messages](enet) from the network are encrypted automatically. Only your protected networks can read them, and those of players where you both set each other to **Use**.
- Wireless bridges in the network only connect to bridges of players who may use everything.

**Public radio:** Set "Everyone else" to **Listen** and your hosts to **Use**. Everybody receives your show, but only the hosts get to the computer.

**Other players' computers:** A computer or rack belongs to the player who places it and gets that player's level. If the owner is not allowed into the network, the cable does not connect to their computer: their programs see nothing of your network and your computers do not see theirs. They can still use it themselves. With **View** their programs can only read devices, and network storage is write-protected. If a computer without an owner stays outside, open it once yourself.

Without power only the owner gets in. Placing a security block into someone else's protected network changes nothing there. If somebody connects two finished protected networks, both blocks apply until the cable is gone. Operators always get in.

> Note: Only devices connected to the security block by conduits are protected, and only while it is loaded. For long lines, a [chunk anchor](chunk_anker) next to it helps. Anyone can break the conduits themselves – it is best to hide them in the wall. Networks behind a wireless bridge need their own security block.

## Network Storage
Insert up to four [drives](speicher). All computers in the network see them together as **one** folder, for example `/nas_0` – also in the Files app. Each file lies on one drive entirely: if you remove a drive, only its files are missing.

```lua
local f = fs.open("/nas_0/note.txt", "w")
f.write("Everyone can read this")
f.close()
```

## Control with Lua
In the network the devices are called `switch_0`, `router_0`, `bridge_0` and `nas_0`. Colors use their names from the game, such as `red` or `lime`.

| Device | Methods |
|---|---|
| the four network devices | `isWorking()`, `isPowered()`, `getEnergyUsage()` |
| Switch | `getPorts()`, `setPort(color, on)` |
| Router | `getPorts()`, `setPort(color, "a"/"b"/"off")`, `getRules()`, `setRule("messages"/"devices"/"storage", allowed)` |
| Bridge | `getCode()`, `setCode(code)`, `getDistance()` |
| Storage | `getMountPath()`, `getFreeSpace()`, `getCapacity()` |
| Security block | `getLevel(name)` (`blocked`, `listen`, `view`, `use`), `isAllowed(name)` (may use), `getPlayers()`, `getOwner()`, `isOpen()`, `isPowered()` (read only) |

```lua
local sw = peripheral.find("network_switch")
sw.setPort("red", false)   -- turn off the red conduit
```
