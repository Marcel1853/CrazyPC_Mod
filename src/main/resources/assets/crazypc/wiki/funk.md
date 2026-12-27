# Ender-Netz (Funk)
Mit dem Ender-Netz schicken sich Computer Nachrichten **ohne Leitung** – auch über weite Strecken und sogar in andere Dimensionen. Jedes Funkgerät braucht [Strom](strom), z. B. über eine [Stromleitung](stromnetz).

## Die Geräte
| Gerät | Reichweite | Strom | Weiterleiten |
|---|---|---|---|
| Funkmodul | 64 Blöcke | 5 FE/t | nein |
| Funkantenne | 256 Blöcke | 20 FE/t | ja |
| Sendemast | 384 + 128 je Gitterteil | 40 + 10 je Gitterteil | ja |
| Ender-Sender | alle Ender-Sender der Welt und einer zweiten, vor Ort 128 | 200 FE/t | ja |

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

## Netz-ID: dein eigenes Funknetz
Funkgeräte verbinden sich nur, wenn sie **dieselbe Netz-ID** haben. Jeder Spieler hat eine eigene ID. Alles, was du aufstellst, kommt von selbst in dein Netz, und fremde Geräte bleiben draußen.

Zum Ändern machst du einen Rechtsklick auf das Gerät und drückst **Netz-ID**:
- **Gemeinsames Netz:** Tragt bei allen Geräten dieselbe ID ein. Sie wirkt wie ein Passwort, gib sie also nur Freunden.
- **Offenes Netz:** Ist das Feld leer, verbindet sich das Gerät mit allen anderen offenen Geräten. Der Knopf ist dann orange.
- Die ID sieht und ändert nur, wer das Gerät aufgestellt hat.

Hängen an einem Computer zwei Funkgeräte mit verschiedenen IDs, ist er in beiden Netzen. Im Programm geht es mit `setNetwork("MEINE-ID")` am Gerät. Radios empfangen Musik weiter nach Frequenz, unabhängig von der Netz-ID.

> Hinweis: Geräte aus älteren Versionen der Mod kommen beim ersten Laden in das Netz ihres Besitzers.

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
Ender-Sender erreichen alle anderen Ender-Sender in derselben Welt kostenlos. Dazu sendet jeder in **genau eine andere Welt**: Der **Gegenstand**, den du einlegst, bestimmt das Ziel und ist zugleich der Treibstoff.

| Zielwelt | Gegenstand |
|---|---|
| Nether | Lohenrute |
| End | Enderperle |
| Oberwelt | Grasblock |
| jede andere Welt, auch aus Mods | Weltensplitter |

Ein Stück reicht für 16 Nachrichten. Für mehrere Welten stellst du **mehrere Sender** auf: Stehen sie in derselben Welt, geben sie sich Nachrichten gegenseitig weiter. Empfangen kann jeder Sender aus allen Welten. Damit eine Antwort zurückkommt, braucht der Sender drüben den Gegenstand für deine Welt.

Rechtsklick öffnet das Fenster: Dort siehst du Ziel, übrige Nachrichten, Strom, andere Ender-Sender und den Briefkasten und schaltest das Weiterleiten an und aus. Schneller geht es ohne Fenster: Rechtsklick mit dem Gegenstand füllt nach (ein anderer kommt dafür heraus), Schleichen + Rechtsklick holt alles wieder heraus.

### Weltensplitter
Der Splitter führt in jede Welt. Vier Stück stellst du aus einer Enderperle und drei Amethystscherben her. Nimm ihn mit dorthin und mach einen **Rechtsklick**: Der ganze Stapel merkt sich diese Welt, und in der Beschreibung steht, wohin er sendet. Danach legst du ihn zu Hause in den Ender-Sender. Schleichen + Rechtsklick in einer anderen Welt stellt ihn um.

@items crazypc:dimension_shard

> Tipp für Modpacks: Datenpakete können jeder Welt einen eigenen Gegenstand geben – eine Datei in `data/<name>/crazypc/enet_fuel/`, z. B. `{"dimension": "twilightforest:twilight_forest", "item": "twilightforest:naga_scale", "count": 1, "messages": 16}`. Bei `"count": 0` wird er nicht verbraucht. `"dimension": "*"` legt fest, wie weit der Weltensplitter reicht.

## Chunks und Briefkasten
Sendemast und Ender-Sender halten **ihren Chunk geladen**, solange sie laufen (kostet 25 FE/t extra). Je Spieler geht das bei höchstens 4 Geräten; in den [Einstellungen](einstellungen) auf der Seite **Geräte** lässt sich das ändern.

Ist der Empfänger gerade nicht erreichbar (Chunk nicht geladen, Computer aus), hebt der **letzte Mast oder Ender-Sender** auf dem Weg die Nachricht auf: bis zu 64 Nachrichten für 5 Minuten. Sobald der Empfänger wieder da ist, kommt sie an.

> Hinweis: Das gilt nur für `enet.send` an einen bestimmten Computer, nicht für `broadcast`. Bei einem Neustart des Servers ist der Briefkasten leer.
