# Power Conduit and Power Cell
With **power conduits** you bring power (FE) to your devices without them standing right at the source. Power conduits are dark tubes with orange dashes and run in a bundle like all [conduits](leitungen).

@items crazypc:power_cable crazypc:power_cell

## How power flows
1. **Producers** (e.g. the [Coal Generator](generator) or the [Creative Energy Source](kreativ)) feed power into the network.
2. **Consumers** – computer, server rack, pump – get it first.
3. If that isn't enough, the **power cells** help out.
4. Whatever is left charges the power cells.

A power network handles at most **20,000 FE per tick**. At every connector you set insert and extract separately – see [conduits](leitungen).

## Faster transfer
Put a **conduit upgrade** into the power conduit's tab at any connector. One is enough for the whole network, the best one counts.

| Upgrade | Power network | each power cell battery |
|---|---|---|
| none | 20,000 FE/t | 10,000 FE/t |
| I | 30,000 FE/t | 15,000 FE/t |
| II | 40,000 FE/t | 20,000 FE/t |
| III | 60,000 FE/t | 30,000 FE/t |

> Note: Devices from other mods have their own limits. If a small reactor only gives a little per tick, even the best upgrade does not help.

## Power cell
A power cell stores **500,000 FE**. If you place several next to or on top of each other, they merge into one big battery – up to **10 × 10 × 10** blocks. The windows light up from bottom to top as far as the battery is charged.

The power cell window also charges your [tablet](tablet).

- **Right-click** opens the window: charge of the whole battery, charging or discharging per tick, and size.

## Other mods
The power conduit connects to anything that accepts or gives FE: reactors, generators, machines and batteries from other mods. Batteries pass their power on to devices and power cells; set the connector to **insert only** if they should only be charged.
