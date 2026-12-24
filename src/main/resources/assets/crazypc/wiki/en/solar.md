# Solar Panel
Power from sunlight, without any fuel: a solar panel produces **8 FE per tick** at noon. Place several next to each other and they join into one big array.

@items crazypc:solar_panel

## Building an array
- Panels touching at their sides merge into one array – up to **10 × 10** of them. The full array delivers **800 FE/t** at noon.
- Panels always lie flat next to each other; you can't place them on top of each other.
- Every panel needs **open sky** above it. Glass above is fine. Covered panels still belong to the array but produce nothing.

## Taking power out
The whole array shares one buffer (**5,000 FE** per panel). So **one power conduit at any panel** is enough, at the edge or from below. Devices right next to it get their power even without a conduit. In total the array gives up to 10,000 FE/t.

## How much and when?
| | Output |
|---|---|
| Around noon | 100 % |
| Morning and evening | rises and falls with the sun |
| Night | nothing |
| Rain or snow | 40 % |
| Thunderstorm | 20 % |
| Nether and End | nothing |

For the night, store the power in a [power cell](stromnetz).

**Right-click** opens the window: it shows production, buffer and how many panels have sun right now. A panel at the edge lights its green lamp while it gets sun.

> Tip: To get started and for the night, the [coal generator](generator) with 40 FE/t helps.
