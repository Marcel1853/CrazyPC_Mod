# Chat-Gerät
Dein Computer liest mit, was Spieler in der Nähe schreiben, und antwortet im Chat.

@items crazypc:chat_station

## Aufstellen
Stell es neben den Computer oder verbinde es mit einem [Netzwerkkabel](leitungen). Rechtsklick öffnet das Fenster: Dort stellst du den Namen und das Geheimzeichen ein und schickst eine Testnachricht. Es hört **64 Blöcke** weit. Ein Serverbesitzer kann das ändern.

## Befehle
| Funktion | Wirkung |
|---|---|
| `say(text[, umkreis])` | schreibt allen in der Nähe |
| `sayAll(text)` | schreibt allen auf dem Server, höchstens alle 5 Sekunden |
| `tell(spieler, text)` | schreibt nur einem Spieler |
| `toast(spieler, titel, text)` | blendet oben rechts einen Hinweis ein |
| `setName(name)`, `getName()` | Name vor den Nachrichten |
| `setSecretPrefix("!")` | deine Nachrichten mit `!` am Anfang sieht nur der Computer |
| `getRange()` | wie weit es hört |

`say`, `sayAll`, `tell` und `toast` geben `true` zurück oder `false` und den Grund. Mit `tell` und `toast` erreichst du Spieler in der Nähe, dich selbst überall.

## Auf Nachrichten hören
```lua
local chat = peripheral.find("chat_station")
chat.setSecretPrefix("!")
while true do
  local _, spieler, text, geheim = os.pullEvent("chat")
  if geheim and text == "tor auf" then
    redstone.setOutput("back", true)
    chat.tell(spieler, "Das Tor ist offen")
  end
end
```

> Hinweis: Vor jeder Nachricht steht der Name des Geräts. Fährst du mit der Maus darüber, siehst du, wem es gehört und wo es steht. Private Nachrichten zwischen Spielern hört es nicht. Nach 5 Nachrichten hintereinander kommt nur noch eine pro Sekunde durch.
