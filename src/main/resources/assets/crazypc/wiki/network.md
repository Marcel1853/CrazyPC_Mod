# network – Nachrichten
Computer und Server am selben [Netzwerk](netzwerk) schicken sich Nachrichten. Eine Nachricht darf Text, Zahlen, Wahrheitswerte und Tabellen enthalten.

```lua
-- Sender
local id = network.lookup("lager")       -- Computer mit dem Namen "lager"
network.send(id, {befehl = "zaehlen", item = "eisen"}, "lager")

-- Empfänger
while true do
  local von, nachricht = network.receive("lager")
  print(von .. " will: " .. nachricht.befehl)
end
```

## Die Funktionen
| Funktion | Wirkung |
|---|---|
| `isConnected()` | hängt eine Netzwerkleitung am Computer? |
| `getID()` | die eigene Computer-ID |
| `getComputers()` | Liste der anderen Computer: `{id, label, on}` |
| `lookup(name)` | ID eines Computers anhand seines Namens (Label) |
| `send(id, nachricht[, protokoll])` | an einen Computer schicken, liefert `true` bei Erfolg |
| `broadcast(nachricht[, protokoll])` | an alle schicken, liefert die Anzahl |
| `receive([protokoll][, sekunden])` | warten, liefert `von, nachricht, protokoll` – oder `nil` nach der Wartezeit |
| `getEnergyUsage()` | Stromverbrauch aller Geräte im Netz zusammen, in FE pro Tick |
| `getEnergyDevices()` | dieselben Geräte einzeln: Liste mit `{name, type, usage, on}` |
| `getCooling()` | Zustand der [Wasserkühlung](wasserkuehlung) am Computer |

> Tipp: Das Protokoll ist ein frei gewählter Name. Damit hält ein Programm seine Nachrichten von anderen getrennt.

Jede Nachricht kommt auch als [Ereignis](ereignisse) `network_message` mit Absender, Nachricht und Protokoll an.

> Hinweis: Den Namen eines Computers setzt du mit `label set name` im Terminal oder mit `os.setComputerLabel("name")`.

> Tipp: Ohne Leitung geht es per Funk – siehe [enet – Funknachrichten](enet).
