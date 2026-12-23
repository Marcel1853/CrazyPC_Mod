# Processor (CPU)
The processor decides how fast your computer thinks: how many Lua steps it manages each tick.

@items crazypc:cpu_1 crazypc:cpu_2 crazypc:cpu_3

## The three tiers
| Tier | Steps per tick | Power | Heat |
|---|---|---|---|
| 1 | 2,000 | low | barely |
| 2 | 6,000 | medium | noticeable |
| 3 | 15,000 | high | a lot |

Each tier is crafted from the previous one.

> Warning: The tier 3 CPU gets really hot under load. Plan at least one [fan](kuehlung).

How hard your processor is working right now is shown by `hw watch` in the terminal or `hw.getCpuUsage()` in Lua.
