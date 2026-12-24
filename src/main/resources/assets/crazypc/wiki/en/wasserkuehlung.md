# Water Cooling
When fans are no longer enough, water helps. A loop of pump, radiator and water blocks cools much stronger than any fan – even several computers and servers at once.

@items crazypc:pump crazypc:radiator crazypc:water_block crazypc:water_pipe

## The loop
1. Place a **pump** right next to water and supply it with power.
2. Place one or more **radiators**.
3. Install a **water block** in your computers or server blades (cooling slot). In the parts window its slot glows **blue** when coolant arrives and **yellow** when it doesn't.
4. Connect everything with **water conduits** – see [Laying Conduits](leitungen).

The pump runs when there is something to cool or to pump. A right-click opens its window: it shows the whole loop with pumps, radiators and water blocks, the cooling power, the energy and what is missing.

## Pumping fluids
The pump does not need a cooling loop. It takes the fluid right next to it out of the world and pushes it into tanks and machines, including those of other mods: right next to it or through **water conduits**. That is up to **2 buckets per second** for 8 FE/t.

- The pump really drains the world: the sources disappear, up to 16 blocks away. One water block gives exactly one bucket.
- **Endless water** only comes from a source that refills itself in Minecraft: 2 × 2 water blocks, three in a row or a lake.
- **Cooling** alone uses up no water, it runs in a circle. A single block next to the pump is enough for that, as long as no tank takes it.

## How much does it cool?
| Part | Performance |
|---|---|
| Radiator | about twice as much as a fan (at 20 °C) |
| Pump | handles up to 4 radiators |
| Water block | cools up to as much as a good 3 fans |

The performance of all radiators is split evenly across all water blocks. More radiators, more cooling.

**Coolant:** If the pump draws it from a [tank](wassertank), everything cools **50 % stronger** – a single water block manages more as well.

## Long radiator
Place radiators in a horizontal row and they merge into one long radiator, at most **3 blocks**. It never grows wider or taller. Click the end of the first one with a radiator in your hand; while **sneaking** the new one stays separate.

Each block cools as much as a single radiator and also counts separately for the pump. But **one water conduit at any of the blocks** is enough. Water flows through the radiator, so in at the front and out at the back to the next device works too.

## Climate matters
Radiators give off heat to the air – and that isn't equally warm everywhere:

| Area | Ambient | Radiator |
|---|---|---|
| Snow and ice | about 8 °C | cools better |
| Meadows and forests | 20 °C | normal |
| Desert and savanna | up to 38 °C | cools worse |
| Nether | even hotter | barely cools |

> Tip: Ice or snow right next to the radiator gets a little more out of it. A right-click on the radiator opens its window with its own cooling power and the local temperature.

More about temperature under [Heat and Cooling](hitze).
