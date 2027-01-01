# Tech Armor
A computer you can wear. It works right away, no programming needed. If you like, you can plug in an NVMe with your own [program](lua).

@items crazypc:visor_helmet crazypc:screen_helmet crazypc:suit_chestplate crazypc:suit_leggings crazypc:suit_boots crazypc:suit_charger

## Building and charging
1. Mine [titanium](rohstoffe) and turn it into armor plates in the assembler.
2. Upgrade **netherite armor** piece by piece at a crafting table. Enchantments and name are kept.
3. Stand on the **Suit Charging Pad**. It needs a [power cable](stromnetz). Armor on an armor stand charges there too.

The battery sits in the chestplate and powers every piece. Charged, the armor protects better than netherite; empty, only like iron. **It never breaks**, the bar on the item shows the power. With a charged battery the boots absorb every fall.

## Two helmets
Both can do the same. The screen helmet is a visor helmet with a helmet screen in front and also shows a face to others. By itself it looks angry in a fight, scared at low health and tired when the battery is almost empty.

Press **H** to flip up the visor or screen. You only see battery, shield and warnings while it is closed.

## Modules
@items crazypc:suit_night crazypc:suit_warner crazypc:suit_scanner crazypc:suit_magnet crazypc:suit_shield crazypc:suit_speed crazypc:suit_jump crazypc:suit_locker minecraft:elytra

Pick up the module in your inventory and **right-click** the armor piece. Right-click with an empty cursor to take it out again.

| Module | Piece | Effect |
|---|---|---|
| Night vision | helmet | see in the dark while the visor is closed |
| Monster warner | helmet | shows number, distance and direction of monsters within 16 blocks |
| Ore scanner | helmet | shows ores up to 12 blocks away through walls |
| Magnet | chestplate | pulls in items from 7 blocks away, not while sneaking |
| Shield | chestplate | absorbs up to five hearts, recharges after 5 quiet seconds |
| Elytra | chestplate | glide as usual, the wings unfold from the back |
| Speed | leggings | walk 30% faster, step up a full block |
| Locker link | leggings | opens your [player locker](lager) from afar |
| Jump boost | boots | jump two blocks high |

- The **ore scanner** needs reception from a [GPS ground station](gps), otherwise it says "No GPS".
- With the **locker link**, first right-click your locker. It has to be in the same dimension and loaded, for example by a [chunk anchor](chunk_anker).
- The **elytra** is the real one from Minecraft. It carries you even with an empty battery. Rockets work as always.

## Keys
In the Minecraft controls under "CrazyPC Armor" you choose which key switches a module. Apart from the visor nothing is bound at first. You also find six free keys for your own programs there.

## Program on an NVMe
Only an **NVMe** fits into the chestplate, everything else is too slow. It goes in with a right-click, just like a module.
1. Put the NVMe into a [drive](laufwerk) next to a computer and type `edit disk/suit.lua`.
2. Write your program, for example:
```lua
while true do
  local health, max = suit.getHealth()
  suit.setBar(1, "Health " .. math.ceil(health), health / max, colors.red)
  sleep(0.5)
end
```
3. Put the NVMe into the chestplate, put it on, done. It starts by itself.

| Command | What it does |
|---|---|
| `suit.setLine(1, "text", colors.lime)` | line in the visor, 1 to 10 |
| `suit.setBar(1, "text", 0.5)` | line with a bar, 0 to 1 |
| `suit.panel("clock", "topright", -6, 6)` | own panel, up to 8; also has `setLine`, `setBar`, `clear`, `remove` |
| `suit.hide("health", "food", "armor")` | hide displays of Minecraft |
| `suit.show()` | show everything again |
| `suit.setFace("heart")` | choose a face, `suit.getFaces()` lists the names |
| `suit.setModule("night", false)` | switch a module |
| `suit.scan()` | search for ores |
| `suit.getEnergy()` | power in the battery |

You can hide `health`, `food`, `armor`, `air`, `experience`, `hotbar` and `battery`. When the program ends, the visor opens or the battery is empty, everything comes back by itself.

Wait for keys and hits with [events](ereignisse):
```lua
while true do
  local event, value = os.pullEvent()
  if event == "suit_key" and value == 1 then
    suit.setFace("happy")
  elseif event == "suit_hurt" then
    suit.setFace("scared")
  end
end
```

Your own faces may move: `suit.playFace` takes up to 16 images made of text rows. The example `suit_gesichter` shows how. The creative inventory has four ready-made NVMes: overview, own display, faces and a completely pointless disco.

## Power
| What | Cost |
|---|---|
| Battery | 1,000,000 FE |
| per piece worn | 1 FE/t |
| running program | 4 FE/t |
| Night vision, magnet | 2 FE/t each |
| Warner, shield, jump boost | 1 FE/t each |
| Speed | 4 FE/t |
| Gliding | 10 FE/t |
| per shield point | 2,000 FE |
| Searching for ores | 10,000 FE |
| Opening the locker | 1,000 FE |
| per point of damage | 400 FE |
| per block of soft landing | 300 FE |

> A server owner can lock single modules in the [settings](einstellungen).
