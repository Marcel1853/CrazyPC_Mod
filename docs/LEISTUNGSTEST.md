# CrazyPC – Leistungstest

Stand: 28.12.2026, Entwicklungsstand nach 0.0.4 (mit elektrischen Zügen), Minecraft 26.3, NeoForge 26.3.0.113.

**Ergebnis:** Auf dem PC laufen knapp 400 Computer, 75 Roboter und 24 Züge gleichzeitig bei vollen 20 TPS. Ein Tick dauert im Schnitt 27 von erlaubten 50 Millisekunden.

## Was aufgebaut ist

Eine flache Welt, 512 × 512 Blöcke, alles durchgehend geladen:

- 25 Chunk-Anker, je 7 × 7 Chunks (zusammen 1.225 Chunks)
- 6 komplette Ausstellungen (`/crazypc showcase`), jede mit allen Geräten und Programmen der Mod
- 200 Computer im Dauerbetrieb, je 25 Stück: Primzahlen ohne Pause, Oberfläche mit Balken, Redstone und Dateien, Netzwerk-Rundrufe, dazu je 50 mit bewegter Grafik (20 Bilder je Sekunde) und mit einem Blueprint-Programm
- 36 Roboter mit Wegfindung (A*) in unbekannten Irrgärten, 12 Roboter, die Blöcke setzen und abbauen
- 24 Gleisovale mit je 4 Bahnhöfen, darauf eine programmierte Automatik-Lok mit 6 Kistenloren

Gezählt in der fertigen Welt: 397 Computer, 54 Server-Racks, 75 Roboter, 1.566 Monitorblöcke, 1.891 Leitungen, 1.296 Solarpanels, 162 Boxen und Subwoofer; insgesamt 6.992 CrazyPC-Blöcke mit eigener Funktion.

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
| Leere Welt | 4,04 | 5,09 | 10,3 | 20 | 1,4 | 2,2 GB |
| + 25 Chunk-Anker | 3,41 | 4,4 | 13,8 | 20 | 1,34 | 2,2 GB |
| + 1 Ausstellung | 5,4 | 7,23 | 16,3 | 20 | 1,92 | 2,3 GB |
| + 6 Ausstellungen | 12,08 | 15,63 | 25,3 | 20 | 2,63 | 3,2 GB |
| + 200 Computer | 22,52 | 29,29 | 35,4 | 20 | 4,05 | 3,2 GB |
| + 48 Roboter | 22,73 | 29,28 | 35,9 | 20 | 4,26 | 3,2 GB |
| + 24 Züge = **alles** | 26,78 | 33,89 | 121,9 | 20 | 4,25 | 3,2 GB |
| alles, 5 Minuten Dauerlauf | 27,15 | 34,88 | 130,9 | 20 | 3,69 | 3,2 GB |

„Kerne“ ist die Last des ganzen Spiels, also Server und Grafik zusammen. RAM ist der gesamte belegte Speicher des Spiels.

**Bildrate mit allem:** 89 FPS mit Blick über die Ausstellungen, 429 FPS über das Computerfeld, 551 FPS über die Gleise. Der Prozessor wurde dabei 69 °C warm. Im Dauerlauf gab es keinen Fehler und keine Meldung „Can't keep up“.

## Server auf dem Mini-PC

Folgt: derselbe Aufbau auf einem Intel N150 mit 8 GB Arbeitsspeicher.

## Selbst nachmessen

```
python3 tools/leistung/gen_leistung.py WELTORDNER     # flache Welt, Boden bei y = -61
```

Danach im Spiel der Reihe nach `/function leistung:start`, `leistung:nur_anker`, `leistung:ausstellung1` bis `ausstellung6`, dann noch einmal `leistung:anker`, weil die Ausstellungen fünf Anker überbauen, zum Schluss `leistung:rechner`, `leistung:roboter` und `leistung:zuege`. `tools/leistung/messen.py` fragt eine Minute lang `/tick query` ab.

Die Werte gelten für diesen einen Aufbau und einen Spieler. Test, Programme und Auswertung stammen wie die Mod von Claude Opus 5.6 (Anthropic) über Claude Code.
