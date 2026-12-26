# Lautsprecher
Piepen, Melodien, Tiergeräusche: Der Lautsprecher spielt Noten wie ein Notenblock und jedes Geräusch aus Minecraft.

@items crazypc:speaker

Mehr Bass bekommst du mit dem [Subwoofer](subwoofer). Ganze Lieder spielt er, wenn im Computer eine [Soundkarte](soundkarte) steckt.

Es gibt ihn in vielen Größen, und jede Box hat eigene Regler: siehe [Boxen](boxen).

## Ein kleines Lied
```lua
local s = peripheral.find("speaker")
for _, note in ipairs({12, 14, 16, 17, 19}) do
  s.playNote("harp", 1, note)
  sleep(0.25)
end
s.playSound("minecraft:entity.cat.ambient")
```

## Töne spielen
| Funktion | Werte |
|---|---|
| `playNote(instrument, lautstärke, note)` | Instrumente wie beim Notenblock (harp, bass, bell, flute …), Lautstärke 0–3, Note 0–24 |
| `playSound(name, lautstärke, tonhöhe)` | jedes Minecraft-Geräusch, Tonhöhe 0,5–2 |

> Hinweis: Pro Tick spielt ein Lautsprecher höchstens 8 Töne. Ist das Limit erreicht, liefern die Funktionen `false`.
