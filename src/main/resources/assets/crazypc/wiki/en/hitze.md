# Heat and Cooling
Heavy computing makes things warm – in Minecraft too. The more heat the parts produce and the weaker the cooling, the hotter the computer gets.

## How hot is too hot?
| Temperature | What happens |
|---|---|
| below 90 °C | everything is fine |
| from 90 °C | smoke rises, a warning sound plays, programs receive the `overheat` event |
| from 110 °C | parts can **burn out** |

> Warning: A burnt-out part is broken and must be replaced. Keep an eye on the temperature when you install big parts.

@items crazypc:broken_part

## Keeping it cool
- **Fans** cool strongly but need a little power.
- **Heatsinks** cool less, but without any power at all.
- **Water, ice or snow** next to the computer help as well.
- For really heavy load there is [water cooling](wasserkuehlung).

@items crazypc:fan crazypc:heatsink crazypc:water_block

## The biome matters
A computer never cools below the ambient temperature – and that depends on where it stands. Meadows and forests have 20 °C, snow about 8 °C, the desert up to 38 °C and the Nether even more. So a data center in the desert needs a lot more cooling than one in the ice.

## The biggest hotheads
Fast [processors](cpu) under load, the [graphics card](gpu) while drawing and the [NVMe SSD](speicher).

> Note: In the CrazyPC configuration `heatEnabled = false` turns heat off completely, `partDamage = false` only the burning out.
