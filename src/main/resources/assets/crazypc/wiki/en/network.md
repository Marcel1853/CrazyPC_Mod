# network – Messages
Computers and servers on the same [network](netzwerk) send each other messages. A message may contain text, numbers, booleans and tables.

```lua
-- Sender
local id = network.lookup("storage")       -- computer named "storage"
network.send(id, {command = "count", item = "iron"}, "storage")

-- Receiver
while true do
  local from, message = network.receive("storage")
  print(from .. " wants: " .. message.command)
end
```

## The functions
| Function | Effect |
|---|---|
| `isConnected()` | is a network conduit attached to the computer? |
| `getID()` | the own computer ID |
| `getComputers()` | list of the other computers: `{id, label, on}` |
| `lookup(name)` | ID of a computer by its name (label) |
| `send(id, message[, protocol])` | send to one computer, returns `true` on success |
| `broadcast(message[, protocol])` | send to everyone, returns the count |
| `receive([protocol][, seconds])` | wait, returns `from, message, protocol` – or `nil` after the timeout |
| `getEnergyUsage()` | power usage of all devices in the network together, in FE per tick |
| `getEnergyDevices()` | the same devices one by one: list of `{name, type, usage, on}` |
| `getCooling()` | state of the [water cooling](wasserkuehlung) at the computer |

> Tip: The protocol is a freely chosen name. It lets a program keep its messages apart from others.

Every message also arrives as the [event](ereignisse) `network_message` with sender, message and protocol.

> Note: You set a computer's name with `label set name` in the terminal or with `os.setComputerLabel("name")`.

> Tip: Without conduits it works via radio – see [enet – Radio Messages](enet).
