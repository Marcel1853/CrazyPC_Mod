# Automatic Storage
A computer sorts your chests, finds every item again and even puts it into your inventory.

@items crazypc:pipe_computer crazypc:player_locker crazypc:item_pipe

## Mini PCs in the item pipe
1. Connect all chests with an [item conduit](leitungen).
2. At **every** chest, also lay a network cable through the same conduit block that leads to the computer. Use a color from **white to gray**, for example lime – the other colors have the same fixed place as the item conduit.
3. Click the connector at the chest with the wrench and put a **mini PC** into the green slot. When it says *Mini PC ready*, it reports the content of the chest to the computer. The network cable then gets its own arm to the chest, so you can see which one is connected.
4. Set the connectors of all chests to **insert and extract**.

**Every chest needs its own mini PC**, including the ones for input and output. The computer does not know a chest without a mini PC or without a network cable. It sees all mini PCs of an item conduit together as one device `item_pipe`. The containers are called `chest_1`, `chest_2` … Use `setName` to give them your own names.

| Function | Effect |
|---|---|
| `getPlaces()` | all containers: `{name, block, size, insert, extract}` |
| `setName("chest_1", "Ores")` | gives a container its own name |
| `list(container)` | content of a container |
| `getItems()` | everything together, e.g. `{["minecraft:stone"] = 128}` |
| `count(item[, container])` | counts an item |
| `find(item)` | which containers is it in? |
| `move(from, to[, item][, count])` | sends items and tells you how many |
| `setAuto(false)` | the pipe only works on command |

- `"*"` as source means: from anywhere. `"*"` as target means: first to where the item already is, otherwise where there is space.
- Groups like `"#c:ores"` work as item, too.
- Filters, redstone and insert/extract of the connectors still apply.
- Up to **64 items** leave a container every half second. A conduit upgrade next to the mini PC turns that into 256, 1024 or 4096.

Items do not travel through the network cable itself, it only carries data and commands. `pushItems` and `pullItems` therefore only work between chests right next to the computer. The same goes for fluids (`pushFluid`, `pullFluid`), use a water conduit for those.

## The player locker
It has 27 slots and swaps items with your inventory. Open it and switch on **Share my inventory**. Only the player who placed it can do that, and you have to be nearby.

| Function | Effect |
|---|---|
| `give(item[, count])` | from the locker into your inventory |
| `take(item[, count])` | from your inventory into the locker |
| `listPlayer()` | what you are carrying |
| `isAvailable()`, `getOwner()` | shared and nearby? Who owns it? |

`take` leaves your hotbar alone as long as you name an item. It never touches armor and offhand. Conduits only reach the 27 slots, never your inventory.

## Example: storage on call
Connect the player locker to the item conduit as well and add a [chat device](chatgeraet). Write `!cobblestone` in the chat and you get a stack. With `!away` the computer puts everything from the player locker into the chests.

```lua
local pipe = peripheral.find("item_pipe")
local locker = peripheral.find("player_locker")
local chat = peripheral.find("chat_station")
chat.setSecretPrefix("!")
pipe.setAuto(false)
-- at the pipe the player locker is called "player_locker_1"
while true do
  local _, who, text, secret = os.pullEvent("chat")
  if secret and text == "away" then
    print(pipe.move("player_locker_1", "*") .. " items stored")
  elseif secret then
    local item = "minecraft:" .. text
    pipe.move("*", "player_locker_1", item, 64)
    if locker.isAvailable() then
      chat.tell(who, locker.give(item, 64) .. "x " .. text)
    end
  end
end
```
