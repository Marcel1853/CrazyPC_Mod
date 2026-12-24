# Rechen-Beschleuniger
Erledigt schwere Rechenarbeit, für die ein Lua-Programm viel zu lange braucht.

@items crazypc:accelerator

## Aufstellen
Neben den Computer stellen oder mit einem [Netzwerkkabel](leitungen) verbinden. Rechtsklick öffnet das Fenster: Es zeigt die erledigten Aufgaben, und du kannst dort selbst einen Text verschlüsseln und entschlüsseln.

## Verschlüsseln und prüfen
| Funktion | Wirkung |
|---|---|
| `encrypt(text, schlüssel)` | verschlüsselt mit AES, das Ergebnis ist normaler Text |
| `decrypt(text, schlüssel)` | macht es wieder lesbar; `nil` bei falschem Schlüssel |
| `hash(text[, verfahren])` | Prüfsumme: `sha256`, `sha512`, `sha1`, `md5`, `crc32` |
| `hashFile(datei[, verfahren])` | Prüfsumme einer Datei |
| `hmac(text, schlüssel)` | Prüfsumme, die nur mit dem Schlüssel stimmt |
| `random(von, bis)`, `token([bytes])` | nicht vorhersagbare Zahl oder Schlüssel |

```lua
local r = peripheral.find("accelerator")
local geheim = r.encrypt("Das Lager ist unter der Mühle", "mein Passwort")
print(geheim)
print(r.decrypt(geheim, "mein Passwort"))
```

## Packen
`compress(text)` macht lange Texte kleiner, `decompress(text)` holt sie zurück. `encode(text)` und `decode(text)` wandeln in Base64 und zurück.

## Musik verkleinern
`convertAudio(von, nach[, abtastrate, bits])` macht aus mp3, ogg oder wav eine kleine WAV.
```lua
r.convertAudio("/musik/lied.mp3", "/disk/lied.wav", 8000)
```
Mit 8000 und 8 Bit passen etwa 16 Sekunden auf eine Diskette und 4 Minuten auf einen USB-Stick mit 2 MB. Es klingt dann wie aus einem alten Radio.

> Hinweis: Ein Text darf höchstens 2 Millionen Zeichen lang sein, und dein Computer braucht genug RAM dafür.
