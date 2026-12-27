# Radio
Music for your base: the radio plays music discs and your own music as MP3, OGG or WAV.

@items crazypc:radio

Right-click opens the radio window. The top shows the current song (and the frequency while receiving); below is the slot for a music disc or a USB stick.

While it plays, the radio needs **2 FE/t** – from a [power conduit](stromnetz) or a power source right next to it. The built-in buffer lasts for a good minute and a half. When it is empty, the radio falls silent and continues by itself once power is back.

## Where does the music come from?
| In the slot | The radio plays |
|---|---|
| Music disc | the disc, over and over |
| USB stick | every song on the stick, one after another |
| nothing | the world's music folder |

A newly placed radio is silent. It plays as soon as you press play or insert something.

**Music folder:** Copy your files into the folder `crazypc/musik` inside the world folder (in single player `saves/<world>/crazypc/musik`). The radio picks them up within a second; subfolders work too.

**USB stick:** Each stick has its own folder `crazypc/drives/<number>` inside the world folder. The number is shown in the stick's tooltip.

Other players receive the songs from the server automatically, with a short delay the first time. They are stored in the folder `crazypc_musik_cache` and not transferred again. A file may be at most 40 MB.

## With Simple Voice Chat
If the mod **Simple Voice Chat** is installed on the server and the client, your own music plays through the voice chat: everyone hears the same moment and nothing has to be downloaded. You then set the volume in the voice chat menu under "Radio (CrazyPC)". Players without Simple Voice Chat, or with it muted, hear the music through the download as usual.

> On a dedicated server (not single player) only MP3 and WAV go through the voice chat; OGG songs use the download there.

## Songs from your PC
With **Simple Voice Chat** you do not have to upload anything to the server:
1. Put your songs into the folder `crazypc_musik` in your Minecraft profile. It appears as soon as you join a world or a server. Subfolders do not count.
2. Leave the slot of the radio empty and press **PC** in the radio window.
3. Press play. The song now travels to the server and starts as soon as it has arrived.

- Everyone nearby with Simple Voice Chat can listen. Without the mod there is no button, and nobody receives your file.
- The server deletes the songs again at its next start. When you leave the server, they are gone.
- Other players see the names of your songs and can play them on computers, too. Only put in what everyone may see.
- On a computer they are at `/spieler/<name>`, see [music](music).

**For server owners:** Music through the voice chat costs the server computing time. These commands limit it, they take effect at once and are saved:

| Command | Effect |
|---|---|
| `/crazypc sound` | opens the [Sound](ton) window, everything there works with the mouse |
| `/crazypc voice` | shows what currently applies |
| `/crazypc voice off` / `on` | voice chat for CrazyPC off or on; off means music plays through Minecraft |
| `/crazypc voice listed` | only players on the list use the voice chat |
| `/crazypc voice everyone` | everyone again |
| `/crazypc voice add <player>` / `remove <player>` | change the list |

Players who are not on the list still hear the music, just through the download. Talking to friends always works, Simple Voice Chat handles that itself.

## Receiving broadcasts
The button on the right switches between **playing** your own music ("Abspielen") and **receiving** ("Empfang"). While receiving, set a frequency from 1 to 99 with the **−** and **+** buttons, or with the mouse wheel over the display (hold Shift for steps of ten). The radio then plays along with whatever a computer sends on that frequency.

If a computer broadcasts from a network with a [security block](netzwerkgeraete), you only receive it if you have at least the **Listen** level there.

The radio itself cannot send: for that you need a [computer with a sound card and a radio device](music).

## Control with Lua
```lua
local r = peripheral.find("radio")
for i, title in ipairs(r.list()) do print(i, title) end
r.select(2)            -- play song 2
print(r.getState().title)
```

| Function | Meaning |
|---|---|
| `play()` / `stop()` | playback on or off |
| `next()` / `previous()` | next / previous song |
| `select(n)` | play song number n from `list()` |
| `list()` | titles of all songs in the source |
| `getState()` | table with `playing`, `powered`, `title`, `frequency`, `volume`, `mode`, `source`, `track`, and for your own songs also `position` and `length` in seconds |
| `setFrequency(f)` / `getFrequency()` | frequency 1–99 |
| `setVolume(v)` / `getVolume()` | volume of this radio, 0–100 |
| `setMode("play"/"receive")` | own music or receive |

## Volume
Every radio has its own slider at the bottom right of its window: drag it or use the mouse wheel. It applies to everyone hearing this radio, also while receiving. Minecraft plays music discs itself, so they always have the same volume.

> To turn radios down just for yourself, use Minecraft's settings under "Jukebox/Note Blocks".
