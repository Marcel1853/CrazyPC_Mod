# music – Musik
Spielt Musikdateien über alle angeschlossenen [Lautsprecher](lautsprecher). Braucht eine [Soundkarte](soundkarte).

```lua
local ok, fehler = music.play("/musik/lied.mp3")
if not ok then print(fehler) end
os.pullEvent("music_end")
print("Fertig!")
```

## Funktionen
| Funktion | Bedeutung |
|---|---|
| `play(datei)` | spielt eine Datei (mp3, ogg, wav); liefert `true` oder `false` und den Grund |
| `stop()` | beendet die Musik |
| `pause()` / `resume()` | anhalten und weiterspielen |
| `getState()` | Tabelle mit `playing`, `paused`, `file`, `title`, `position`, `length` (Sekunden), `speakers`, `subwoofers`, dazu `broadcast` und `tuned` (Frequenzen, `nil` = aus) |
| `broadcast(frequenz)` | sendet alles, was du abspielst, auf der Frequenz 1–99; ohne Angabe wieder aus |
| `tune(frequenz)` | empfängt eine Frequenz; ohne Angabe wieder aus |
| `isMusic(name)` | ist das eine Musikdatei? |
| `setVolume(0–100)` | Lautstärke, 100 = voll |
| `setBass(0–100)`, `setTreble(0–100)` | Bass und Höhen, 50 = neutral. Ein [Subwoofer](subwoofer) legt unten noch etwas drauf. Übersteuern kann nichts, laute Stellen werden rechtzeitig leiser geregelt |
| `getVolume()`, `getBass()`, `getTreble()` | eingestellte Werte; beim Ausschalten vergisst der Computer sie |
| `getTier()` | Stufe der Soundkarte, 0 = keine |
| `getMaxSpeakers()` | so viele Lautsprecher schafft die Karte |

Am Ende eines Liedes kommt das [Ereignis](ereignisse) `music_end` mit dem Dateinamen. Bei `stop()` kommt es nicht.

## Lieder vom PC der Spieler
Mit Simple Voice Chat liegen die Lieder aus dem Ordner `crazypc_musik` jedes Spielers unter `/spieler/<Name>`, ohne Hochladen (siehe [Radio](radio)):
```lua
for _, lied in ipairs(fs.list("/spieler/Steve")) do print(lied) end
music.play("/spieler/Steve/lied.mp3")
```
`play` kommt sofort zurück. Bis das Lied übertragen ist, steht in `getState()` `loading = true`. Klappt es nicht, kommt `music_end`. Lesen oder kopieren kann man diese Dateien nicht.

## Senden und empfangen
Mit einem [Funkgerät](funk) am Computer wird er zum Radiosender. Lautsprecher braucht er dafür keine:
```lua
music.broadcast(42)
music.play("/musik/lied.mp3")
```
Hören kann das jeder in Reichweite: ein [Radio](radio) auf Empfang oder ein anderer Computer mit Soundkarte, Funkgerät und Lautsprechern:
```lua
music.tune(42)
local _, frequenz, titel = os.pullEvent("music_signal")
print(titel or "kein Sender")
```
- Läuft dasselbe Lied an mehreren Stellen, hörst du es immer nur von der, die bei dir am lautesten ist. So klingt nichts doppelt.
- Wie weit es reicht, bestimmt das Funkgerät. Funkantennen, Sendemasten und Ender-Sender leiten die Musik weiter, sie bleibt aber in ihrer Dimension.
- Senden kostet am Funkgerät (und an jedem, das weiterleitet) **1 FE/t je 16 Blöcke Reichweite** zusätzlich, dazu Rechenzeit und RAM am Computer.
- Für Relais mit Filter heißt das Protokoll `music`. Hat das Relais ein Passwort, setz es vorher mit `enet.setKey`.
- Senden mehrere auf derselben Frequenz, hörst du den nächsten.
- `broadcast` bleibt an, bis du es ausschaltest oder der Computer neu startet. `play` und `stop` beenden den Empfang.

## Dein eigener Player
Das Programm `musik` ist als Vorlage gedacht. Kopiere es und bau es um:
```lua
cp /rom/programs/musik.lua /meinplayer.lua
edit meinplayer.lua
```

> Die Musik läuft im Hintergrund weiter, während dein Programm etwas anderes tut.
