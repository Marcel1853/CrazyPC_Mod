# music – Music
Plays music files through all connected [speakers](lautsprecher). Needs a [sound card](soundkarte).

```lua
local ok, err = music.play("/musik/song.mp3")
if not ok then print(err) end
os.pullEvent("music_end")
print("Done!")
```

## Functions
| Function | Meaning |
|---|---|
| `play(file)` | plays a file (mp3, ogg, wav); returns `true`, or `false` and the reason |
| `stop()` | ends the music |
| `pause()` / `resume()` | pause and continue |
| `getState()` | table with `playing`, `paused`, `file`, `title`, `position`, `length` (seconds), `speakers`, `subwoofers`, plus `broadcast` and `tuned` (frequencies, `nil` = off) |
| `broadcast(frequency)` | sends everything you play on frequency 1–99; without a value it is turned off |
| `tune(frequency)` | receives a frequency; without a value it is turned off |
| `isMusic(name)` | is this a music file? |
| `setVolume(0–100)` | volume, 100 = full |
| `setBass(0–100)`, `setTreble(0–100)` | bass and treble, 50 = neutral. A [subwoofer](subwoofer) adds some more at the bottom. Nothing can clip, loud parts are turned down in time |
| `getVolume()`, `getBass()`, `getTreble()` | current values; the computer forgets them when switched off |
| `getTier()` | tier of the sound card, 0 = none |
| `getMaxSpeakers()` | how many speakers the card can handle |

At the end of a song you get the [event](ereignisse) `music_end` with the file name. It does not fire on `stop()`.

## Songs from the players' PCs
With Simple Voice Chat the songs from every player's `crazypc_musik` folder are at `/spieler/<name>`, without uploading (see [Radio](radio)):
```lua
for _, song in ipairs(fs.list("/spieler/Steve")) do print(song) end
music.play("/spieler/Steve/song.mp3")
```
`play` returns at once. Until the song has been transferred, `getState()` contains `loading = true`. If it fails, you get `music_end`. These files cannot be read or copied.

## Sending and receiving
With a [radio device](funk) attached, the computer becomes a radio station. It does not need speakers for that:
```lua
music.broadcast(42)
music.play("/musik/song.mp3")
```
Everyone in range can listen: a [radio](radio) set to receive, or another computer with a sound card, a radio device and speakers:
```lua
music.tune(42)
local _, frequency, title = os.pullEvent("music_signal")
print(title or "no station")
```
- If the same song plays in several places, you only hear it from the one that is loudest where you are. So nothing sounds doubled.
- The radio device decides how far it reaches. Antennas, masts and ender transmitters pass the music on, but it stays in its dimension.
- Sending costs the radio device (and every one passing it on) an extra **1 FE/t per 16 blocks of range**, plus computing time and RAM on the computer.
- For relays with a filter the protocol is called `music`. If the relay has a password, set it first with `enet.setKey`.
- If several stations use the same frequency, you hear the nearest one.
- `broadcast` stays on until you turn it off or the computer restarts. `play` and `stop` end receiving.

## Your own player
The program `musik` is meant as a template. Copy it and change it:
```lua
cp /rom/programs/musik.lua /myplayer.lua
edit myplayer.lua
```

> The music keeps playing in the background while your program does something else.
