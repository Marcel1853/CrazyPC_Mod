# Speaker
Beeps, melodies, animal sounds: the speaker plays notes like a note block and any sound from Minecraft.

@items crazypc:speaker

For more bass, use the [Subwoofer](subwoofer). It plays whole songs if the computer has a [sound card](soundkarte).

It comes in many sizes, and each speaker has its own knobs: see [Speaker Types](boxen).

## A little song
```lua
local s = peripheral.find("speaker")
for _, note in ipairs({12, 14, 16, 17, 19}) do
  s.playNote("harp", 1, note)
  sleep(0.25)
end
s.playSound("minecraft:entity.cat.ambient")
```

## The two functions
| Function | Values |
|---|---|
| `playNote(instrument, volume, note)` | instruments like the note block (harp, bass, bell, flute …), volume 0–3, note 0–24 |
| `playSound(name, volume, pitch)` | any Minecraft sound, pitch 0.5–2 |

> Note: A speaker plays at most 8 sounds per tick. When the limit is reached, the functions return `false`.
