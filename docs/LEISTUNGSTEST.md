# CrazyPC – Leistungstest

[English](PERFORMANCE.md) · **Deutsch**

Stand: 31.12.2026, Entwicklungsstand nach 0.1.0 (erster Test: 28.12.2026), Minecraft 26.3, NeoForge 26.3.0.113. Die Fassung für Minecraft 1.21.1 wurde nicht gemessen.

**Ergebnis:** Auf dem PC laufen rund 430 Computer, 66 Roboter und 24 Züge gleichzeitig bei vollen 20 TPS. Ein Tick dauert im Schnitt 26 von erlaubten 50 Millisekunden. Ein Mini-PC mit Intel N150 schafft denselben Aufbau als Server mit 33 Millisekunden, dort aber mit kurzen Rucklern.

## Was aufgebaut ist

Eine flache Welt, 512 × 512 Blöcke, alles durchgehend geladen:

- 25 Chunk-Anker, je 7 × 7 Chunks (zusammen 1.225 Chunks)
- 6 komplette Ausstellungen (`/crazypc showcase`), jede mit allen Geräten und Programmen der Mod
- 200 Computer im Dauerbetrieb, je 25 Stück: Primzahlen ohne Pause, Oberfläche mit Balken, Redstone und Dateien, Netzwerk-Rundrufe, dazu je 50 mit bewegter Grafik (20 Bilder je Sekunde) und mit einem Blueprint-Programm
- 36 Roboter mit Wegfindung (A*) in unbekannten Irrgärten, 12 Roboter, die Blöcke setzen und abbauen
- 24 Gleisovale mit je 4 Bahnhöfen, darauf eine programmierte Automatik-Lok mit 6 Kistenloren
- 24 Computer, die je einen Bahnübergang, einen Ticketautomaten und eine Ticketschranke steuern

Gezählt in der fertigen Welt: 431 Computer, 54 Server-Racks, 66 Roboter, 1.590 Monitorblöcke, 1.891 Leitungen, 1.296 Solarpanels, 162 Boxen und Subwoofer; insgesamt 7.181 CrazyPC-Blöcke mit eigener Funktion.

![Roboter suchen ihren Weg durch die Irrgärten](bilder/leistungstest_roboter.jpg)

## Einzelspieler auf dem PC

| | |
|---|---|
| Prozessor | AMD Ryzen 7 5700G, 8 Kerne, 16 Threads |
| Grafik | AMD Radeon Graphics (im Prozessor eingebaut), 2 GB davon fest zugeteilt |
| Arbeitsspeicher | 16 GB, davon 13,5 GB für das System nutzbar; 4 GB für Minecraft |
| Mainboard | Gigabyte A320M-S2H |
| Laufwerk | Samsung SSD 970 EVO Plus 1 TB (NVMe) |
| System | Linux Mint 22.3, Kernel 7.0, Mesa, OpenGL 4.6 |
| Java | 25.0.1 |
| Spiel | Vollbild 1920 × 1080, Sichtweite 12, Simulation 12, ohne VSync |
| Weitere Mods | AppleSkin, Cloth Config, FerriteCore, Jade, JEI, Lithium, Pipez, Simple Voice Chat, Xaeros Minimap und Weltkarte |

Die Aufbauten kamen nacheinander dazu. Alle Zeiten in Millisekunden je Tick, 50 ist die Grenze für 20 TPS.

| Aufbau | Mittel | 95 % | schlechtester Wert (P99) | TPS | Kerne | RAM |
|---|---|---|---|---|---|---|
| Leere Welt | 4,5 | 5,28 | 21,4 | 20 | 1,14 | 2,2 GB |
| + 25 Chunk-Anker | 3,4 | 3,98 | 10,9 | 20 | 0,85 | 2,4 GB |
| + 1 Ausstellung | 6,87 | 8,88 | 27,3 | 20 | 1,24 | 2,5 GB |
| + 6 Ausstellungen | 16,46 | 20,76 | 29,4 | 20 | 2,14 | 3,2 GB |
| + 200 Computer | 24,64 | 33,17 | 42,9 | 20 | 3,38 | 3,2 GB |
| + 48 Roboter | 25,34 | 33,67 | 38,4 | 20 | 3,69 | 3,2 GB |
| + 24 Züge | 26,56 | 34,71 | 42,8 | 20 | 3,7 | 3,2 GB |
| + 24 Bahnübergänge, Ticketautomaten und Ticketschranken = **alles** | 26,6 | 34,71 | 42,4 | 20 | 3,6 | 3,2 GB |
| alles, 5 Minuten Dauerlauf | 26,49 | 34,11 | 128,8 | 20 | 4,15 | 3,2 GB |

„Kerne“ ist die Last des ganzen Spiels, also Server und Grafik zusammen. RAM ist der gesamte belegte Speicher des Spiels.

**Bildrate mit allem:** 98 FPS mit Blick über die Ausstellungen, 427 FPS über das Computerfeld, 517 FPS über die Gleise. Der Prozessor wurde dabei 71 °C warm. Im Dauerlauf gab es keinen Fehler und keine Meldung „Can't keep up“.

## Server auf dem Mini-PC

| | |
|---|---|
| Prozessor | Intel N150, 4 Kerne, bis 3,6 GHz |
| Arbeitsspeicher | 8 GB, davon 4 GB für den Server |
| Laufwerk | SSD mit 256 GB |
| System | Ubuntu 24.04.4, Kernel 6.8, Server in einem Container (Pelican-Panel) |
| Java | 25 |
| Mods | dieselben wie im Einzelspieler |
| Nebenbei | zwei kleine Bots, zusammen etwa 1 % Last |

Aufbau und Reihenfolge sind gleich. Bis auf die letzte Zeile war kein Spieler auf dem Server, die Chunks hielten nur die Chunk-Anker geladen.

| Aufbau | Mittel | 95 % | schlechtester Wert (P99) | TPS | Kerne | RAM |
|---|---|---|---|---|---|---|
| Leere Welt | 0,42 | 0,57 | 7,1 | 20 | 0,04 | 0,8 GB |
| + 25 Chunk-Anker | 5,97 | 7,65 | 10,0 | 20 | 0,13 | 1,1 GB |
| + 1 Ausstellung | 10,93 | 15,22 | 61,5 | 20 | 0,83 | 1,4 GB |
| + 6 Ausstellungen | 22,85 | 34,34 | 65,5 | 20 | 1,82 | 1,6 GB |
| + 200 Computer | 28,3 | 37,84 | 244,8 | 20 | 2,43 | 2,0 GB |
| + 48 Roboter | 29,52 | 42,21 | 56,6 | 20 | 2,43 | 2,0 GB |
| + 24 Züge | 30,39 | 45,05 | 66,6 | 20 | 2,47 | 2,0 GB |
| + 24 Bahnübergänge, Ticketautomaten und Ticketschranken = **alles** | 30,55 | 45,61 | 68,7 | 20 | 2,62 | 2,0 GB |
| alles, 1 Spieler auf dem Server, 5 Minuten | 33,02 | 50,12 | 263,3 | 20 | 2,58 | 2,0 GB |

Im Schnitt hält auch der N150 die 20 TPS. Mit Spieler ist er aber nah an der Grenze: Etwa jeder zwanzigste Tick braucht länger als 50 ms, und einzelne Ruckler dauern bis zu 0,26 Sekunden. Für viele Spieler oder ein großes Modpack zusätzlich reicht die Luft dann nicht mehr. Der Prozessor wurde 68 °C warm. „Can't keep up“ kam einmal, für 2,6 Sekunden, als alle 1.024 Chunks auf einmal neu erzeugt wurden.

Auf dem PC des Spielers waren es im ersten Test dabei 105 bis 657 FPS, denn die Rechenarbeit der Computer übernimmt der Server.

## Vergleich

| Alles zusammen, Dauerlauf mit einem Spieler | Ryzen 7 5700G, Einzelspieler | Intel N150, Server |
|---|---|---|
| Zeit je Tick im Schnitt | 26,5 ms | 33,0 ms |
| 95 % der Ticks unter | 34,1 ms | 50,1 ms |
| RAM | 3,2 GB (Spiel und Welt) | 2,0 GB (nur Welt) |

Dauerrechner bekommen auf dem N150 weniger Rechenzeit. Sie bremsen dort den Tick nicht, werden aber langsamer fertig. Wie viel langsamer, wurde nicht gemessen.

## Vergleich mit dem ersten Test

| Alles, 5 Minuten mit einem Spieler | 28.12.2026 | 31.12.2026 |
|---|---|---|
| Ryzen 7 5700G, Einzelspieler | 27,2 ms | 26,5 ms |
| Intel N150, Server | 33,2 ms | 33,0 ms |

Die Mod ist also trotz 24 weiterer Computer mit neuen Geräten gleich schnell geblieben. Genau gleich ist die Last nicht: Die Züge fahren seit 0.1.0 nur noch halb so schnell.

Auf dem PC lagen einzelne Stufen anders als beim ersten Mal, zum Beispiel 16,5 statt 12,1 ms mit sechs Ausstellungen. Zur Kontrolle lief derselbe Aufbau am selben Tag auch mit den älteren Mod-Dateien: 17,0 ms mit dem Stand vom 28.12., 17,0 ms mit 0.1.0 und 16,9 ms mit dem neuen Stand. Der Unterschied kommt daher nicht von der Mod. Woher er kommt, ist nicht geklärt.

Der erste Bericht nannte 75 Roboter, das war falsch gezählt: Es waren auch damals 66.

## Selbst nachmessen

Die Werkzeuge liegen in beiden Entwicklungszweigen: [26.3](https://github.com/Marcel1853/CrazyPC_Mod/tree/entwicklung/tools/leistung) und [1.21.1](https://github.com/Marcel1853/CrazyPC_Mod/tree/entwicklung-1.21.1/tools/leistung). Alle Messwerte oben stammen von Minecraft 26.3; in 1.21.1 ist bisher nur geprüft, dass der Aufbau läuft.

```
python3 tools/leistung/gen_leistung.py WELTORDNER     # flache Welt, Boden bei y = -61
```

Danach im Spiel der Reihe nach `/function leistung:start`, `leistung:nur_anker`, `leistung:ausstellung1` bis `ausstellung6`, dann noch einmal `leistung:anker`, weil die Ausstellungen fünf Anker überbauen, zum Schluss `leistung:rechner`, `leistung:roboter`, `leistung:zuege` und `leistung:neues`. Nach jedem `leistung:anker` etwa 20 Sekunden warten: Die Chunk-Anker arbeiten erst, wenn ihre Computer hochgefahren sind, und in nicht geladenen Chunks baut Minecraft ohne Fehlermeldung nichts. `tools/leistung/messen.py` fragt eine Minute lang `/tick query` ab.

Die Werte gelten für diesen einen Aufbau und einen Spieler. Test, Programme und Auswertung stammen wie die Mod von Claude Opus 5.6 (Anthropic) über Claude Code.
