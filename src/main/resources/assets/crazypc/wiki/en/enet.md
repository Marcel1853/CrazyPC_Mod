# enet – Radio Messages
Messages over the [Ender Net](funk). The computer needs a powered radio device – right next to it or via conduit.

```lua
-- Server: offers the service "weather" under the name "central"
enet.open()
enet.host("weather", "central")
while true do
  local from, question = enet.receive("weather")
  enet.send(from, {rain = true}, "weather")
end

-- Client
enet.open()
local id = enet.lookup("weather", "central")
enet.send(id, "What will the weather be?", "weather")
local _, answer = enet.receive("weather", 5)
```

## The functions
| Function | Effect |
|---|---|
| `open()` | switch reception on; `false` if there's no powered radio device |
| `close()` / `isOpen()` | reception off / on? |
| `isAvailable()` | is a powered radio device attached to the computer? |
| `getRange()` | largest range of the attached devices |
| `send(id, message[, protocol])` | send to one computer, returns `true` if it got it |
| `broadcast(message[, protocol])` | to everyone in range, returns the count |
| `receive([protocol][, seconds])` | wait, returns `from, message, protocol, encrypted` – or `nil` after the timeout |
| `host(protocol, name)` / `unhost(protocol)` | offer a service / stop offering it |
| `lookup(protocol[, name])` | with name: the computer's ID; without: all IDs offering the service |
| `setKey(key)` | encrypts with this key; also the password for relays (`nil` = none) |
| `isEncrypted()` | are my messages encrypted? |

Every message arrives as the [event](ereignisse) `enet_message` with sender, message, protocol and `true` if it was encrypted.

## Encryption
Without protection, everyone in range can read what you send with `broadcast`. One of these two ways helps:

- **Security block:** If one is attached to your network, everything is encrypted automatically. Only your own protected networks can read it, and those of players where you both allowed each other in the [security block](netzwerkgeraete).
- **Key:** Set the same one on all computers that belong together: `enet.setKey("secret")`. It takes priority and also works without a security block. After a restart your program sets it again.

This works both ways: a protected computer does not accept messages from strangers either, and `lookup` hides its services from them. Relays of other players pass encrypted messages on, but cannot read them.

> Note: [Music](music) and [broadcast](broadcast) are public radio. Everyone who tunes in to the frequency can still listen.

> Note: Sending and lookup only work after `enet.open()`. If `send` doesn't arrive, a radio mast or ender transmitter on the way keeps the message for a while – see [mailbox](funk).

## Radio device as a peripheral
`peripheral.find("radio_modem")` (or `radio_antenna`, `radio_mast`, `ender_transmitter`) provides:

| Method | Effect |
|---|---|
| `isActive()`, `getRange()`, `getKind()` | running?, range, kind |
| `getEnergy()`, `getEnergyCapacity()`, `getEnergyUsage()` | power |
| `isRelay()`, `setRelay(on)` | forwarding (not on the radio modem) |
| `setProtocols(list)`, `getProtocols()` | only forward these protocols (`nil` = all) |
| `setPassword(text)`, `hasPassword()` | only forward messages with a matching key |
| `getSegments()`, `isComplete()` | radio mast only |
| `getMailCount()`, `isChunkLoaded()` | radio mast and ender transmitter |
| `getTarget()` | ender transmitter only: target world, e.g. `"minecraft:the_nether"`, or `nil` |
| `getMessagesLeft()` | ender transmitter only: how many messages the fuel lasts (`math.huge` = unlimited) |
| `getFuel()` | ender transmitter only: `{["minecraft:blaze_rod"] = 12}` |
