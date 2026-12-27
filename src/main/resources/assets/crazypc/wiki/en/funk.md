# Ender Net (Radio)
With the Ender Net computers send each other messages **without conduits** – over long distances and even into other dimensions. Every radio device needs [power](strom), e.g. via a [power conduit](stromnetz).

## The devices
| Device | Range | Power | Relay |
|---|---|---|---|
| Radio modem | 64 blocks | 5 FE/t | no |
| Radio antenna | 256 blocks | 20 FE/t | yes |
| Radio mast | 384 + 128 per lattice part | 40 + 10 per lattice part | yes |
| Ender transmitter | all ender transmitters of its world and one more, locally 128 | 200 FE/t | yes |

@items crazypc:radio_modem crazypc:radio_antenna crazypc:radio_mast crazypc:ender_transmitter

**The sender's range counts**: an antenna reaches everything within 256 blocks – even a small radio modem that only transmits 64 blocks itself.

## Connecting a computer
Place the radio device right next to the computer or connect it with a [network conduit](leitungen). Then in your program:
```lua
enet.open()
enet.broadcast("Hello!")
```
More under [enet – Radio Messages](enet).

**Right-click** a radio device to open its window: power, range, other radio devices in range and connected computers. On the antenna and the mast you can also toggle relaying there.

## Network ID: your own radio network
Radio devices only connect if they have **the same network ID**. Every player has their own ID. Everything you place joins your network by itself, and other people's devices stay out.

To change it, right-click the device and press **Network ID**:
- **Shared network:** enter the same ID on all devices. It works like a password, so only give it to friends.
- **Open network:** if the field is empty, the device connects to all other open devices. The button is orange then.
- Only whoever placed the device can see and change the ID.

If a computer has two radio devices with different IDs, it is in both networks. In a program use `setNetwork("MY-ID")` on the device. Radios still receive music by frequency, no matter which network ID.

> Note: Devices from older versions of the mod join the network of their owner when they are first loaded.

## Relaying
Radio antenna, radio mast and ender transmitter **forward messages by themselves**. With several antennas you cover great distances. A computer attached to the device can control this:
```lua
local ant = peripheral.find("radio_antenna")
ant.setRelay(false)                     -- stop forwarding
ant.setProtocols({"storage", "chat"})   -- only these protocols (nil = all)
ant.setPassword("secret")               -- only messages with this key
```
The sender sets the key with `enet.setKey("secret")`. This also encrypts the message: only computers with the same key can read it – see [enet](enet). The settings stay stored in the device.

## Sending music
A computer can also send music through the same devices, see [music](music), or pictures and data, see [broadcast](broadcast). This costs every device involved an extra 1 FE/t per 16 blocks of range.

## Radio mast
The mast consists of the **base** at the bottom, **0 to 16 lattice parts** and the **top**. Without a top it doesn't transmit. Every lattice part adds 128 blocks of range – with 16 parts it's 2,432 blocks. The lattice parts alternate red and white by themselves, and you can climb up the ladder.

@items crazypc:radio_mast crazypc:radio_mast_segment crazypc:radio_mast_top

## Ender transmitter
Ender transmitters reach all other ender transmitters in the same world for free. On top of that each one sends to **exactly one other world**: the **item** you put in sets the target and is the fuel at the same time.

| Target world | Item |
|---|---|
| Nether | blaze rod |
| End | ender pearl |
| Overworld | grass block |
| any other world, including modded ones | world shard |

One item lasts for 16 messages. For several worlds you place **several transmitters**: within the same world they pass messages on to each other. Every transmitter can receive from all worlds. For an answer to come back, the transmitter over there needs the item for your world.

Right-click opens the window: it shows the target, messages left, power, other ender transmitters and the mailbox, and lets you turn relaying on and off. Faster without the window: right-click with the item to refill (a different one comes out in exchange), sneak + right-click takes everything out again.

### World shard
The shard leads to any world. An ender pearl and three amethyst shards make four of them. Take it there and **right-click**: the whole stack remembers that world, and its tooltip shows where it sends to. Then put it into the ender transmitter at home. Sneak + right-click in another world changes it.

@items crazypc:dimension_shard

> Tip for modpacks: data packs can give every world its own item – one file in `data/<name>/crazypc/enet_fuel/`, e.g. `{"dimension": "twilightforest:twilight_forest", "item": "twilightforest:naga_scale", "count": 1, "messages": 16}`. With `"count": 0` it is not used up. `"dimension": "*"` sets how long the world shard lasts.

## Chunks and mailbox
Radio mast and ender transmitter **keep their chunk loaded** while they run (costs 25 FE/t extra). Per player this works for at most 4 devices; the configuration (`enet.chunkLoading`, `enet.chunkLimit`) can change that.

If the receiver can't be reached right now (chunk not loaded, computer off), the **last mast or ender transmitter** on the way keeps the message: up to 64 messages for 5 minutes. As soon as the receiver is back, it arrives.

> Note: This only applies to `enet.send` to a specific computer, not to `broadcast`. When the server restarts, the mailbox is empty.
