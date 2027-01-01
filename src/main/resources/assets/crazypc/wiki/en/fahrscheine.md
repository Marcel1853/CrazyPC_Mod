# Tickets
A machine that sells tickets, and gates that only open with the right one. For stations, theme parks, cinemas or your VIP area.

@items crazypc:ticket_machine crazypc:ticket_gate

## Only with a computer
Both can **only be set up by a program** on a computer right next to them or on the [network cable](leitungen). It must belong to you and be switched on. If it is off, the machine sells nothing and nobody gets in any more. Leaving always works.

## Ticket machine
It is two blocks high. Right-click shows up to eight kinds, one click buys. You pay with items from your inventory, and there is no paper to refill.

- **Single trip:** disappears when it is used at the gate.
- **Day pass:** valid for one Minecraft day (20 minutes) from the purchase, as often as you like.

If you placed it, the window also shows the latest sales with buyer and price, and you can take out the earnings. Others see none of this. As long as there is money inside, they cannot break it either.

## Ticket gate
It fills one block, you walk between the posts. The front is the side you placed it from. Right-click with the ticket opens it for one person, then it closes again. From behind it opens by itself, nobody gets locked in.

Only tickets from your own machines are valid. Click your own gate with an empty hand to see how many people went in and out through exactly this gate.

## Areas
Every ticket can be valid for one or more areas, you make up the names. The gate only lets you through if your ticket names one of its areas. If it has no areas, every ticket of yours is valid.

```lua
local machine = peripheral.find("ticket_machine")
-- name, areas, item, count, day pass?
machine.setTicket("Zone 1", "Zone 1", "minecraft:iron_ingot", 2)
machine.setTicket("All zones", "Zone 1, Zone 2", "minecraft:gold_ingot", 3, true)
machine.setTicket("VIP", "VIP", "minecraft:diamond", 1)

local gate = peripheral.find("ticket_gate")
gate.setAreas("Zone 1", "VIP")
```
Both devices remember this. The program only has to run once, but the computer has to stay on.

| Machine | Effect |
|---|---|
| `setTicket(name[, areas, item, count, day])` | add or change a kind; free without an item |
| `removeTicket(name)`, `getTickets()` | delete a kind, read all kinds |
| `getSold()`, `getEarnings()` | number of sales, contents of the till |

| Gate | Effect |
|---|---|
| `setAreas(…)`, `getAreas()` | valid areas, one by one or as a table; all are valid if you give none |
| `setPrice(item[, count])`, `getPrice()` | pay right at the gate with the item in your hand; `setPrice()` turns this off |
| `open([seconds])` | open once, 1 to 60 seconds |
| `setOpen(yes)`, `setLocked(yes)` | open permanently, locked for everyone |
| `isOpen()`, `isLocked()` | state |
| `getCount()`, `resetCount()` | went in and out, counters to 0 |
| `getEarnings()` | contents of the till |

## Events
`ticket_sold` arrives with every sale: player, name, areas, item, count and device.

`ticket_gate` arrives with every attempt at the gate: let through?, player, name, areas, reason and device. The reason is `single`, `day`, `paid` or `exit`, and `area`, `expired` or `foreign` when refused.

```lua
while true do
  local _, ok, player, name, areas, reason = os.pullEvent("ticket_gate")
  print(player, ok and "may pass" or "refused", reason)
end
```
Blueprint has the nodes **Ticket sold**, **Someone at the ticket gate**, **Add ticket**, **Areas of the gate** and **Lock ticket gate** for this.

> Note: The gate stops you like a fence. Build walls or more gates to its left and right, otherwise people just walk around it.
