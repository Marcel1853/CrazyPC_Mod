# Keycard and Keypad
Doors that only open with the right card or the right code. They are always controlled by the computer.

@items crazypc:keycard crazypc:card_reader crazypc:keypad

## In four steps
1. Hang the card reader or keypad on the wall right next to an **iron door**.
2. Connect it to a computer: right next to it or with a [network cable](leitungen).
3. Teach it a card or set a code (see below).
4. Start `tuer` on the computer. With `tuer autostart` the program runs every time you switch it on.

When the program opens the door, the lock gives a redstone signal like a button, also through the block behind it. Green means open, red means denied. If the computer is off, the door stays closed.

## Card reader
- **Teach:** As the owner, hold a new card up to it (right-click).
- **Names:** Name the card on an anvil and the name appears in the list.
- **Bind:** Sneak + right-click with the card in your hand binds it to you. For other players it then counts as unknown. Doing it again unbinds it, only the bound player can do that.
- **Lost?** Right-click with an empty hand to open the window. Click × to block the card.

The window shows who each card is bound to and, below, who was there **last**. For the keypad this is under Settings.

A card works on any number of doors, a card reader remembers up to 100 cards.

## Keypad
Set a code with 3 to 8 digits under **Settings**. You can also type with the keyboard. If the computer denies three times, the pad locks for 15 seconds, then twice as long each time, at most 4 minutes.

## Settings
| Setting | Effect |
|---|---|
| Door stays open | 1 to 60 seconds, ∞ = until your program closes it |
| Security block applies | anyone allowed in your [security block](netzwerkgeraete) needs neither card nor code |
| Computer | this computer controls the door, the green dot means it is running |

The computer that is connected first belongs to the lock. Others are rejected, so nobody can open your door with their own computer. After rebuilding, click the **Computer** line in the window and the new one counts.

## Your own program
| Function | Effect |
|---|---|
| `open([seconds])`, `close()`, `isOpen()` | open the door, close it, check it |
| `deny()` | light up red and buzz |
| `setTime(seconds)`, `getTime()` | how long it stays open |
| `getCards()`, `addCard(id[, name])`, `removeCard(id)` | cards of the card reader, `getCards()` returns `{id, name, player}` |
| `setCode("1234")`, `hasCode()` | code of the keypad |

```lua
local reader = peripheral.find("card_reader")
while true do
  local _, id, name, player, known = os.pullEvent("keycard")
  if known then reader.open(3) else reader.deny() end
  print(player .. " with card " .. id)
end
```

As its last value, after the device name, `keycard` gives the player the card is bound to. The keypad reports `keypad` with the code, the player and whether it matches the stored code. So you can also give every player their own code. The blueprint has the nodes **Keycard read**, **Code entered**, **Open door** and **Deny door** for this.

> Note: A redstone signal from outside still opens an iron door, and walls can be broken. If the lock is on the network of your security block, no stranger can break it.
