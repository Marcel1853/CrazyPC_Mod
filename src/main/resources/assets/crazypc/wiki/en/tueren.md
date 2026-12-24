# Keycard and Keypad
Doors that only open with the right card or the right code. You do not need a program for this.

@items crazypc:keycard crazypc:card_reader crazypc:keypad

## Setup
Hang the card reader or keypad on the wall right next to an **iron door**. Both give a redstone signal like a button, also through the block behind them. Green means open, red means refused.

## Card Reader
- **Learning:** As the owner, hold a new card to it (right-click). From now on it opens the door.
- **Names:** Name the card on an anvil and the name shows up in the list.
- **Lost it?** Right-click with an empty hand opens the window. A click on × blocks the card.

One card can open any number of doors, one card reader remembers up to 100 cards.

## Keypad
When you open it for the first time, you set a code with 3 to 8 digits. You can also type on your keyboard. After 3 wrong tries the pad locks for 15 seconds, then twice as long each time, at most 4 minutes.

## Settings
| Setting | Effect |
|---|---|
| Door stays open | 1 to 60 seconds, ∞ = open until the next time |
| Use Security Block | players allowed in your [Security Block](netzwerkgeraete) open it with a click |
| Computer may control | pairs the computers that are connected right now |

## With a program
First connect the computer, then switch on **Computer may control** in the window. Computers added later are refused. So nobody can open your door with their own computer.

| Function | Effect |
|---|---|
| `open([seconds])`, `close()`, `isOpen()` | open, close, check the door |
| `deny()` | light up red and buzz |
| `setTime(seconds)`, `getTime()` | how long it stays open |
| `setManual(true)` | only report, your program decides |
| `getCards()`, `addCard(id[, name])`, `removeCard(id)` | cards at the card reader |
| `setCode("1234")`, `hasCode()` | code at the keypad |

```lua
local reader = peripheral.find("card_reader")
while true do
  local _, id, name, player, known = os.pullEvent("keycard")
  print(player .. " with card " .. id .. ": " .. (known and "open" or "refused"))
end
```

The keypad reports `keypad` with code, player and whether it was correct. Your program only gets the code after `setManual(true)`, otherwise it is empty.

> Note: A redstone signal from outside still opens an iron door, and walls can be broken. If the lock is on the network of your Security Block, strangers cannot break it.
