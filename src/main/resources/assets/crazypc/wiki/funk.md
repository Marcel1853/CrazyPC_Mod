# Ender-Netz (Funk)
Mit dem Ender-Netz schicken sich Computer Nachrichten **ohne Leitung** – auch über weite Strecken und sogar in andere Dimensionen. Jedes Funkgerät braucht [Strom](strom), z. B. über eine [Stromleitung](stromnetz).

## Die Geräte
| Gerät | Reichweite | Strom | Weiterleiten |
|---|---|---|---|
| Funkmodul | 64 Blöcke | 5 FE/t | nein |
| Funkantenne | 256 Blöcke | 20 FE/t | ja |
| Sendemast | 384 + 128 je Gitterteil | 40 + 10 je Gitterteil | ja |
| Ender-Sender | alle Ender-Sender, vor Ort 128 | 200 FE/t | ja |

@items crazypc:radio_modem crazypc:radio_antenna crazypc:radio_mast crazypc:ender_transmitter

Die **Reichweite zählt beim Sender**: Eine Antenne erreicht alles im Umkreis von 256 Blöcken – auch ein kleines Funkmodul, das selbst nur 64 Blöcke weit funkt.

## Computer anschließen
Stell das Funkgerät direkt neben den Computer oder verbinde es mit einer [Netzwerkleitung](leitungen). Dann im Programm:
```lua
enet.open()
enet.broadcast("Hallo!")
```
Mehr dazu unter [enet – Funknachrichten](enet).

**Rechtsklick** auf ein Funkgerät öffnet sein Fenster: Strom, Reichweite, andere Funkgeräte in Reichweite und angeschlossene Computer. Bei Funkantenne und Sendemast schaltest du dort auch das Weiterleiten um.

## Weiterleiten (Relais)
Funkantenne, Sendemast und Ender-Sender leiten Nachrichten **von selbst weiter**. So kommst du mit mehreren Antennen über große Strecken. Hängt ein Computer am Gerät, kann er das steuern:
```lua
local ant = peripheral.find("radio_antenna")
ant.setRelay(false)                  -- nichts mehr weiterleiten
ant.setProtocols({"lager", "chat"})  -- nur diese Protokolle (nil = alle)
ant.setPassword("geheim")            -- nur Nachrichten mit diesem Schlüssel
```
Der Absender setzt den Schlüssel mit `enet.setKey("geheim")`. Damit ist die Nachricht auch verschlüsselt: Lesen kann sie nur, wer denselben Schlüssel hat – siehe [enet](enet). Die Einstellungen bleiben im Gerät gespeichert.

## Musik senden
Über dieselben Geräte sendet ein Computer auch Musik, siehe [music](music), oder Bilder und Daten, siehe [broadcast](broadcast). Das kostet jedes beteiligte Gerät zusätzlich 1 FE/t je 16 Blöcke Reichweite.

## Sendemast
Der Mast besteht aus dem **Sockel** unten, **0 bis 16 Gitterteilen** und der **Spitze** oben. Ohne Spitze funkt er nicht. Jedes Gitterteil bringt 128 Blöcke mehr Reichweite – mit 16 Teilen sind es 2 432 Blöcke. Die Gitterteile wechseln von selbst rot und weiß, und an der Leiter kannst du hochklettern.

@items crazypc:radio_mast crazypc:radio_mast_segment crazypc:radio_mast_top

## Ender-Sender
Ender-Sender erreichen alle anderen Ender-Sender: in derselben Dimension kostenlos, in anderen Dimensionen gegen **Treibstoff**. Rechtsklick öffnet das Fenster: Dort siehst du Strom, andere Ender-Sender, den Briefkasten und wie viele Nachrichten der Treibstoff noch reicht. Du legst Treibstoff ein, nimmst ihn heraus und schaltest das Weiterleiten an und aus.

Schneller geht es ohne Fenster: Rechtsklick mit dem Item füllt nach, Schleichen + Rechtsklick holt alles wieder heraus.

| Zieldimension | Treibstoff |
|---|---|
| Nether | 1 Lohenrute für 16 Nachrichten |
| End | 1 Enderperle für 16 Nachrichten |
| Oberwelt und andere | 1 Enderperle für 8 Nachrichten |

> Tipp: Datenpakete können das ändern – je Dimension eine Datei in `data/<name>/crazypc/enet_fuel/`, z. B. `{"dimension": "minecraft:the_nether", "item": "minecraft:blaze_rod", "count": 1, "messages": 16}`. `"dimension": "*"` gilt für alle übrigen Dimensionen, `"count": 0` macht sie kostenlos.

## Chunks und Briefkasten
Sendemast und Ender-Sender halten **ihren Chunk geladen**, solange sie laufen (kostet 25 FE/t extra). Je Spieler geht das bei höchstens 4 Geräten; in der Konfiguration (`enet.chunkLoading`, `enet.chunkLimit`) lässt sich das ändern.

Ist der Empfänger gerade nicht erreichbar (Chunk nicht geladen, Computer aus), hebt der **letzte Mast oder Ender-Sender** auf dem Weg die Nachricht auf: bis zu 64 Nachrichten für 5 Minuten. Sobald der Empfänger wieder da ist, kommt sie an.

> Hinweis: Das gilt nur für `enet.send` an einen bestimmten Computer, nicht für `broadcast`. Bei einem Neustart des Servers ist der Briefkasten leer.
