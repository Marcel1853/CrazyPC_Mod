# Coal Generator
The simplest way to your own [power](strom): the coal generator burns fuel and produces **40 FE per tick**.

@items crazypc:generator

## Operation
- Right-click opens the window. Put fuel into the slot below the flame – **anything that burns in a furnace**: coal, charcoal, coal blocks, wood, lava buckets … The burn time is the same as in the furnace.
- One piece of coal lasts 1,600 ticks, i.e. **64,000 FE**.
- The generator stores up to **50,000 FE**. When the buffer is full, it pauses and doesn't burn anything needlessly.
- While running, the window glows and smoke rises from the chimney.

## Passing power on
- It gives power to all adjacent devices (up to 1,000 FE/t) – computer, server rack, pump, power cell …
- Devices further away are supplied via [power conduits](stromnetz).

> Tip: Hoppers can fill it automatically. A hopper below only pulls out leftovers (e.g. empty buckets), never fuel.

> Tip: A comparator next to it shows how full the power buffer is.
