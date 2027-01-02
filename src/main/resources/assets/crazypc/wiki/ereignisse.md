# Ereignisse
Programme warten oft darauf, dass etwas passiert: ein Tastendruck, ein Redstone-Signal, ein Klick auf den Monitor. Dafür gibt es `os.pullEvent()`.

```lua
while true do
  local ereignis, a, b, c = os.pullEvent()
  print(ereignis, a, b, c)
end
```
Mit einem Namen wartet es gezielt: `os.pullEvent("key")`.

## Alle Ereignisse
| Ereignis | Wann |
|---|---|
| `key`, `key_up`, `char`, `paste` | Tastatur |
| `mouse_click`, `mouse_up`, `mouse_drag` | Maus im Terminal – mit Taste, x, y, Pixel-x, Pixel-y und Spieler |
| `mouse_scroll` | Mausrad – mit Richtung (-1 hoch, 1 runter), sonst wie oben |
| `monitor_touch`, `monitor_drag`, `monitor_up` | Berühren, Ziehen, Loslassen auf einem erweiterten [Monitor](monitor) – mit Seite, x, y, Pixel-x, Pixel-y, Spieler und Maustaste (1 links, 2 rechts, 3 Mitte; ohne [Tastatur](tastatur) immer 1) |
| `monitor_move` | Mauszeiger bewegt sich im Tippmodus einer [Tastatur](tastatur) über den Monitor – mit Seite, x, y, Pixel-x, Pixel-y und Spieler |
| `monitor_scroll` | Schleichen + Mausrad auf dem Monitor – mit Seite, Richtung, sonst wie oben |
| `monitor_resize` | ein Monitor hat seine Größe geändert |
| `timer` | ein Wecker aus `os.startTimer(sekunden)` ist abgelaufen |
| `alarm` | die Minecraft-Uhrzeit aus `os.setAlarm(uhrzeit)` ist erreicht, z. B. `18.5` für 18:30 Uhr |
| `redstone` | ein [Redstone](redstone)-Eingang hat sich geändert |
| `peripheral`, `peripheral_detach` | ein Gerät wurde angeschlossen oder entfernt |
| `disk`, `disk_eject` | Medium im [Laufwerk](laufwerk) eingesteckt oder ausgeworfen |
| `overheat` | der Computer ist zu heiß – siehe [Hitze](hitze) |
| `network_message` | eine [Nachricht](network) ist angekommen – mit Absender, Nachricht, Protokoll und ob sie verschlüsselt war |
| `enet_message` | eine [Funknachricht](enet) ist angekommen – mit Absender, Nachricht und Protokoll |
| `broadcast_message` | eine [Sendung](broadcast) ist angekommen – mit Frequenz, Daten, Signal und Absender |
| `web_answer`, `web_message`, `web_open`, `web_closed` | Antwort oder Nachricht aus dem [Internet](web) |
| `music_end` | ein Lied ist zu Ende – mit dem Dateinamen, siehe [music](music) |
| `music_signal` | beim Empfang hat das Lied gewechselt – mit Frequenz und Titel (`nil` = kein Sender), siehe [music](music) |
| `chat` | ein Spieler hat in der Nähe geschrieben – mit Spieler, Text und ob es geheim war, siehe [Chat-Gerät](chatgeraet) |
| `microphone` | jemand fängt an oder hört auf, ins Mikrofon zu sprechen – mit Spieler und `true` oder `false`, siehe [Mikrofon](mikrofon) |
| `keycard`, `keypad` | jemand hat eine Karte vorgehalten oder einen Code eingegeben – siehe [Keycard und Nummernpad](tueren) |
| `printed`, `fax` | der Drucker ist fertig oder hat ein Fax bekommen – siehe [Drucker und Fax](drucker) |
| `phone_ring`, `phone_message`, `phone_end` | das Telefon klingelt, jemand schreibt, Gespräch zu Ende – siehe [Telefon](telefon) |
| `rail_cart`, `rail_cart_left` | eine Lore fährt über den Gleismelder oder verlässt ihn – siehe [Eisenbahn](eisenbahn) |
| `rail_crossing` | Balken des Bahnübergangs ist unten (`true`) oder geht wieder hoch (`false`) |
| `ticket_sold`, `ticket_gate` | ein Fahrschein wurde verkauft, jemand war an der Ticketschranke – siehe [Fahrscheine](fahrscheine) |
| `rail_stopped` | eine Lore wartet auf der Halteschiene – siehe [Eisenbahn](eisenbahn) |
| `train_arrived`, `train_departed`, `train_stuck` | ein Zug kommt an, fährt ab oder findet sein Ziel nicht – siehe [Elektrische Züge](zuege) |
| `rail_switch`, `rail_signal` | Weiche oder Signal hat gewechselt – siehe [Eisenbahn](eisenbahn) |
| `player_enter`, `player_leave` | ein Spieler kommt oder geht – siehe [Sensor-Station](sensorstation) |
| `terminate` | jemand hat Strg+T gedrückt |
