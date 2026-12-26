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
| `receive([protokoll][, sekunden])` | warten, liefert `von, nachricht, protokoll, verschluesselt` – oder `nil` nach der Wartezeit |
| `host(protokoll, name)` / `unhost(protokoll)` | Dienst anbieten / nicht mehr anbieten |
| `lookup(protokoll[, name])` | mit Name: ID des Computers; ohne: alle IDs, die den Dienst anbieten |
| `setKey(schluessel)` | verschlüsselt mit diesem Schlüssel; gilt auch als Passwort für Relais (`nil` = keiner) |
| `isEncrypted()` | werden meine Nachrichten verschlüsselt? |

Jede Nachricht kommt als [Ereignis](ereignisse) `enet_message` mit Absender, Nachricht, Protokoll und `true`, wenn sie verschlüsselt war, an.

## Verschlüsseln
Ohne Schutz liest jeder in Reichweite mit, was du mit `broadcast` schickst. Dagegen hilft einer dieser beiden Wege:

- **Sicherheitsblock:** Hängt einer in deinem Netz, ist alles automatisch verschlüsselt. Lesen können es nur deine eigenen geschützten Netze und die von Spielern, die ihr euch gegenseitig im [Sicherheitsblock](netzwerkgeraete) erlaubt habt.
- **Schlüssel:** Setze auf allen Computern, die zusammengehören, denselben: `enet.setKey("geheim")`. Er geht vor und gilt auch ohne Sicherheitsblock. Nach einem Neustart setzt ihn dein Programm neu.

Das wirkt in beide Richtungen: Ein geschützter Computer nimmt auch keine Nachrichten von Fremden an, und `lookup` zeigt ihnen seine Dienste nicht. Fremde Relais leiten Verschlüsseltes weiter, können es aber nicht lesen.

> Hinweis: [Musik](music) und [broadcast](broadcast) sind Rundfunk. Dort hört weiter jeder mit, der die Frequenz einstellt.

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
| `getTarget()` | nur Ender-Sender: Zielwelt, z. B. `"minecraft:the_nether"`, oder `nil` |
| `getMessagesLeft()` | nur Ender-Sender: so viele Nachrichten reicht der Treibstoff (`math.huge` = unbegrenzt) |
| `getFuel()` | nur Ender-Sender: `{["minecraft:blaze_rod"] = 12}` |
