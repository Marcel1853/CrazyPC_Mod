# broadcast – Data and pictures by radio
Sends text, tables and even moving pictures on a frequency from 1 to 99. Everyone in range can listen. The computer needs a [radio device](funk).

## Sending and receiving
```lua
broadcast.send(42, "Hello world!")
```
On the other computer:
```lua
local data, signal = broadcast.receive(42)
print(data, signal)
```

| Function | Meaning |
|---|---|
| `send(frequency, data)` | sends; returns `true`, or `false` and the reason |
| `receive([frequency][, seconds])` | waits for a broadcast; returns data, signal (0–1), sender and frequency, or `nil` when time is up |
| `open(frequency)` / `close([frequency])` | listening on / off (at most 8 at once) |
| `isOpen(frequency)` | is it being listened to? |
| `getBandwidth()` | bytes per second of your radio device |
| `getSize(data)` | how many bytes this broadcast needs |

Every broadcast fires the [event](ereignisse) `broadcast_message`: frequency, data, signal, sender.

## Bandwidth
The better the radio device, the more gets through. If the line is still busy, `send` waits by itself. One broadcast may be at most 16,384 bytes.

| Device | Bytes per second |
|---|---|
| Radio modem | 4,096 |
| Radio antenna | 16,384 |
| Radio mast | 32,768 |
| Ender transmitter | 65,536 |

## Noise
Up to **half the range** everything arrives clean. Beyond that the signal gets weaker: characters are swapped and some broadcasts are lost. Numbers stay intact if the broadcast arrives. A relay in between refreshes the signal.

> Tip: Something important? Send it several times or use [enet](enet), which has no noise.

## Pictures
A picture is a table of rows, as in `gpu.drawImage`. Every character costs one byte:
```lua
broadcast.send(42, {"0ff0", "f00f", "0ff0"})
```
```lua
local picture = broadcast.receive(42)
gpu.drawImage(1, 1, picture, 8)   -- enlarged 8 times
```
Send many pictures in a row and you get a film. The program `tv` does exactly that:
```shell
tv senden 42
tv 42
```
With `tv 42 right` the picture runs on a [monitor](monitor). Your own films are text files: picture rows, then an empty line, then the next picture. Copy `/rom/programs/tv.lua` and change it.

> [Music](music) and pictures may share a frequency – that makes a TV station.
