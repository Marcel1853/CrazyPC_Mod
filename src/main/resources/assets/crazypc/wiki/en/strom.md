# Power
Nothing runs without power. Computers accept FE (also called RF) from every side – from conduits, batteries or generators of other mods.

The computer itself contains a small battery for **50,000 FE**. It bridges short gaps without switching off right away.

Your first own power comes from the [Coal Generator](generator). Over longer distances you carry power with [power conduits](stromnetz); you can store it in power cells.

## Who needs how much?
| Part | Consumption |
|---|---|
| [CPU](cpu) | little when idle, much more under load |
| [RAM](ram), [storage](speicher) | a small fixed share |
| [Fans](kuehlung) | a little, while they run |
| [Graphics card](gpu) | more, the more it draws |

`hw` in the terminal shows how much your computer currently draws. In Lua you ask with `hw.getEnergyUsage()` (FE per tick).

## Usage in the whole network
`strom` in the terminal shows all devices in the [network](netzwerk) with their usage and the total: computers, servers, switch, router, network storage, consoles, radio devices and more. Machines and pumps count too if an adapter faces them.

- `strom watch` updates every second.
- `monitor left strom watch` shows it on a [monitor](monitor), here the one on the left side.
- In Lua: `network.getEnergyUsage()` for the total, `network.getEnergyDevices()` for the list. In the [Blueprint](blueprint) the node is called **Read Network Usage**.

## When the battery is empty
Then the computer shuts down. Don't worry: your files are kept. As soon as power flows again, just switch it back on.

> Note: If you want to play without power, set `energyEnabled = false` in the CrazyPC configuration.
