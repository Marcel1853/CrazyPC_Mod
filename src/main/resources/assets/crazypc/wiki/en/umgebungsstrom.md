# Heat and Void Generator
Two generators for the Nether and the End, without any fuel. Both deliver at most **200 FE per tick**, five times as much as a [Coal Generator](generator).

@items crazypc:heat_generator crazypc:void_generator

## Heat Generator
It measures the temperature: the warmth of the region plus everything touching it in the **26 blocks around it**, corners included. Power starts at 40 °C, the limit is reached at 1240 °C.

| Around it | Effect per block |
|---|---|
| Lava | 40 °C, flowing lava 20 °C |
| Lava cauldron | 40 °C |
| Fire, campfire | 15 °C |
| Magma block | 12 °C |
| Water, ice, snow | cools by 20 °C |
| another Heat Generator | cools by 60 °C |

**In the Nether** it is 200 °C by itself, and everything hot counts one and a half times. About 18 blocks of lava are enough for full power there. In the Overworld you only get about 170 FE/t even when surrounded by lava, a little more in the desert, a little less in the snow.

Lava and fire are not used up.

## Waste heat from the smelter
Next to a [Smelter](schmelzofen), the Heat Generator draws heat from it and turns it into power. The smelter gets colder. Every block of the smelter counts, diagonally too.

| Smelter | At most | The smelter pays with |
|---|---|---|
| Tier 1 | 20 FE/t | more coal |
| Tier 2 | 30 FE/t | power for reheating |
| Tier 3 | 40 FE/t | power for reheating |

- Several generators on one smelter share its heat. Several smelters on one generator add up.
- **Only tier 1 gives you a gain**, because its heat comes from coal. One coal yields only half as much this way as in the [Coal Generator](generator).
- With **tiers 2 and 3**, reheating always costs more power than you get. There you can only recover the leftover heat once the smelter is done.
- When the generator's storage is full, the smelter keeps its heat.

## Void Generator
It needs **open void below**: there must be no block all the way down under it and the eight spots next to it. Every free column counts.

- **In the End** you get full power when all nine columns are free and it goes down at least 40 blocks. Build it out over the edge of an island.
- **In other worlds** the void counts only a quarter. Normally there is bedrock at the bottom, then you get nothing. In a world full of void, such as Skyblock, it is up to 50 FE/t.
- Several right next to each other share the void: every neighbor costs 10 %.

## Taking the power
Both store **50,000 FE** and give up to 1,000 FE/t to devices and [power conduits](stromnetz) next to them. **Right-click** shows the reading, output and storage. They measure every two seconds.

> Tip: A power conduit below the Void Generator blocks one column. Better connect it on the side facing the island or on top.
