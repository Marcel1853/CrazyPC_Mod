# Power
Nothing runs without power. Computers accept FE (also called RF) from every side – from conduits, batteries or generators of other mods.

The computer itself contains a small battery for **50,000 FE**. It bridges short gaps without switching off right away.

Your first own power comes from the [Coal Generator](generator); [solar panels](solar) work without fuel. Over longer distances you carry power with [power conduits](stromnetz); you can store it in power cells.

## Who needs how much?
| Part | Consumption |
|---|---|
| [CPU](cpu) | little when idle, much more under load |
| [RAM](ram), [storage](speicher) | a small fixed share |
| [Fans](kuehlung) | a little, while they run |
| [Graphics card](gpu) | more, the more it draws |
| [Monitor](monitor) | 0.5 FE/t per block, advanced 1 FE/t |
| [Drive](laufwerk), [floppy array, USB hub](mehrfachlaufwerke) | 1, 3 and 2 FE/t |
| [Speaker](lautsprecher), [subwoofer](subwoofer) | 0.5 and 1 FE/t, plus the sound card's share for music |

Monitors, drives and speakers need **no power connection of their own**: they run on the power of the computer they stand next to or are wired to with a network cable. If several running computers share a device, they share its usage too.

`hw` in the terminal shows how much your computer currently draws. In Lua you ask with `hw.getEnergyUsage()` (FE per tick), and for the devices' share with `hw.getDeviceEnergyUsage()`.

## Usage in the whole network
`strom` in the terminal shows all devices in the [network](netzwerk) with their usage and the total: computers, servers, switch, router, network storage, consoles, radio devices and more. Machines and pumps count too if an adapter faces them.

- `strom watch` updates every second.
- `monitor left strom watch` shows it on a [monitor](monitor), here the one on the left side.
- In Lua: `network.getEnergyUsage()` for the total, `network.getEnergyDevices()` for the list. In the [Blueprint](blueprint) the node is called **Read Network Usage**.

## When the battery is empty
Then the computer shuts down. Don't worry: your files are kept. As soon as power flows again, just switch it back on.

> Note: If you want to play without power, turn off “Power required” in the [settings](einstellungen) on the **Computer** page.
