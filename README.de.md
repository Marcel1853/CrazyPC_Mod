# CrazyPC

[English](README.md) · **Deutsch**

Echte Computer für Minecraft: Setze Prozessor, Arbeitsspeicher, Laufwerk und Grafikkarte in ein Gehäuse, schließe Strom an und programmiere in Lua oder mit Blueprint-Bausteinen.

> **Mit KI erstellt.** Große Teile von Code, Texturen, Modellen, Texten und Vorführ-Programmen wurden mit **Claude Opus 5.6** von Anthropic über Claude Code erzeugt. Ideen, Anleitung und Testen im Spiel: Marcel1853.

| Video auf Deutsch | Video auf Englisch |
| --- | --- |
| [![Video auf Deutsch](docs/veroeffentlichung/screenshots/video_de.jpg)](https://www.youtube.com/watch?v=2q5qIR76G6k) | [![Video auf Englisch](docs/veroeffentlichung/screenshots/video_en.jpg)](https://www.youtube.com/watch?v=n-1LTMpAe60) |

![Blöcke](docs/veroeffentlichung/screenshots/blocks.png)

## Was drin ist
- **Computer und Server** mit austauschbaren Teilen, Strom (FE), Wärme und Kühlung mit Luft oder Wasser
- **CrazyOS** mit Editor, Dateien, Terminal, Blueprint-Editor und Wiki im Spiel, in vier Oberflächen
- **Monitore**, die zu großen Touch-Bildschirmen zusammenwachsen, mit Pixelgrafik
- **Netzwerke**: farbige Leitungen, Switch, Router, Funkbrücke, Netzwerkspeicher, Funk
- **Geräte für Programme**: Drucker, Telefon, Tablet, Chat-Gerät, Sensor-Station, Stromzähler, Kartenleser, Nummernpad und mehr
- **Roboter**, der fährt, gräbt, baut und Gesichter zeigt, programmiert in Lua oder mit Blueprint-Bausteinen und per Funk gesteuert
- **Technik-Rüstung** mit Modulen, eigenen Programmen und einem Bildschirmhelm, der Gesichter zeigt
- **Baupläne**: Bauwerke drucken, als Hologramm hinstellen, vom Roboter aufbauen lassen
- **GPS**-Bodenstationen für Computer, Roboter und Tablets
- **Tastaturen** am Computer, am Kabel oder per Funk, mit Maus für eigene Spiele
- **Eisenbahn**: Weiche, Gleismelder, Halteschiene und Signal für normale Schienen, alles steuert dein Programm
- **Elektrische Züge** (Beta, in den Einstellungen abschaltbar): eine Lok zum Selberfahren und eine Automatik-Lok, die dein eigenes `train.lua` ausführt, in sechs Formen mit sechs Waggons, mit Bahnhöfen, Fahrplan, Zugleitstelle, Beladern und Stromschienen
- **Bahnübergang und Fahrscheine**: Schranken, Ticketautomat und Ticketschranke
- **Create** (freiwillig, nur 1.21.1): Maschinen, Anzeigen und Züge auslesen und steuern
- **Vom Erz zum Computer**: Zinn, Silber, Gummibäume, Mahlwerk, Presse und Montageautomat
- **Schmelzofen**: 2 × 2 × 2 Blöcke groß, in drei Stufen, schmilzt bis zu sechs Stapel gleichzeitig

![Roboter](docs/veroeffentlichung/galerie/11_robots.jpg)

![Stufen des Schmelzofens](docs/bilder/schmelzofen_de.png)

## Alles auf einmal sehen: die Ausstellung
Ein Befehl baut eine Ausstellung mit allen Blöcken, allen Teilen, 24 laufenden Computern und einem Rechenzentrum:

```
/crazypc showcase
```

- Stell dich vorher auf eine ebene Fläche. **Was dort steht, wird ersetzt**, nur vor vollen Kisten und Geräten aus Mods fragt der Befehl erst. Gebraucht werden 81 × 151 Blöcke, von dir aus nach **Norden**. Ideal ist eine Flachwelt im Kreativmodus.
- Du brauchst Cheats oder Operator-Rechte.
- `/crazypc showcase remove confirm` räumt sie wieder ab, **samt allem, was du dort gebaut oder hineingelegt hast**.

Die Programme sind Beispiele zum Abgucken: ein Spiel im Stil von Flappy Bird, Vier gewinnt, Apfelmännchen, Wetterstation, Bilderdrucker, Chat-Roboter, Eisenbahn-Leitstelle und mehr. Jeder Computer hat sein Programm als änderbare Datei auf der eigenen Festplatte. Außerdem liegen sie auf Disketten am Eingang. Ein paar davon lassen sich auch im Datenbunker finden.

## Voraussetzungen
| Minecraft | NeoForge | Java |
|---|---|---|
| **26.3** | 26.3.0.113 oder neuer | 25 |
| **1.21.1** | 21.1.80 oder neuer | 21 |

Beide Versionen können dasselbe; nur das Regal aus Gummibaumholz fehlt in 1.21.1, weil es dort in Minecraft noch keine Regale gibt, und die Create-Anbindung gibt es nur dort. Installiere die passende Datei auf Client und Server. JEI und Simple Voice Chat werden unterstützt, sind aber nicht nötig.

Die elektrischen Züge sind noch **Beta**. Sichere deine Welt vor einem Update. Erze und Gummibäume entstehen nur in neu erzeugten Chunks.

## Leistung
Im Test liefen knapp 400 Computer, 75 Roboter und 24 Züge gleichzeitig mit 20 TPS: auf einem Ryzen 7 5700G mit 27 ms je Tick, auf einem kleinen Server mit Intel N150 mit 33 ms und kurzen Rucklern. Gemessen mit dem Entwicklungsstand für Minecraft 26.3. Alle Werte stehen im [Leistungstest](docs/LEISTUNGSTEST.md).

## Selbst bauen
```
./gradlew build
```
Die Mod-Datei liegt danach in `build/libs`. Jede Minecraft-Version hat ihren eigenen Zweig; der für 1.21.1 heißt `1.21.1`. `./gradlew runGameTestServer` startet die automatischen Tests.

## Für Mod-Entwickler
Andere Mods können Programmiersprachen, Lua-Bibliotheken, Programme und Befehle für beliebige Blöcke mitbringen, Modpacks nehmen dafür KubeJS-Skripte. Siehe [Anleitung](docs/MOD_API.de.md) und [Beispiel-Mod](docs/beispiel-mod).

## Beispiel: Minecraft und Browser verbinden
[CrazyPC live](examples/web-live/README.de.md) zeigt, was Programme mit dem Internet machen können: Lampen vom Browser aus schalten, zusammen malen, Klavier spielen, Wetter holen. Die Internet-Funktion gibt es ab der nächsten Version nach 0.2.0.

[Beispiele für Hologramme](examples/hologram/README.de.md) sind kleine Programme für Hologramm-Tisch und Hologramm-Beamer: Sonnensystem, Uhr und Messwerte. Auch sie brauchen die nächste Version.

## Lizenz
Alle Rechte vorbehalten, siehe [LICENSE](LICENSE). Enthält den MP3-Decoder JLayer (LGPL) als eigene, unveränderte Bibliothek.
