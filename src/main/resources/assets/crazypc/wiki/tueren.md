# Keycard und Nummernpad
Türen, die nur mit der richtigen Karte oder dem richtigen Code aufgehen. Ein Programm brauchst du dafür nicht.

@items crazypc:keycard crazypc:card_reader crazypc:keypad

## Aufstellen
Häng Kartenleser oder Nummernpad an die Wand direkt neben eine **Eisentür**. Beide geben ein Redstone-Signal wie ein Knopf, auch durch den Block dahinter. Grün heißt offen, Rot heißt abgelehnt.

## Kartenleser
- **Anlernen:** Halte als Besitzer eine neue Karte davor (Rechtsklick). Ab jetzt öffnet sie die Tür.
- **Namen:** Benenne die Karte am Amboss, dann steht der Name in der Liste.
- **Verloren?** Rechtsklick mit leerer Hand öffnet das Fenster. Ein Klick auf × sperrt die Karte.

Eine Karte kann beliebig viele Türen öffnen, ein Kartenleser merkt sich bis zu 100 Karten.

## Nummernpad
Beim ersten Öffnen legst du einen Code mit 3 bis 8 Ziffern fest. Tippen geht auch mit der Tastatur. Nach 3 falschen Versuchen sperrt sich das Pad 15 Sekunden, danach jedes Mal doppelt so lange, höchstens 4 Minuten.

## Einstellungen
| Einstellung | Wirkung |
|---|---|
| Tür bleibt offen | 1 bis 60 Sekunden, ∞ = offen bis zum nächsten Mal |
| Sicherheitsblock gilt | wer in deinem [Sicherheitsblock](netzwerkgeraete) erlaubt ist, öffnet mit einem Klick |
| Computer darf steuern | koppelt die Computer, die gerade angeschlossen sind |

## Mit einem Programm
Schließ zuerst den Computer an und schalte dann im Fenster **Computer darf steuern** ein. Computer, die später dazukommen, werden abgewiesen. So kann niemand deine Tür mit seinem eigenen Computer öffnen.

| Funktion | Wirkung |
|---|---|
| `open([sekunden])`, `close()`, `isOpen()` | Tür öffnen, schließen, nachsehen |
| `deny()` | rot leuchten und brummen |
| `setTime(sekunden)`, `getTime()` | so lange bleibt sie offen |
| `setManual(true)` | nur noch melden, dein Programm entscheidet |
| `getCards()`, `addCard(nummer[, name])`, `removeCard(nummer)` | Karten am Kartenleser |
| `setCode("1234")`, `hasCode()` | Code am Nummernpad |

```lua
local leser = peripheral.find("card_reader")
while true do
  local _, nummer, name, spieler, bekannt = os.pullEvent("keycard")
  print(spieler .. " mit Karte " .. nummer .. ": " .. (bekannt and "offen" or "abgelehnt"))
end
```

Das Nummernpad meldet `keypad` mit Code, Spieler und ob er richtig war. Den Code bekommt dein Programm nur nach `setManual(true)`, sonst ist er leer.

> Hinweis: Ein Redstone-Signal von außen öffnet eine Eisentür trotzdem, und Wände kann man abbauen. Hängt das Schloss am Netz deines Sicherheitsblocks, kann es kein Fremder abbauen.
