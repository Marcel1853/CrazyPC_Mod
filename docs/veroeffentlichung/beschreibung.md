<!-- Text für die Mod-Seite: erst Englisch (Pflicht), dann Deutsch. Veröffentlicht wird erstmal nur auf CurseForge.
Ein Projekt für beide Versionen: diese Beschreibung einmal, dazu zwei Dateien (26.3 und 1.21.1), jede mit ihrer Minecraft-Version.
Kurzbeschreibung: Build real computers from parts and program them in Lua or with visual blueprints. -->

# CrazyPC

Put a processor, memory, a drive and a graphics card into a case, connect power and switch it on. Your computer starts CrazyOS, where you write Lua programs or click them together from blueprint nodes.

## What you can do
- **From raw materials to a computer:** mine tin and silver, tap resin from rubber trees and turn it all into circuit boards, chips and parts with crusher, press and assembler.
- **Computers and servers:** all-in-ones, towers and server racks with exchangeable parts. They need energy (FE), get warm and need cooling, by air or water.
- **CrazyOS:** editor, files, terminal, system monitor, blueprint editor and an in-game wiki. Choose from four interfaces; new computers start with the classic one, interface sticks add the others.
- **Monitors:** place monitors side by side to form large touch screens.
- **Networks:** colored network conduits, switch, router, wireless bridge, network storage and radio between dimensions.
- **Conduits:** network, energy, water, item and redstone conduits share one block.
- **Security:** make wireless bridges private, or decide with a security block who may use the devices in your network.
- **Music and radio:** sound cards, speakers and radio broadcasts. Simple Voice Chat is supported but not required; server owners can turn it off or limit it to certain players with `/crazypc voice`.
- **Office and communication:** printer, fax, phone, tablet and a chat station your programs can use.
- **Doors and access:** card reader, keycards and keypad.
- **Railroad:** switch, track sensor, stop rail and signal for ordinary rails, all controlled by your program.
- **Serious cooling:** pumps, radiators, tanks and coolant for whole server rooms.
- **Advancements:** 32 of them lead you from the first tin ore to your own data center.
- **Showcase:** `/crazypc showcase` builds an exhibition with all blocks and running example programs (needs operator rights and an empty, flat area).

## Good to know
- This is an **alpha version**. Back up your world.
- Ores and rubber trees only appear in newly generated chunks.
- Machine recipes are listed in the in-game wiki and in JEI (optional).
- Two or more players on one server have only been tested automatically so far.
- **Internet access:** computers can download text files when a player asks for it (`import`, `pastebin`, `wget`, `http.get`). Only Pastebin and GitHub are allowed by default, over https and read-only. CrazyPC adds no telemetry. Server owners can turn this off or change the list in the config.
- **AI disclosure:** large parts of the code, textures, models and texts were created with AI (Claude Opus 5.6 by Anthropic, using Claude Code), directed and tested by the author.
- Contains the MP3 decoder JLayer (LGPL) as a separate, unmodified library.

## Versions
| Minecraft | NeoForge | Java |
|---|---|---|
| 26.3 | 26.3.0.113 or newer | 25 |
| 1.21.1 | 21.1.80 or newer | 21 |

Both versions have the same features and are developed side by side. The only difference: the rubber wood shelf exists only in 26.3, because Minecraft 1.21.1 has no shelves yet. Download the file for your Minecraft version and install it on client and server.

---

# CrazyPC auf Deutsch

Setze Prozessor, Arbeitsspeicher, Laufwerk und Grafikkarte in ein Gehäuse, schließe Strom an und schalte ein. Dein Computer startet CrazyOS. Dort schreibst du Programme in Lua oder klickst sie aus Blueprint-Bausteinen zusammen.

## Das kannst du machen
- **Vom Rohstoff zum Computer:** Zinn und Silber abbauen, Harz von Gummibäumen zapfen und daraus mit Mahlwerk, Presse und Montageautomat Platinen, Chips und Bauteile machen.
- **Computer und Server:** All-in-Ones, Tower und Server-Racks mit austauschbaren Teilen. Sie brauchen Strom (FE), werden warm und brauchen Kühlung mit Luft oder Wasser.
- **CrazyOS:** Editor, Dateien, Terminal, Systemmonitor, Blueprint-Editor und ein Wiki im Spiel. Es gibt vier Oberflächen; neue Computer beginnen mit der klassischen, Oberflächen-Sticks bringen die anderen.
- **Monitore:** nebeneinander gesetzt werden sie zu großen Touch-Bildschirmen.
- **Netzwerke:** farbige Netzwerkleitungen, Switch, Router, Funkbrücke, Netzwerkspeicher und Funk zwischen den Dimensionen.
- **Leitungen:** Netzwerk, Strom, Wasser, Items und Redstone teilen sich einen Block.
- **Sicherheit:** Funkbrücken privat machen oder mit dem Sicherheitsblock festlegen, wer die Geräte im Netz benutzen darf.
- **Musik und Radio:** Soundkarten, Lautsprecher und Sendungen. Simple Voice Chat wird unterstützt, ist aber nicht nötig; Serverbetreiber können es mit `/crazypc voice` abschalten oder auf bestimmte Spieler begrenzen.
- **Büro und Kommunikation:** Drucker, Fax, Telefon, Tablet und ein Chat-Gerät, die deine Programme benutzen können.
- **Türen und Zutritt:** Kartenleser, Keycards und Nummernpad.
- **Eisenbahn:** Weiche, Gleismelder, Halteschiene und Signal für normale Schienen, alles von deinem Programm gesteuert.
- **Kühlung für Große:** Pumpen, Radiatoren, Tanks und Kühlflüssigkeit für ganze Serverräume.
- **Erfolge:** 32 Stück führen dich vom ersten Zinnerz bis zum eigenen Rechenzentrum.
- **Ausstellung:** `/crazypc showcase` baut eine Ausstellung mit allen Blöcken und laufenden Beispielprogrammen (braucht Operator-Rechte und eine leere, ebene Fläche).

## Gut zu wissen
- Das ist eine **Alpha-Version**. Sichere deine Welt vorher.
- Erze und Gummibäume entstehen nur in neu erzeugten Chunks.
- Die Maschinenrezepte stehen im Wiki im Spiel und in JEI (optional).
- Mehrere Spieler auf einem Server sind bisher nur automatisch getestet.
- **Internet:** Computer können Textdateien laden, wenn ein Spieler das auslöst (`import`, `pastebin`, `wget`, `http.get`). Erlaubt sind ab Werk nur Pastebin und GitHub, über https und nur lesend. CrazyPC sendet keine Nutzungsdaten. Serverbetreiber können das abschalten oder die Liste ändern.
- **KI-Hinweis:** Große Teile von Code, Texturen, Modellen und Texten sind mit KI (Claude Opus 5.6 von Anthropic, über Claude Code) entstanden, angeleitet und getestet vom Autor.
- Enthält den MP3-Decoder JLayer (LGPL) als eigene, unveränderte Bibliothek.

## Versionen
| Minecraft | NeoForge | Java |
|---|---|---|
| 26.3 | 26.3.0.113 oder neuer | 25 |
| 1.21.1 | 21.1.80 oder neuer | 21 |

Beide Versionen können dasselbe und werden gemeinsam weiterentwickelt. Einziger Unterschied: Das Regal aus Gummibaumholz gibt es nur in 26.3, weil Minecraft 1.21.1 noch keine Regale kennt. Lade die Datei für deine Minecraft-Version herunter und installiere sie auf Client und Server.
