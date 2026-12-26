# Mikrofon
Stell dich davor und sprich: Deine Stimme kommt aus allen Boxen des angeschlossenen Computers. So machst du Durchsagen am Bahnhof, auf der Bühne oder im ganzen Haus.

@items crazypc:microphone crazypc:microphone_stand

Es gibt zwei Bauformen, beide können dasselbe: das **Mikrofon** für den Tisch und den **Mikrofonständer** für Boden und Bühne, mit dem Mikrofon auf Kopfhöhe.

> Dafür brauchen Server und Spieler die Mod **Simple Voice Chat**. Du sprichst mit dem Mikrofon, das du dort eingestellt hast. Ohne die Mod ist der Block Dekoration.

## Aufstellen
1. Stell das Mikrofon neben den Computer oder verbinde es mit einem [Netzwerkkabel](leitungen).
2. Der Computer braucht eine [Soundkarte](soundkarte) und mindestens eine [Box](boxen). Die Soundkarte bestimmt, wie viele Boxen mitspielen.
3. Leuchtet der Ring rot, ist es bereit. Stell dich davor und sprich.

Sprichst du hinein, erscheint kurz ein Hinweis über deiner Schnellleiste. So merkst du es auch, wenn du nur zufällig danebenstehst.

## Einstellen
Rechtsklick öffnet das Fenster.

| Einstellung | Wirkung |
|---|---|
| Eingeschaltet | aus heißt: Niemand ist zu hören |
| Hört im Umkreis von | 1 bis 8 Blöcke, normal sind 3 |
| Lautstärke | 0 bis 200 % für die Stimme, dazu kommt der Regler jeder Box |
| Musik beim Sprechen leiser | Musik dieses Computers wird leiser, solange jemand spricht |
| Sprecher hört sich selbst | normal aus; gut, um es allein auszuprobieren |

Im Menü von Simple Voice Chat gibt es dazu den Regler **Mikrofon (CrazyPC)**. Er gilt nur für dich.

## Wer hört was?
- Jeder hört die Stimme nur aus der Box, die bei ihm am lautesten ist. Wie weit sie reicht, hängt von der Box ab.
- Wer höchstens 8 Blöcke neben dem Sprecher steht, hört ihn direkt und nicht noch einmal aus der Box.
- Wer in einer geschlossenen Gruppe von Simple Voice Chat spricht, ist nicht über die Boxen zu hören.

## Befehle
| Funktion | Wirkung |
|---|---|
| `setOn(ja)`, `isOn()` | ein- und ausschalten |
| `setVolume(prozent)`, `getVolume()` | Lautstärke der Stimme |
| `setRange(blöcke)`, `getRange()` | wie weit es hört |
| `getTalker()` | wer gerade spricht, sonst `nil` |

Eine Lampe, die leuchtet, solange jemand spricht:
```lua
while true do
  local _, spieler, spricht = os.pullEvent("microphone")
  redstone.setOutput("back", spricht)
  if spricht then print(spieler .. " spricht") end
end
```
