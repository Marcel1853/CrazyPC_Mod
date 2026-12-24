# enet – Funknachrichten
Nachrichten über das [Ender-Netz](funk). Der Computer braucht ein Funkgerät mit Strom – direkt daneben oder über eine Netzwerkleitung.

```lua
-- Server: bietet den Dienst "wetter" unter dem Namen "zentrale" an
enet.open()
enet.host("wetter", "zentrale")
while true do
  local von, frage = enet.receive("wetter")
  enet.send(von, {regen = true}, "wetter")
end

-- Client
enet.open()
local id = enet.lookup("wetter", "zentrale")
enet.send(id, "Wie wird das Wetter?", "wetter")
local _, antwort = enet.receive("wetter", 5)
```

## Die Funktionen
| Funktion | Wirkung |
|---|---|
| `open()` | Empfang einschalten; `false`, wenn kein Funkgerät mit Strom da ist |
| `close()` / `isOpen()` | Empfang aus / an? |
| `isAvailable()` | hängt ein Funkgerät mit Strom am Computer? |
| `getRange()` | größte Reichweite der angeschlossenen Geräte |
| `send(id, nachricht[, protokoll])` | an einen Computer schicken, liefert `true`, wenn er sie bekommen hat |
| `broadcast(nachricht[, protokoll])` | an alle in Reichweite, liefert die Anzahl |
| `receive([protokoll][, sekunden])` | warten, liefert `von, nachricht, protokoll` – oder `nil` nach der Wartezeit |
| `host(protokoll, name)` / `unhost(protokoll)` | Dienst anbieten / nicht mehr anbieten |
| `lookup(protokoll[, name])` | mit Name: ID des Computers; ohne: alle IDs, die den Dienst anbieten |
| `setKey(schluessel)` | Schlüssel für Relais mit Passwort (`nil` = keiner) |

Jede Nachricht kommt als [Ereignis](ereignisse) `enet_message` mit Absender, Nachricht und Protokoll an.

> Hinweis: Senden und Suchen gehen erst nach `enet.open()`. Kommt `send` nicht an, hebt ein Sendemast oder Ender-Sender auf dem Weg die Nachricht kurz auf – siehe [Briefkasten](funk).

## Funkgerät als Peripherie
`peripheral.find("radio_modem")` (oder `radio_antenna`, `radio_mast`, `ender_transmitter`) liefert:

| Methode | Wirkung |
|---|---|
| `isActive()`, `getRange()`, `getKind()` | läuft es?, Reichweite, Art |
| `getEnergy()`, `getEnergyCapacity()`, `getEnergyUsage()` | Strom |
| `isRelay()`, `setRelay(an)` | Weiterleiten (nicht beim Funkmodul) |
| `setProtocols(liste)`, `getProtocols()` | nur diese Protokolle weiterleiten (`nil` = alle) |
| `setPassword(text)`, `hasPassword()` | nur Nachrichten mit passendem Schlüssel weiterleiten |
| `getSegments()`, `isComplete()` | nur Sendemast |
| `getMailCount()`, `isChunkLoaded()` | Sendemast und Ender-Sender |
| `getFuel()` | nur Ender-Sender: `{["minecraft:blaze_rod"] = 12, …}` |
