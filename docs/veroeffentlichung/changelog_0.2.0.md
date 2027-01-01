## 0.2.0

For Minecraft 26.3 and 1.21.1 (NeoForge).

**New: tech armor**
- A computer to wear, upgraded piece by piece from netherite armor with the new titanium. It never breaks, runs on energy and charges at its own station
- Two helmets: a visor, and a screen helmet that shows other players an animated face
- Modules for night vision, monster warning, ore sensor, magnet, shield, speed, jump, locker access and elytra
- Put in an NVMe with your own `suit.lua`: draw your own display, change faces, use six free keys

**New: building plans**
- Print a `.litematic`, `.schem` or `.nbt` file at the computer, place it as a hologram and see which materials are missing
- Save your own buildings with blueprint paper, and let the robot build a plan

**New: switch single blocks on one redstone conduit**
- Put a mini PC into a connector of the redstone conduit and your program switches or reads just that block, for example one crafter in a whole row

**New for the railroad**
- Level crossing with barriers, ticket machine and ticket gate
- Trains are slower and smoother: 22 km/h, on fast rail 43 km/h

**New for Create (only Minecraft 1.21.1, optional)**
- Computers read and control Create machines, displays, trains and the stock ticker

**Fixed**
- Many bugs from a review of the whole code, including server crashes, timers that stopped and programs writing to replaced monitors
- Lua understands `goto`, `\u{…}` and `os.time{…}`; calculations and sorting are faster
- The armor display moves aside for Xaero's Minimap

**Updating from 0.1.0**
- Install the new file on client and server. Titanium ore only appears in newly generated chunks
- The trains are still in beta. Level crossing, tickets, building plans and the Create support are brand new and have mostly been checked by automated tests, so please report anything odd

This mod is made with AI: Claude Opus 5.6 by Anthropic, using Claude Code.

---

## 0.2.0 auf Deutsch

**Neu: Technik-Rüstung**
- Ein Computer zum Anziehen, Teil für Teil aus Netherit-Rüstung und dem neuen Titan aufgewertet. Sie geht nie kaputt, braucht Strom und lädt an einer eigenen Station
- Zwei Helme: ein Visier und ein Bildschirmhelm, der anderen Spielern ein bewegtes Gesicht zeigt
- Module für Nachtsicht, Monster-Warnung, Erz-Sensor, Magnet, Schild, Tempo, Sprungkraft, Lager-Zugriff und Elytra
- Mit eigener `suit.lua` auf einer NVMe: eigene Anzeige, eigene Gesichter, sechs freie Tasten

**Neu: Baupläne**
- `.litematic`, `.schem` oder `.nbt` am Computer drucken, als Hologramm hinstellen und sehen, welches Material fehlt
- Eigene Bauwerke mit Blaupausenpapier speichern und vom Roboter aufbauen lassen

**Neu: einzelne Blöcke an einer Redstoneleitung schalten**
- Mit einem Mini-PC im Anschluss schaltet oder liest dein Programm nur diesen einen Block, zum Beispiel einen Werker in einer ganzen Reihe

**Neu für die Eisenbahn**
- Bahnübergang mit Schranken, Ticketautomat und Ticketschranke
- Züge fahren langsamer und sanfter: 22 km/h, auf der Schnellfahrschiene 43 km/h

**Neu für Create (nur Minecraft 1.21.1, freiwillig)**
- Computer lesen und steuern Maschinen, Anzeigen, Züge und den Lagerticker von Create

**Behoben**
- Viele Fehler aus einer Durchsicht des ganzen Codes, darunter Server-Abstürze, stehen gebliebene Zeitgeber und Programme, die nach dem Austausch eines Monitors ins Leere schrieben
- Lua versteht `goto`, `\u{…}` und `os.time{…}`; Rechnen und Sortieren gehen schneller
- Die Anzeige der Rüstung weicht Xaero's Minimap aus

**Umstieg von 0.1.0**
- Neue Datei auf Client und Server installieren. Titanerz gibt es nur in neu erzeugten Chunks
- Die Züge sind weiter Beta. Bahnübergang, Fahrscheine, Baupläne und die Create-Anbindung sind ganz neu und vor allem automatisch getestet. Melde bitte, wenn dir etwas auffällt
