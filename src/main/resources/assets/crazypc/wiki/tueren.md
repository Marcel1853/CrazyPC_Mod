# Keycard und Nummernpad
Türen, die nur mit der richtigen Karte oder dem richtigen Code aufgehen. Gesteuert werden sie immer vom Computer.

@items crazypc:keycard crazypc:card_reader crazypc:keypad

## In vier Schritten
1. Häng Kartenleser oder Nummernpad an die Wand direkt neben eine **Eisentür**.
2. Verbinde es mit einem Computer: direkt daneben oder mit einem [Netzwerkkabel](leitungen).
3. Lern eine Karte an oder leg einen Code fest (siehe unten).
4. Starte am Computer `tuer`. Mit `tuer autostart` läuft das Programm bei jedem Einschalten.

Öffnet das Programm die Tür, gibt das Schloss ein Redstone-Signal wie ein Knopf, auch durch den Block dahinter. Grün heißt offen, Rot heißt abgelehnt. Ist der Computer aus, bleibt die Tür zu.

## Kartenleser
- **Anlernen:** Halte als Besitzer eine neue Karte davor (Rechtsklick).
- **Namen:** Benenne die Karte am Amboss, dann steht der Name in der Liste.
- **Binden:** Schleichen + Rechtsklick mit der Karte in der Hand bindet sie an dich. Bei anderen Spielern gilt sie dann als unbekannt. Noch einmal löst die Bindung, das kann nur der gebundene Spieler.
- **Verloren?** Rechtsklick mit leerer Hand öffnet das Fenster. Ein Klick auf × sperrt die Karte.

Das Fenster zeigt zu jeder Karte, an wen sie gebunden ist, und darunter, wer **zuletzt** da war. Beim Nummernpad steht das unter Einstellungen.

Eine Karte geht an beliebig vielen Türen, ein Kartenleser merkt sich bis zu 100 Karten.

## Nummernpad
Einen Code mit 3 bis 8 Ziffern legst du unter **Einstellungen** fest. Tippen geht auch mit der Tastatur. Lehnt der Computer dreimal ab, sperrt sich das Pad 15 Sekunden, danach jedes Mal doppelt so lange, höchstens 4 Minuten.

## Einstellungen
| Einstellung | Wirkung |
|---|---|
| Tür bleibt offen | 1 bis 60 Sekunden, ∞ = bis dein Programm sie schließt |
| Sicherheitsblock gilt | wer in deinem [Sicherheitsblock](netzwerkgeraete) erlaubt ist, braucht weder Karte noch Code |
| Computer | dieser Computer steuert die Tür, der grüne Punkt heißt: er läuft |

Der Computer, der zuerst angeschlossen ist, gehört fest zum Schloss. Andere werden abgewiesen, so kann niemand deine Tür mit seinem eigenen Computer öffnen. Nach einem Umbau klickst du im Fenster auf die Zeile **Computer**, dann gilt der neue.

## Eigenes Programm
| Funktion | Wirkung |
|---|---|
| `open([sekunden])`, `close()`, `isOpen()` | Tür öffnen, schließen, nachsehen |
| `deny()` | rot leuchten und brummen |
| `setTime(sekunden)`, `getTime()` | so lange bleibt sie offen |
| `getCards()`, `addCard(nummer[, name])`, `removeCard(nummer)` | Karten am Kartenleser, `getCards()` liefert `{id, name, player}` |
| `setCode("1234")`, `hasCode()` | Code am Nummernpad |

```lua
local leser = peripheral.find("card_reader")
while true do
  local _, nummer, name, spieler, bekannt = os.pullEvent("keycard")
  if bekannt then leser.open(3) else leser.deny() end
  print(spieler .. " mit Karte " .. nummer)
end
```

Als letzten Wert liefert `keycard` nach dem Gerätenamen den Spieler, an den die Karte gebunden ist. Das Nummernpad meldet `keypad` mit Code, Spieler und ob er zum eingestellten Code passt. Du kannst also auch jedem Spieler einen eigenen Code geben. Im Blueprint gibt es dafür die Bausteine **Keycard gelesen**, **Code eingegeben**, **Tür öffnen** und **Tür ablehnen**.

> Hinweis: Ein Redstone-Signal von außen öffnet eine Eisentür trotzdem, und Wände kann man abbauen. Hängt das Schloss am Netz deines Sicherheitsblocks, kann es kein Fremder abbauen.
