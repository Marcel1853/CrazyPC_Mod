# Smelter
The smelter smelts several ores or piles of dust **at the same time**. It is a cube of 2 × 2 × 2 blocks and comes in three tiers.

@items crazypc:smelter_core_1 crazypc:smelter_core_2 crazypc:smelter_core_3

| Tier | Rows | Per item | Needs |
|---|---|---|---|
| 1 | 2 | 10 s | coal |
| 2 | 4 | 5 s | 20 FE/t per row |
| 3 | 6 | 3 s | 30 FE/t per row |

- **Tier 1** smelts everything from the normal furnace. Any other fuel works as well as coal.
- **Tiers 2 and 3** also smelt everything from Minecraft's blast furnace, **titanium** too.

Titanium takes twice as long. You don't get more ingots per ore here, that is what the [Crusher](maschinen) is for.

## Building it
1. Put the **smelter core** at the bottom front, left or right. Its front faces you.
2. Add seven blocks of the same tier: **smelter walls** and **one connection block**, anywhere you like.
3. Once everything is in place, it turns into the finished smelter. Right-click any block to open the window.

Tier 1 also runs without a connection block, using one core and seven walls. If something is missing, right-click the core and it tells you what.

@items crazypc:smelter_wall_1 crazypc:smelter_port_1 crazypc:smelter_wall_2 crazypc:smelter_port_2 crazypc:smelter_wall_3 crazypc:smelter_port_3

The blocks of each tier are made from those of the tier before.

## One connection for everything
The connection block takes the whole bundle of four [conduits](leitungen), from any side:
- **Power** for tiers 2 and 3.
- **Items**: fills the rows and, for tier 1, the fuel, and takes finished items out.
- **Redstone**: switches the smelter on and off.
- **Network**: computers can read everything.

The **Mini PC** fits into the item and redstone conduits too. Hoppers may also go directly on the smelter core.

> A right-click opens the window. Sneak to attach a conduit.

## Heat
Tiers 2 and 3 have to **heat up** first. That takes 30 and 40 seconds and costs an extra 100 and 150 FE/t. After that they only need power for the rows. Without work they slowly cool down. Short breaks are fine, the smelter only has to heat up again below 80% of its heat.

Tier 1 smelts right away. One piece of coal is enough for eight items, as in a normal furnace, and nothing burns while there is no work.

> Tip: A [Heat Generator](umgebungsstrom) next to it turns the heat into power, but the smelter gets colder. Only tier 1 gives you a gain.

## Buttons in the window
- **Split** spreads everything evenly over the rows, but not in front of other ingots.
- **On and off** switches the smelter.
- **Torch**: a redstone signal stops the smelter, or it runs only with a signal, or redstone is ignored.

## Upgrades
Four of each kind fit, and each one counts.

| Upgrade | Tier | Effect |
|---|---|---|
| Speed | 1, 2, 3 | 50% faster |
| Fuel | 1 | 15% less fuel |
| Power | 2, 3 | 15% less power |
| Insulation | 3 | heats up 50% faster and stays hot longer |

@items crazypc:machine_upgrade_speed crazypc:smelter_upgrade_fuel crazypc:machine_upgrade_eco crazypc:smelter_upgrade_insulation

## In a program
```lua
local smelter = peripheral.find("smelter")
print(smelter.getStatus(), smelter.getTemperature() .. " °C")
for i, row in ipairs(smelter.getRows()) do
  if row.input then
    print(i, row.input.name)
  end
end
```
- `setEnabled(false)` switches it off, `setRedstoneMode("start")` changes how redstone works (`"stop"`, `"start"`, `"ignore"`).
- `getFuel()` shows the fuel and how many seconds the fire keeps burning.
- The event `smelter` reports every new status, for example `"no_power"` or `"idle"`.
