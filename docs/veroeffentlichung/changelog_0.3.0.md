## 0.3.0

For Minecraft 26.3 and 1.21.1 (NeoForge).

**New: holograms**
- Hologram table (up to 1 block) and hologram projector (up to 16 blocks) for the floor, wall or ceiling
- Your program draws boxes, spheres, lines, text and small Minecraft blocks and moves them, in Lua or with Blueprint nodes. The computer needs a graphics card

**New: smelter in three tiers**
- A 2 × 2 × 2 multiblock with 2, 4 or 6 rows. Tier 1 burns coal, tiers 2 and 3 run on power and also smelt titanium
- One port for item, power, network and redstone conduits, its own upgrades, and computers can read and control it
- A heat generator next to it turns waste heat into power

**New: upgrades for machines**
- Speed, factory (more rows) and power saving, plus a button that spreads items over all rows
- The crusher recovers some material from burnt parts

**New: internet for your own programs**
- The Lua API `web` loads pages, sends data and keeps WebSocket connections open
- At first only operators and the single player may use it. Operators can allow more players with `/crazypc web`. Only https and wss work, home networks stay blocked

**More**
- The exhibition (`/crazypc showcase`) has new stands for holograms and the smelter

**Fixed**
- The server no longer crashes when a player without the matching network connection is near a monitor
- Coal generator, machines, lamps, radios and chunk loaders no longer flicker on and off when power is short or the storage is full
- Machines no longer put items in front of an output that holds something else
- The Blueprint node for math gives the right sign for powers of negative numbers

**Updating from 0.2.0**
- Install the new file on client and server
- Holograms, smelter and internet access are brand new and have mostly been checked by automated tests, so please report anything odd. Comments and ideas are welcome too

This mod is made with AI: Claude Opus 5.6 by Anthropic, using Claude Code.

---

## 0.3.0 auf Deutsch

**Neu: Hologramme**
- Hologramm-Tisch (bis 1 Block) und Hologramm-Beamer (bis 16 Blöcke) für Boden, Wand oder Decke
- Dein Programm zeichnet Quader, Kugeln, Linien, Schrift und kleine Minecraft-Blöcke und bewegt sie, in Lua oder mit Blueprint-Bausteinen. Der Computer braucht eine Grafikkarte

**Neu: Schmelzofen in drei Stufen**
- Ein Würfel aus 2 × 2 × 2 Blöcken mit 2, 4 oder 6 Reihen. Stufe 1 verbrennt Kohle, Stufe 2 und 3 laufen mit Strom und schmelzen auch Titan
- Ein Anschluss für Item-, Strom-, Netzwerk- und Redstoneleitung, eigene Upgrades, und Computer können ihn lesen und steuern
- Ein Wärmegenerator daneben macht aus der Abwärme Strom

**Neu: Upgrades für Maschinen**
- Tempo, Fabrik (mehr Reihen) und Stromspar, dazu ein Knopf, der alles auf die Reihen verteilt
- Das Mahlwerk holt aus durchgebrannten Teilen etwas Material zurück

**Neu: Internet für eigene Programme**
- Die Lua-API `web` lädt Seiten, schickt Daten und hält WebSocket-Verbindungen offen
- Anfangs dürfen das nur Betreiber und der Einzelspieler. Betreiber erlauben weitere Spieler mit `/crazypc web`. Es gehen nur https und wss, Heimnetze bleiben gesperrt

**Außerdem**
- Die Ausstellung (`/crazypc showcase`) hat neue Stände für Hologramme und den Schmelzofen

**Behoben**
- Der Server stürzt nicht mehr ab, wenn ein Spieler ohne die passende Netzwerkverbindung neben einem Monitor steht
- Kohlegenerator, Maschinen, Lampen, Funkgeräte und Chunk-Anker gehen bei knappem Strom oder vollem Speicher nicht mehr ständig an und aus
- Maschinen legen nichts mehr vor einen Ausgang, in dem etwas anderes liegt
- Der Blueprint-Baustein „Rechnen“ liefert bei Potenzen negativer Zahlen das richtige Vorzeichen

**Umstieg von 0.2.0**
- Neue Datei auf Client und Server installieren
- Hologramme, Schmelzofen und Internet sind ganz neu und vor allem automatisch getestet. Melde bitte, wenn dir etwas auffällt. Kommentare und Ideen sind auch willkommen
