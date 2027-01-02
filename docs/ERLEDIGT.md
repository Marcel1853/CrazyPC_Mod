# CrazyPC – Was schon fertig ist

Hier steht alles, was eingebaut wurde, mit Datum und Begründung zum Nachschlagen. Offenes steht in [TODO.md](TODO.md).

> Legende: [x] fertig · [~] eingebaut und meist automatisch getestet, aber nicht jede Einzelheit im Spiel angesehen

Stand: 2.1.2027. „Kabel“, „Item-Pipe“ und „Stromkabel“ in älteren Einträgen heißen heute Netzwerk-, Item- und Stromleitung.

## 2.1.2027 – Hologramme (nächstes Update)

- [x] **Zwei Geräte:** Hologramm-Tisch (bis 1 Block) und Hologramm-Beamer (bis 16 Blöcke groß, bis 12 Blöcke entfernt, mit Lichtkegel). Fenster mit an/aus, Größe, Abstand, Drehung und Leeren
- [x] **Beamer an Boden, Wand und Decke:** die angeklickte Fläche entscheidet, der Inhalt bleibt aufrecht
- [x] **Lua-Gerät `hologram`:** Quader, Kugeln, Linien, Schrift und kleine Minecraft-Blöcke, alles einzeln zu verschieben und umzufärben. Sechs Blueprint-Bausteine, Editor-Vorschläge, Wiki-Seite, Rezepte
- [x] **Nur mit Grafikkarte:** 100, 250 oder 500 Teile je Karte, eine zweite im Erweiterungsblock zählt dazu
- [x] **Flüssiger gezeichnet:** kein Sortieren mehr, weit entfernte Kanten mit halb so vielen Flächen
- [x] **Sparsam:** höchstens 256 Teile und 32 Kugeln, je Gerät höchstens rund 1 KB je Tick an die Spieler, der Client rechnet ein Bild nur einmal aus
- [x] **Beispiele auf GitHub:** Sonnensystem, Uhr und Messwerte in `examples/hologram`, nicht in der Mod. Das Wiki erklärt unter „Befehle“, wie man Beispiele mit `import` holt
- [x] **Ausstellung:** Stand „Hologramme“ mit Sonnensystem, Messwerten an der Decke, Uhr und Haus aus Blöcken. Die Ausstellung braucht jetzt 81 × 165 Blöcke
- [x] **Ausstellung, Schmelzofen:** alle drei Stufen arbeiten, dazu Wärmegenerator, Bildschirm mit Hitze und Reihen, Fässer zum Nachbauen

## 2.1.2027 – Alle Blueprint-Bausteine ausprobiert (nächstes Update)

- [x] **Jeder Baustein läuft im Spieltest einmal wirklich**, mit jeder Auswahlmöglichkeit und am echten Gerät. Ein neuer Baustein ohne Probe lässt den Test `baustein_alle` durchfallen
- [x] **Fehler behoben:** „Rechnen“ mit ^ und einer negativen Zahl hatte das falsche Vorzeichen (−2 hoch 2 ergab −4)
- [x] **Server stürzt nicht mehr ab**, wenn ein Spieler ohne die passende Netzwerkverbindung neben einem Monitor oder Hologramm steht
- [~] Nur nachgestellt: GPS-Position, Internet-Abrufe und die zwei Bausteine für Kraftwerke der Mod Powah. Im Blueprint-Editor selbst nicht von Hand geklickt

## 2.1.2027 – Internet für eigene Programme (nächstes Update)

- [x] **Lua-API `web`:** Seiten abrufen, Daten schicken, als Datei speichern, mehrere Anfragen gleichzeitig, Dauerverbindungen (WebSocket). Dazu Befehl `web`, zwei Blueprint-Knoten, Editor-Vorschläge, Wiki-Seite
- [x] **Wer darf:** anfangs nur Betreiber und der Einzelspieler, weitere Spieler über eine Liste. Es zählt, wer den Computer gesetzt hat, egal wer gerade tippt (auch ein Betreiber ändert daran nichts)
- [x] **Gäste am Computer:** Sie machen nichts kaputt und bekommen nichts. Sobald ein Programm im Internet war, sind Programme und Autostart für sie schreibgeschützt, und ihre eigenen starten dort nicht. Vorher sperrt ein Gastprogramm das Internet bis zum Neustart. Dafür merkt sich jedes Laufwerk, wer eine Datei zuletzt geschrieben hat (`crazypc/authors/`)
- [x] **Schutz:** nur https und wss, Heimnetz und eigener Server immer gesperrt (auch nach Weiterleitung), Grenzen für Zahl, Größe und Zeit, Kopffelder gehen nie an eine fremde Seite
- [x] **Einstellungen** Seite „Eigene Anfragen“ und `/crazypc web off|on|listed|everyone|add|remove`
- [x] **Beispiel „CrazyPC live“** (`examples/web-live`): Browserseite, kleiner Server mit Schlüssel und Tunnel, Lua-Programm. Lampen, Text, Malen, Klavier, Wetter, Messwerte; im Wiki und in beiden READMEs erwähnt. In beiden Versionen im Spiel geprüft, auch ohne Monitor
- [~] Einstellungsseite und Meldungen des Befehls noch nicht im Spiel angesehen

## 1.1.2027 – Schmelzofen in drei Stufen (nächstes Update)

- [x] **Aufbau:** 2 × 2 × 2 aus Ofenkern, sechs Wänden und einem Anschluss, je Stufe eigene Blöcke. Stufe 1 geht auch ohne Anschluss
- [x] **Stufen:** 2, 4 und 6 Reihen mit 10, 5 und 3 Sekunden je Stück. Stufe 1 verbrennt Kohle (ein Stück reicht für acht wie im Ofen), 2 und 3 heizen mit Strom auf und schmelzen auch Titan. Keine doppelten Barren, das bleibt Sache des Mahlwerks
- [x] **Ein Anschluss für alle vier Leitungen**, Mini-PC in Item- und Redstoneleitung, Gerät `smelter` für Computer
- [x] **Upgrades:** Tempo für alle, Brennstoff nur Stufe 1, Strom ab Stufe 2, Dämmung nur Stufe 3
- [x] **Verteilen verbessert**, auch in den Maschinen: Nichts landet mehr vor einem Ausgang, in dem andere Barren liegen
- [x] Code: Paket `smelter`, Texturen und Modelle aus `design_smelter.py`. Spieltests `ofen_bau`, `ofen_kohle`, `ofen_strom`, `ofen_verteilen`, `ofen_leitungen`, `ofen_fenster`
- [x] Übersichtsbild in `docs/bilder/schmelzofen.png` und `_de.png`, für GitHub-Wiki, README und Galerie
- [x] **Abwärme:** Ein Wärmegenerator daneben zieht dem Ofen Hitze ab, höchstens 20, 30 und 40 FE/t je Stufe. Nur Stufe 1 bringt ein Plus (zahlt mit Kohle), bei 2 und 3 kostet das Nachheizen immer mehr. Spieltest `generator_abwaerme`
- [x] **Leistung:** 300 Öfen gleichzeitig kosten fast nichts. Leitungen fragen die Nachbarn nur noch nach Redstone, wenn ein Anschluss darauf achtet, und sehen gleichmäßig verteilt nach neuen Geräten

## 1.1.2027 – Upgrades für Maschinen (nächstes Update)

- [x] **Drei Upgrades:** Tempo (je 50 % schneller), Fabrik (je eine weitere Reihe) und Stromspar (je 15 % weniger Strom), Rezepte im Montageautomaten. Fabrik höchstens 4 im Mahlwerk und 2 in Presse und Harzpresse, weil die mehr Kraft brauchen; im Montageautomaten passt es nicht
- [x] **Fenster:** Lasche rechts oben, das Feld klappt neben dem Fenster auf, JEI rückt zur Seite. Knopf zum Verteilen auf alle Reihen. Lämpchen vorn am Block
- [x] **Durchgebrannte Teile verwerten:** Das Mahlwerk gibt etwa ein Viertel bis ein Drittel des wichtigsten Materials zurück
- [x] Code: `MachineLane` (eine Reihe), `MachineSplit` (verteilen), `MachineUpgrade`. Spieltests `maschine_reihen`, `maschine_tempo`, `maschine_verteilen`, `maschine_fenster`, `maschine_verwerten`

## 1.1.2027 – Flackernde Blöcke (nächstes Update)

- [x] **Kohlegenerator:** Bei vollem Speicher ging er neben einem laufenden Mahlwerk ständig an und aus. Er läuft jetzt drei Sekunden nach, auch die Anzeige im Fenster. Spieltest `generator_ruhig`
- [x] **Knapper Strom oder kurze Schübe:** Maschinen, Pumpe, Be- und Entlader, Rüstungs-Ladestation und Bahnsteigschiene leuchten kurz nach
- [x] **Chunk-Anker, Funkgeräte, GPS-Station:** Nach einem Stromausfall starten sie erst mit Vorrat für fünf Sekunden, vorher luden sie Chunks ständig neu (`core/PowerGate`). Spieltest `strom_knapp`

## 1.1.2027 – Version 0.2.0

- [x] Auf CurseForge, `master`, `1.21.1` und im GitHub-Wiki

## 1.1.2027 – Redstoneleitung mit Mini-PC (neu in 0.2.0)

- [x] **Einzeln schalten:** Ein Mini-PC im Anschluss der Redstoneleitung gehört nur dem Computer: `setOutput`, `setAnalogOutput`, `pulse`, `getInput` je Name. Anschlüsse ohne Mini-PC bleiben wie bisher. So löst in einer Reihe Crafter nur der gewünschte aus
- [x] Gerät `redstone_conduit`, drei Blueprint-Bausteine, Editor-Hilfe, Wiki, Spieltest `redstone_mini_pc`, beide Versionen

## 31.12.2026 – Technik-Rüstung und Titan (neu in 0.2.0)

- [x] **Titan:** Erz tief unten, Verteilung wie Diamant, etwa siebenmal seltener, nur mit Diamantspitzhacke
- [x] **Rüstung:** wird aus Netherit-Rüstung aufgewertet, Verzauberungen und Name bleiben. Keine Haltbarkeit, der Balken zeigt den Strom. Leer wie Eisen, geladen besser als Netherit
- [x] **Zwei Helme:** Visier und Bildschirm zum Hochklappen, der Bildschirm zeigt bewegte Gesichter
- [x] **Module:** Nachtsicht, Monster-Warner, Erz-Sensor (nur mit GPS), Magnet, Schild, Tempo, Sprungkraft, Lager-Verbindung; Elytra mit ausklappenden Flügeln. Server können einzelne sperren
- [x] **Programme auf NVMe:** Lua-Befehle `suit`, sechs freie Tasten, bis zu acht Felder im Visier, Minecraft-Anzeigen ausblendbar, eigene bewegte Gesichter, vier Beispiele, neun Blueprint-Bausteine
- [x] Ladestation, Wikiseite, drei Erfolge und ein Platz in der Ausstellung
- [x] Zu zweit auf einem Server: Gesichter angesehen (1.1.2027)
- [x] Die Anzeige weicht der Karte von Xaero's Minimap aus (`client/suit/MinimapArea`)

## 31.12.2026 – Mod Create auslesen und steuern (neu in 0.2.0, nur Minecraft 1.21.1)

- [x] Alle Maschinen: `getStatus()`; Drehzahl, Belastung, Kessel, Lohenbrenner
- [x] Steuern: Rotationsgeschwindigkeitsregler, Kreativer Motor, Sequenzielle Gangschaltung, Lager, Kolben, Aufzug, Analoger Hebel, Schwellwert-Schalter
- [x] Einstellfelder und Filter setzen; Filterkarten bleiben unangetastet
- [x] Nixie-Röhren und Anzeigetafel beschriften
- [x] Züge zusammenbauen, losschicken, Fahrplan geben; Signale und Zugbeobachter
- [x] Lagerticker: Bestand lesen und bestellen; Verpacker packt mit Adresse
- [x] Sechs Blueprint-Punkte „Create: …“ und eine Wikiseite, deutsch und englisch
- [x] Create bleibt freiwillig: Spieltests laufen mit und ohne

## 31.12.2026 – Durchsicht des ganzen Codes (neu in 0.2.0)

Alle Java-Pakete und Lua-Programme einmal gelesen. Spieltests dazu: `lua_sprache`, `blueprint_zeitgeber`, `blueprint_gross`, `geraet_neu_gesetzt`

- [x] **Lua:** `goto` und Sprungmarken, `\u{…}` in Texten, `os.time{…}` mit Datum. `error(…, 2)` nennt die richtige Zeile. `table.remove` während `pairs` und lange Warteschlangen (`t[kopf] = nil`) lösen keine Fehler mehr aus
- [x] **Zeitgeber:** Wartet in einem Blueprint oder einer `ui`-Oberfläche ein Ablauf, blieben andere Zeitgeber für immer stehen. Sehr lange Zeitgeber feuerten sofort
- [x] **Neu gesetzte Geräte:** Programme schrieben nach dem Ab- und Aufbau eines Monitors ins Leere (`Peripheral.identity`)
- [x] **Rauswurf vom Server:** Zu lange Dateinamen, Beschreibungen, Fensterzeilen oder Ausdrucke konnten den Spieler vom Server trennen, sie werden jetzt gekürzt
- [x] **Server-Abstürze:** Fehler in einer Computer-Aufgabe und unlesbare Musikordner reißen den Server nicht mehr mit
- [x] **Laufwerksnummern:** `ids.properties` wird sicher geschrieben. Nach einem Absturz beim Speichern konnten neue Festplatten sonst alte Ordner bekommen
- [x] **Weltwechsel im Einzelspieler:** Gemerktes aus der vorigen Welt (z. B. geladene Chunks) wird vergessen (`core/WorldMemory`)
- [x] **Editor:** Volle Festplatte beim Speichern beendet `edit` nicht mehr, mehrzeiliges Einfügen geht
- [x] **Blueprint:** Sehr verzweigte Pläne ließen das Fenster hängen, jetzt gibt es eine Grenze mit Hinweis. Lua-Wörter wie `end` als Funktionsname gehen
- [x] **Schneller:** Rechnen und `table.sort` in Lua, Musikdateien werden stückweise gesendet statt ganz im Speicher gehalten, Bildschirme nur einmal gepackt
- [x] Leistungstest wiederholt, mit Bahnübergang und Fahrscheinen: gleich schnell wie am 28.12. ([Bericht](LEISTUNGSTEST.md))

## 29.12.2026 – Züge langsamer, zwei Tempos (neu in 0.2.0)

- [x] Stromschiene und normale Gleise: 6 Blöcke je Sekunde (22 km/h), Schnellfahrschiene: 12 (43 km/h). Vorher 12 und 24, das war zu schnell (`train/Train`)
- [x] Hinter der Schnellfahrschiene bremst der Zug nach rund 9 Blöcken aufs normale Tempo, vorher rollte er über 50 Blöcke zu schnell weiter
- [x] Anfahren und Bremsen sind sanfter, der Stromverbrauch je Block bleibt gleich. Spieltest `zug_tempo`

## 29.12.2026 – Sechs Loks zum Aussuchen und Waggons

- [x] Beide Loks in sechs Formen: Kasten, Güterlok, Pritschenlok, Dampflok, Retro-Diesel, Schneepflug (`train/TrainLook`, `client/TrainModels`). Der Fahrerplatz der Lok mit Sitz ist immer offen
- [x] Aussehen vor dem Setzen wählen: Rechtsklick in die Luft öffnet ein Fenster mit Bildern (Zahlentasten 1 bis 6), Schleichen + Mausrad wechselt ohne Fenster (`client/TrainLookScreen`). Beim Abbauen bleibt das Aussehen im Item
- [x] Sechs passende Waggons mit je 54 Lagerplätzen: Kastenwagen, Containerwagen, Flachwagen, Kohlewagen, Personenwagen mit zwei Sitzen, Dienstwagen (`train/Wagon`)
- [x] Rezept, Wiki, Ausstellungsstand, Spieltests `zug_waggons` und `zug_aussehen`, Blockbench-Datei `zug_aussehen.bbmodel`
- [x] Züge sind Beta und in den Einstellungen abschaltbar (`train/TrainSwitch`, `client/TrainListing`, Bedingung `crazypc:trains_enabled` in den Rezepten): Aus nimmt sie aus Rezepten, Kreativinventar, JEI, Wiki und Blueprint, vorhandene Züge bleiben stehen. Spieltest `zug_schalter`
- [x] Version 0.1.0, erste normale Veröffentlichung statt Alpha

## 28.12.2026 – Elektrische Züge (Eisenbahn, Stufe 3 bis 6)

- [x] Elektrische Lok mit Sitz: Akku mit 200.000 FE, zieht bis zu 12 Loren, fährt von Hand, zum Ziel oder nach Fahrplan (`train/Locomotive`, `Train`, `TrainDriver`)
- [x] Automatik-Lok ohne Sitz: fährt allein alle Bahnhöfe ab, eigenes Fenster, führt `train.lua` von einem Medium aus (`train/LocoComputer`, `TrainApi`; Fenster mit Logs teilt sie sich mit dem Roboter: `robot/LogMenu`, `client/LogScreen`)
- [x] Beide Loks im Stil des Roboters, ohne Gesicht: Schiefergrau, violette Linie, Bildschirm mit Fahrtpfeilen, Akkumodule; Lok mit Sitz ohne Dach (`tools/assets/train_kit.py`)
- [x] Zug und Computer schicken sich über die Zugleitstelle Nachrichten (`train_message`)
- [x] Kupplung, Stromschiene, Schnellfahrschiene, Bahnhofsschiene mit Ladestelle, Zugleitstelle, Belader und Entlader
- [x] Chunk-Loader-Modul in der Lok, Position über `getTrain()` und `train.getInfo()`
- [x] Chunk-Loader-Modul der Lok lädt nur noch die Chunks unter dem Zug und das Gleis direkt davor (höchstens 3 im Test statt 9), auch wartend mit laufendem eigenem Programm. Test `zug_chunks`
- [x] Nickelerz, Elektromagnet, Elektromotor und Stromabnehmer mit Rezepten, zwei neue Erfolge
- [x] Programm `zug`, Blueprint-Bausteine, Wiki-Seite „Elektrische Züge“, Ausstellungsstand mit beiden Loks
- [x] Eigenes Testprofil „CrazyPC Züge“, Paket und Server zum Zeigen bleiben auf 0.0.4
- [x] Spieltests `zug_fahren`, `zug_strecke`, `zug_programm`, `zug_auto`

## 28.12.2026 – To-do-Liste abgearbeitet

- [x] Ausstellung: zwei neue Stände am Eingang (Mikrofon, Mikrofonständer, Turmbox, Erweiterungsblock; Roboter mit Rundgang und GPS-Bodenstation), Sicherheitskarten im Fass, neue Demos `mikrofon`, `robot`, `gpssender`
- [x] Mit echten fremden Mods geprüft: rund 1.700 Geräteblöcke aus 21 Mods des Modpacks (1.21.1) und Powah, Iron Chests, Jumbo Furnace (26.3) ausgelesen, Item-Pipe und Computer räumen in fremden Truhen. Die Tests `fremde_bloecke` und `fremde_lager` prüfen das, sobald Mods in `run-gametest/mods` liegen
- [x] Dabei gefunden: Powah für 1.21.1 meldete bei Furnator, Magmator und Solarpanel keine Leistung (`getGeneration`, `maxGeneration`), behoben
- [x] Jeder Spieltest hat eigene Laufwerksnummern
- [x] GitHub baut und testet beide Versionen selbst, ohne Cache
- [x] Rezept-Erzeuger kennt die Roboterrezepte und lässt die Holzrezepte in Ruhe
- [x] Alle Java-Dateien haben höchstens 400 Zeilen
- [x] Bilder von Robotern und GPS-Station für Galerie und README
- [x] Testserver zeigt die richtige Version an

## GPS über Computer und Funkmast (Marcel, 27.12.2026)

- [x] Die Station funkt nicht mehr selbst: Sie braucht einen Computer am Datenkabel, der ihr Signal mit `gps senden` über sein Funkgerät weitergibt
- [x] Die Netz-ID des sendenden Funkgeräts entscheidet, wer empfängt; die eigene Netz-ID der Station entfällt. Reichweite weiter die ganze Welt
- [x] Mehrere Stationen an einem Computer oder jede an ihrem eigenen

## Roboter, Schritt 3 und 4: Module, Funk, Programme (Marcel, 27.12.2026)

- [x] Funkmodul: `enet`, `broadcast` und GPS auf dem Roboter, 128 Blöcke je Modul, Netz-ID des Besitzers (`enet/Radio`, `robot/RobotRadio`)
- [x] Fernsteuerung `roboter steuern` und Abfrage `roboter status`; der Roboter antwortet und meldet sich von selbst mit Strom, Fächern und Standort
- [x] Nachrichten, die beim Fahren oder Arbeiten ankommen, gehen nicht mehr verloren
- [x] Chunk-Loader-Modul: 3 × 3 Chunks, fährt mit, zählt zur Grenze je Spieler
- [x] Sensor-Modul: `robot.scan` und `robot.getEntities`, Orte aus Sicht des Roboters
- [x] Fertige Programme `tunnel`, `baum` und `funk`, dazu Blueprint-Bausteine für Roboter und Funk
- [x] Vier neue Tests; Fernsteuerung, GPS-Standort und Chunk-Loader im Spiel angesehen

## Roboter, Schritt 2: arbeiten (Marcel, 27.12.2026)

- [x] Abbauen, setzen, aufheben, fallen lassen, Kisten füllen und leeren (`dig`, `place`, `collect`, `drop`, `put`, `take`, `inspect`); Werkzeug nutzt sich ab, schwingt sichtbar, der Block zeigt Risse
- [x] Zuschlagen mit Schwert oder Axt (`attack`); Spieler, gezähmte Tiere und Namensschilder bleiben verschont
- [x] Er handelt im Namen seines Besitzers: Sicherheitsblock, Spawnschutz und Grundstücks-Mods gelten, auch beim Fahren
- [x] Axt und Hacke zeigen mit der Schneide nach vorn
- [x] `Computer.java` und `ComputerUnit.java` aufgeteilt

## Einstellungsmenü (Marcel, 27.12.2026)

- [x] Viereckiger CrazyPC-Knopf im Haupt- und Pausemenü (`client/settings/MenuButton`), sucht sich einen freien Platz neben den vorhandenen Knöpfen
- [x] Ein Fenster für alles (`client/settings/SettingsScreen`): „Für mich“ mit Ton und CrazyOS, „Server“ mit allen Werten aus `CrazyConfig`. Auch über Mods → CrazyPC → Konfiguration
- [x] Serverseiten ändern dürfen nur Betreiber, geprüft wird auf dem Server (`config/ServerOptions`, `network/SettingsPayloads`). Wirkt sofort, kein Neustart nötig
- [x] Befehl `/crazypc sound` und das alte Ton-Fenster entfernt; `/crazypc voice` bleibt für die Serverkonsole
- [x] Test `einstellungen`, neue Handbuchseite „Einstellungen“; in beiden Versionen im Spiel angesehen

## Sicherheitskarte für den Sicherheitsblock (Marcel, 27.12.2026)

- [x] Eigenes Item `security_card`: Der andere bindet es mit Schleichen + Rechtsklick an sich, der Besitzer legt es ins Kartenfach oder klickt damit auf den Block. Danach darf der Spieler alles bedienen, die Stufe ändert man in seiner Zeile
- [x] Karte herausnehmen nimmt ihn von der Liste, beim Abbauen fallen alle Karten heraus. Wer online ist, steht weiter auch ohne Karte da. Test `sicherheit_karte`; in beiden Versionen im Spiel angesehen
- [x] Zwei Spieltests waren vom Zufall abhängig: `sicherheit_stufen` (Netz-ID mit 77) und `musik_voice` (gemeinsame Voice-Attrappe)

## Geschütztes Netz: fremde Computer und Stufen (Marcel, 27.12.2026)

- [x] Computer und Racks gehören dem, der sie hinstellt (`security/NetOwner`). Darf er nicht ins Netz, verbindet sich das Kabel nicht, und beide Seiten sehen sich nicht (`security/NetGuard`)
- [x] Ein Sicherheitsblock in einem fremden geschützten Netz ändert dort nichts
- [x] Vier Stufen je Spieler und für alle anderen: Gesperrt, Hören, Ansehen, Bedienen (`security/SecurityLevel`). Alte Blöcke behalten ihre Liste, alle anderen dürfen dort hören wie bisher
- [x] Hören: Musik und Daten auf einer Frequenz. Es zählt, wem das Radio oder der Computer gehört
- [x] Ansehen: Bildschirm und Dateien mit Hinweis „Nur ansehen“; eigene Computer lesen Geräte nur aus (`security/ReadOnlyPeripheral`)
- [x] Wird jemand herabgestuft, verlieren auch laufende Programme das Gerät sofort
- [x] Tests `sicherheit_fremder_pc`, `_rauswurf`, `_uebernahme`, `_schleichwege`, `_stufen`, `_alter_block`; Fenster, Kabel und „Nur ansehen“ im Spiel angesehen

## GPS-Station: Nachbesserungen (Marcel, 27.12.2026)

- [x] Keine Reichweitengrenze mehr: Eine Station gilt in ihrer ganzen Welt. Nether und End brauchen eigene Stationen, dort muss kein Himmel frei sein
- [x] Zweiter Signalverstärker: Die Atomuhr wird doppelt so schnell warm, er darf fehlen
- [x] Verstärker und Stromschiene lassen sich stapeln: Klick auf Säule oder Mast setzt das nächste Teil oben drauf, auch wenn daneben etwas steht. Schleichen setzt normal
- [x] Fehler behoben: Mit `/clone` kopierte Geräte hatten denselben Namen im Netzwerk, der Computer sah nur eines davon. Kopien bekommen jetzt einen eigenen Namen, schon vorhandene Doppelte trennen sich von selbst (`computer/NetName`, `netdev/NetDevice`)
- [x] Tests `gps_saeule` und `netz_namen`, `gps_station` erweitert

## GPS-Bodenstation, Netz-IDs und Hologramm (Marcel, 27.12.2026)

- [x] Station aus 7 × 7 Fundament, Mast, Atomuhr, Verstärkern, Drehkopf und Schüssel (`gps/`), in Blockbench gezeichnet. Fundamente verbinden sich zu einer Platte
- [x] Anschlussblock für Strom und Daten: ersetzt jedes Fundament, auch an der Ecke, Leitungen an jeder Seite
- [x] `gps.locate()`, Baustein „Position (GPS)“, Anzeige mit dem Tablet in der Hand. 1, 2 oder 3 Stationen: auf 50, 10 oder 0 Blöcke genau
- [x] Netz-ID für alle Funkgeräte (`enet/NetId`): Jeder Spieler hat ein eigenes Netz, gleiche ID verbindet, leer ist offen. Ältere Geräte kommen beim Laden ins Netz ihres Besitzers
- [x] Bauplan als Hologramm aus dem Handbuch (`client/Hologram`): Schritt für Schritt oder alles auf einmal, Rot bei falschen Blöcken
- [x] Fehler in 26.3 behoben: In der Suche des Handbuch-Items kam kein Buchstabe an
- [~] Dieselbe Korrektur im Tippmodus der Tastatur, dort noch nicht im Spiel ausprobiert
- [x] Tests `gps_station`, `gps_bauplan`, `gps_ortung`, `funk_netz_id`; in beiden Versionen im Spiel angesehen

## Mikrofon (Marcel, 26.12.2026)

- [~] Block zum Hinstellen: Wer davor steht und in Simple Voice Chat spricht, ist über die Boxen des angeschlossenen Computers zu hören (`microphone/`, `music/voice/VoiceMic`). Ohne die Mod Dekoration
- [~] Zwei Bauformen: Tischmikrofon und Mikrofonständer mit Mikrofon auf Kopfhöhe (in Blockbench gezeichnet)
- [x] Kein Echo: Der Sprecher hört sich normalerweise nicht selbst, wer höchstens 8 Blöcke neben ihm steht, hört ihn nur direkt, alle anderen nur aus der lautesten Box
- [x] Fenster mit Schalter, Umkreis (1–8 Blöcke), Lautstärke, „Musik beim Sprechen leiser“ und Mithören zum Ausprobieren; eigener Regler im Menü des Voice-Chats
- [x] Gegen heimliches Abhören: roter Ring, Hinweis an den Sprecher; Stimmen aus geschlossenen Gruppen werden nicht übertragen
- [x] Fehler behoben: Der Regler hieß „Mikrofon (CrazyPC)“, die Voice-Mod erlaubt nur 16 Zeichen und warf jeden beim Beitreten raus. Jetzt „Mikrofon“, `mikrofon_stimme` prüft die Länge
- [x] In beiden Fassungen mit eingebauter Voice-Mod beigetreten und mit künstlicher Stimme gemessen (`tools/spiel/stimmtest.sh`)
- [x] Ereignis `microphone`, Methoden in Lua, Wiki, Rezept. Tests `mikrofon_durchsage`, `mikrofon_stimme`

## Endersender für jede Welt und Mod-API (Marcel, 26.12.2026)

- [x] Jeder Ender-Sender sendet in genau eine andere Welt, das eingelegte Item bestimmt sie (Lohenrute, Enderperle, Grasblock). So bleibt das Fenster kurz, egal wie viele Welten ein Modpack hat
- [x] Weltensplitter für Welten aus anderen Mods: merkt sich per Rechtsklick die Welt. Datenpakete können jeder Welt ein eigenes Item geben (`crazypc/enet_fuel`)
- [x] Antworten, die ihren Empfänger schon erreicht haben, wandern nicht mehr in weitere Welten (kostete dort unnötig Treibstoff)
- [x] Mod-API, Fassung 2: Programmiersprachen nach Dateiendung (`ProgramLanguage`), Editorfarben (`CodeStyle`), Zusatzbefehle für fremde Blöcke (`BlockCommands`)
- [x] Anleitung `docs/MOD_API.md` (englisch) und `docs/MOD_API.de.md`, Beispiel-Mod `docs/beispiel-mod` (BASIC), läuft in den Spieltests als eigene Mod mit
- [x] Zugang für KubeJS (`integration/ScriptAccess`, im Skript `CrazyPC`), Beispiel `docs/beispiel-kubejs`; mit echtem KubeJS in 1.21.1 getestet, für 26.3 gibt es noch keins

## Akku fürs Tablet (Marcel, 25.12.2026)

- [x] Das Tablet hat einen Akku (100.000 FE, gut 20 Minuten Bildschirm) und lädt im Fenster der Powercell. Kein Extra-Block, weil Marcel beides recht war und so nichts Neues gebaut werden muss
- [x] Am Drucker ließ sich die Faxnummer nicht über die Tastatur eingeben (26.3)
- [x] Fassung für 1.21.1: Absturz beim ersten Tastendruck im Terminal

## Fehler behoben (24.12.2026)

- [x] Oberfläche „Schreibtisch“: offene Fenster galten für alle Computer gemeinsam, jetzt merkt sie sich jeder PC einzeln
- [x] Programme brachen mit „Zeitüberschreitung“ ab, wenn das Gebiet ruhte, während sie auf ein Gerät warteten; jetzt laufen sie weiter
- [x] Bildschirm, der oben auf dem Computer steht und zugleich an einer Leitung hängt, reagierte nicht auf Antippen; auch Laufwerke und Adapter melden sich jetzt unter jedem Namen (`Attachments`)
- [x] Shell zeigt, welches Autostart-Programm läuft; die Eisenbahn-Leitstelle schreibt mit
- [x] Ausstellung: Signal steht hinter der Halteschiene; Fässer nutzen Item-Pipe und Mini-PC statt des Netzwerkkabels
- [x] Items wandern nicht mehr durchs Netzwerkkabel: `pushItems`/`pullItems` nur noch zwischen Blöcken direkt am Computer, sonst Item-Pipe mit Mini-PC (auch der Baustein „Gegenstände bewegen“); ebenso Flüssigkeiten mit `pushFluid`/`pullFluid`
- [x] Ausstellung: Endersender mit Programm `ender`, Nether- und Endportal und Kiste zum Mitnehmen (zwei fertige Computer); Test schickt einen Gruß in den echten Nether und bekommt Antwort
- [x] Ausstellung: Rechenzentrum mit 16 Servern (Programme `arbeiter`, `rechenzentrum`), 2 Solarfeldern, Powercells, 3 Pumpen, Kühlflüssigkeit und 9 Radiatoren (`tools/assets/showcase_rechenzentrum.py`); Fläche jetzt 81 × 151
- [x] Ausstellung: Gegenstationen mit Endersender, Computer und Chunk-Anker im Nether und im End (`showcase/Stations.java`, `tools/assets/showcase_dimensionen.py`)
- [x] Chunk-Anker: Fenster zeigt nur noch an, eingestellt wird per Lua oder Blueprint; fehlende Funktionen in der Autovervollständigung
- [x] `monitor` versteht auch „oben“, „up“ usw. und nennt gefundene Monitore; `ender` wechselt auf einen später angebauten Monitor
- [x] Pumpe: Wasserblöcke werden abgepumpt, nur eine endlose Quelle (Minecraft-Regel) bleibt stehen; Wasser unter den Pumpen im Rechenzentrum
- [x] Ausstellung: Vergleich Wasser gegen Kühlflüssigkeit (`vergleich`, `tools/assets/showcase_kuehlung.py`); `network.getCooling()` liefert auch `coolant`
- [x] „Wassertank“ heißt jetzt „Tank“; Kühlflüssigkeit ist eine eigene Flüssigkeit (`crazypc:coolant`), Jade und andere Mods erkennen sie
- [x] Laufwerksnummer neben der Computer-Nummer (Startbild, `id`, `os.getDriveID()`), denn so heißt der Ordner in der Welt
- [x] Für ComputerCraft-Programme: `os.date`, `os.setAlarm`, `os.cancelAlarm`, `os.unloadAPI` und Baustein „Echtes Datum“ (`ClockApi`, Test `uhr`)
- [x] `/crazypc voice`: Simple Voice Chat für CrazyPC aus- und einschalten oder nur bestimmten Spielern geben (auch in der Config, Abschnitt `voice`); wer nicht darf, hört Musik über Minecraft. Test `voice_erlaubnis`
- [x] 32 Erfolge im eigenen Reiter (`tools/assets/gen_advancements.py`, Auslöser `crazypc:action` in `ModTriggers`), deutsch und englisch. Test `erfolge`
- [x] Wiki: `hw.getCpuUsage()` liefert Prozent (0–100)

## Keycard, Nummernpad und Fassaden (24.12.2026)

- [x] Kartenleser und Keycard: Karte einmal davorhalten, fertig; Karten sperren, benennen, Öffnungszeit einstellen
- [x] Nummernpad: Code mit 3 bis 8 Ziffern, sperrt sich nach 3 falschen Versuchen; der Code verlässt den Server nie
- [x] Beide öffnen die Tür daneben wie ein Knopf, auf Wunsch gilt der eigene Sicherheitsblock
- [x] Computer steuern ein Schloss nur, wenn der Besitzer sie gekoppelt hat – sonst könnte jeder seinen eigenen davorstellen
- [x] Fassaden: Leitungen hinter ganzen Blöcken verstecken; der Schraubenschlüssel zeigt sie, alle oder nur eine Sorte
- [x] Serverabsturz behoben: Ein Spieler ohne die Musik-Nachricht neben einem Radio legte den Server lahm
- [x] Rezepte, Editor-Vorschläge, Blueprint-Bausteine, Wiki auf Deutsch und Englisch, 4 neue Spieltests

## Geräte für Computer und Umzug auf eine neue Festplatte (24.12.2026)

- [x] Chat-Gerät: Chat im Umkreis mitlesen, antworten, Hinweis einblenden, geheime Befehle des Besitzers; Bremse gegen Spam
- [x] Sensor-Station: Wetter, Zeit, Biom, Licht, Spieler, Tiere, Monster, Suche nach Erzen; Ereignisse, wenn Spieler kommen und gehen
- [x] Stromzähler: Durchfluss messen, zählen, begrenzen, abschalten
- [x] Spieler-Lager: Items zwischen Lager und Inventar tauschen, nur nach Freigabe durch den Besitzer
- [x] Mini-PC im Upgrade-Platz der Item-Pipe: Computer steuern Item-Pipes, automatisches Lager mit Beispielprogramm im Wiki
- [x] Kraftwerke der Mod Powah auslesen und schalten (Öfen, Magmator, Solar, Thermo mit der echten Mod getestet; Reaktor noch offen)
- [x] Umzug: Laufwerk nimmt HDD, SSD und NVMe, `clone` und Knopf in der Dateien-App kopieren alles
- [x] Kopieren verändert Musikdateien nicht mehr (auch `cp`)
- [x] Bausteine im Blueprint, Vorschläge im Editor, Rezepte, Wiki auf Deutsch und Englisch, 7 neue Spieltests

## Neu am 24.12.2026
Im Spiel angesehen, Spieltests bestanden, verteilt auf Server, Prism und Modpack:
- [x] Leitungs-Upgrade I–III auch am Stromanschluss: ganzes Netz 30/40/60 k FE/t, Powercell-Batterie 15/20/30 k (`PowerNetworks.speed`).
      Test `strom_upgrade`
- [x] Editor: Vorschlagsliste mit Erklärung und Klammerhilfe (`LuaCompletion`, `EditorHints`), Nachschlagewerk
      `assets/crazypc/editor/lua.txt`. Test `editor_vorschlaege` vergleicht es mit einem echten Computer – neue Lua-Funktionen dort eintragen
- [x] Wiki im Computer: voller Seitenname erscheint an der Maus statt weit daneben

Verteilt auf Server, Prism und Modpack (Marcels Rückmeldungen, von ihm am Powah-Reaktor bestätigt):
- [x] Stromleitung schließt an Blöcke anderer Mods an (`PowerNetworks.foreign`, Seite zählt), fremde Batterien laden und liefern. Test `strom_fremd`
- [x] Pumpe pumpt ohne Kühlkreislauf: Wasser (unendlich), Lava und andere Flüssigkeiten in Tanks und Maschinen, 2 Eimer/s (`PumpIntake`,
      `Transport.push`). Test `pumpe_pumpt`
- [x] Tank fasst jede Flüssigkeit und zeigt sie mit der Textur von Minecraft in Biomfarbe (`TankLiquid`)
- [x] Schleichen + Rechtsklick mit einer Leitung setzt sie daneben, statt die angezielte herauszunehmen
- [x] Wiki: Codeblöcke mit Knopf „Kopieren“
- [x] Shell und `lua`: graue Vorschläge, Tab, Verlauf (`history`), `shell.setCompletion`; Text im Terminal mit Umschalt + Maus kopieren.
      Test `shell_vorschlaege`

Im Spiel angesehen und auf Testserver, Prism-Instanz und `.mrpack` verteilt, Spieltests bestanden:
- [x] Roherze, Stäube, Granulat, Platten, Kleinteile und die übrigen Rohstoffe neu im Minecraft-Stil (16 × 16), Quelle
      `docs/blockbench/teile.bbmodel`; Elektronik bleibt 32 × 32
- [x] Solarpanel `solar_panel`: Multiblock bis 10 × 10, 8 FE/t je Panel am Mittag, Strom an jeder Stelle abnehmbar
- [x] Fenster für Pumpe und Radiator (`CoolingMenu`) sowie Funkmodul, Funkantenne und Sendemast (`RadioStatusMenu`)
- [x] Langer Radiator: bis zu 3 Blöcke in einer waagerechten Reihe (`RadiatorBlock`), Wasser fließt hindurch
- [x] Adapter schlanker, Stutzen nur dort, wo ein Netzwerkkabel ankommt
- [x] Strom: Monitor, Laufwerk, Disketten-Array, USB-Hub, Lautsprecher und Subwoofer zahlt der Computer (`BusPower`),
      Funkbrücke 10 FE/t und Radio 2 FE/t (beim Spielen) aus eigenem Anschluss
- [x] Flackern übereinanderliegender Flächen (Motor der Pumpe und andere): `fix_flicker.py`
- [x] Einstellungen im Spiel ändern: Mods → CrazyPC → Konfiguration (Bildschirm von NeoForge, deutsch und englisch)
- [x] Lizenz: gehört Marcel1853, benutzen erlaubt, verändern nur mit Erlaubnis (`LICENSE`)


- [x] Einheitliche Namen: Wasserleitung, Stromleitung, Itemleitung, Netzwerkleitung (Item-IDs unverändert)
- [~] Ganze Mod auf Deutsch und Englisch: Fenster, CrazyOS, Blueprint-Bausteine, Meldungen, Lua-Programme und Hilfe. Fenster
      folgen der Spielsprache, ein Computer der Sprache dessen, der ihn zuletzt geöffnet hat (`Lang`, `texts/en.json`,
      in Lua `os.translate` und `os.getLanguage`). Test `sprache`, Prüfung `tools/assets/check_lang.py`

- [~] Redstoneleitung `crazypc:redstone_conduit` (Marcel, 24.12.): trägt das stärkste Signal (0–15) durchs ganze Netz, je Anschluss
      ausgeben/aufnehmen, teilt sich Platz 1 mit dem Wasser, schaltet auch die Redstone-Einstellung der anderen Leitungen im
      Bündel. Schraubenschlüssel schließt sie an fremde Blöcke an. Staub und feste Blöcke kommen um 1 schwächer an, damit
      nichts hängen bleibt (`RedstoneNetworks`). Tests `redstone_leitung`, `_staub`, `_stein`, `_computer`
- [x] Leitungsnetze werden neu gesucht, wenn ein Chunk mit Leitungen geladen oder entladen wird

- [x] Programme aus dem Internet laden: `import`, `pastebin`, `wget`, `http.get`, Knopf „Importieren“, zwei Blueprint-Bausteine.
      Nur https, erlaubte Seiten und Größe in der Konfiguration, Heimnetz gesperrt (`WebAccess`). Test `internet` mit
      nachgemachtem Internet
  - [x] Mit echten Dateien geprüft: Pastebin (automatischer Test 24.12. und Marcel im Spiel), GitHub (Marcel im Spiel)
- [x] Funkbrücke privat machen: Diamant oder Knopf im Fenster, koppelt dann nur mit eigenen Brücken (`BridgeAccess`). Test `bruecke_privat`
- [~] Sicherheitsblock `crazypc:security_block`: Spieler erlauben, sperren, entfernen; schützt Benutzen und Abbauen aller Geräte
      im Leitungsnetz, nicht über Funk hinweg. Ohne Strom nur der Besitzer, der älteste Block im Netz gilt, Operatoren
      immer. Tests `sicherheitsblock`, `sicherheit_fremd`, `sicherheit_funk`. Blockbench `sicherheitsblock.bbmodel`
- [x] Oberflächen freispielen: neue Computer nur mit „Klassisch“, drei Oberflächen-Sticks installieren die anderen je Computer
      (bleiben erhalten, lassen sich zusammenlegen). Computer von früher behalten alle. Abschaltbar mit `unlockInterfaces`.
      Test `oberflaechen`
- [x] Behoben: Redstoneleitung unter Signal gab es nicht weiter, wenn man sie erst danach anschloss (Test `redstone_stein`)
- [x] Version 0.0.1, Logo, Lizenzhinweise, Texte und englische Screenshots in `docs/veroeffentlichung/`

- [x] Erze Zinn und Silber (je Stein und Tiefenschiefer), Gummibaum mit Harzstellen, Zapfmesser, 28 Zwischenteile (Barren und Nuggets im Stil von Minecraft)
      (`design_resources.py`). Harz läuft in etwa 7 Minuten nach, nur etwa jeder dritte Baum hat welches. Nur in neu erzeugten Chunks. Tests `gummibaum`, `weltgenerierung`,
      `gelaende` (erzeugt echte Landschaft und zählt nach)
- [x] Gummibaumholz als vollständige Holzart (`ModWood`, `design_wood.py`): Bretter, Treppe, Stufe, Zaun, Zauntor, Tür, Falltür, Druckplatte,
      Knopf, Schilder, Regal, Boote; entrindbar, brennbar, in allen Holz-Tags. Neue Rinde und neues Laub. Test `gummibaumholz`
- [x] Ein neu gesetztes Radio bleibt still, bis jemand Play drückt, etwas einlegt oder auf Empfang stellt
- [x] Powercell meldet nach außen (Jade, Leitungen, andere Mods) die ganze Batterie statt nur den einen Block (`PowerCellEnergy`);
      der Tank konnte das schon (`TankFluids`)
- [x] Großer Tank ohne Schatten in der Mitte: lässt Licht durch wie Glas (`StorageBlock`)
- [x] Tank: keine Wasserwände mehr zwischen den Blöcken, Wasser ohne Streifen · im Spiel gesehen
- [x] Funknachrichten (`enet`) verschlüsselt: automatisch mit Sicherheitsblock im Netz oder mit `enet.setKey` (`enet/EnetCrypt`);
      Musik und `broadcast` bleiben öffentlich · getestet (`enet_verschluesselt`)
- [x] Fenster für den Ender-Sender (`enet/EnderMenu`, `client/EnderScreen`): Strom, Sender, Briefkasten, Weiterleiten, Treibstoff · getestet (`enet_fenster`)
- [x] Netzwerkspeicher braucht Strom (5 FE/t und die Festplatten). Verbrauch aller Geräte im Netz: `network.getEnergyUsage()`,
      `getEnergyDevices()`, Programm `strom`, Blueprint-Baustein (`conduit/PowerReport`) · getestet (`netz_strom`)
- [x] Maschinen bewegen sich beim Arbeiten (`client/MachineRenderer`): Walzen, Stempel, Greifarm, Spindel mit Stamm und Harzstand. Stehende
      Maschinen sind normale Blöcke ohne Renderer; nur beim Start geht ein Paket an die Spieler
- [x] Harzpresse (1 Harz je Stamm, Test `maschine_harzpresse`), Zapfmesser mit Glück, Haltbarkeit und Reparatur (Test `gummibaum`)
- [x] Maschinen Mahlwerk, Presse, Montageautomat (`machine/`, `design_machines.py`), eigene Rezeptarten `crazypc:crusher`, `press`,
      `assembler` für Datenpakete, Anzeige in JEI (optional, `compat/JeiCompat`). Trichter und Itemleitungen. Tests `maschine_*`
- [x] Rezepte für alle Blöcke und Items neu (`gen_recipes.py`), `check_recipes.py` rechnet nach, dass alles von Null an herstellbar ist.
      Ohne Rezept bleiben Chunk-Anker (Beute), Kreativ-Energiequelle und durchgebranntes Teil

## Grundlagen

- [x] Projekt von Forge 1.20.1 auf MC 26.3 / NeoForge 26.3.0.113 umgestellt (Java 25, ModDevGradle)
- [x] VS Code: Java-Sprachserver auf 1,5 GB RAM begrenzt (`.vscode/settings.json`)
- [x] Eigenes Modrinth-Testprofil „CrazyPC Test“ (Kopie von „Mouckivile“) mit der Mod
- [x] `./gradlew deploy`: baut die Mod und kopiert sie ins Testprofil „CrazyPC Test“
- [x] **Automatische Spieltests** (`./gradlew runGameTestServer`, Code in `src/gametest`, nicht in der Mod-Jar):
      23 Tests in leerer Testwelt – Lua-Interpreter, Monitor, Monitor-Verbund, Laufwerk + Diskette, USB-Stick, volle Diskette,
      Grafikkarte (ohne GPU, Zeichnen + Übertragung, Monitore, Auslastung, Demo `grafik`),
      Lautsprecher, Redstone, Strom (fehlt / Kreativblock / leer), Hitze (Sperre / Kühlung / Durchbrennen),
      Netzwerk (Nachricht + Gerät am Kabel, Farben/Abklemmen), Wasserkühlung, Server-Rack.
      Bericht: `build/gametest-report.xml`. Stand 21.12.: alle 23 bestanden
- [x] Gefunden durch die Tests: `setTextScale` am Monitor wirkte erst im nächsten Tick (`getTextScale` lieferte noch den alten Wert)

## Programmiersprache

- [x] Eigener Lua-Interpreter in Java (Lua 5.2, ohne goto), kein Download nötig
  - [x] Lexer, Parser, Auswertung, Metatabellen, Closures, Varargs
  - [x] Standardbibliothek: Basis, string (inkl. Muster), table, math, coroutine
  - [x] Koroutinen über virtuelle Threads
  - [x] Befehlsbudget pro Tick (CPU-Stufe) → kein Server-Lag
  - [x] Begrenzung von Tabellengröße, Textlänge, Koroutinen (RAM-Stufe)
- [~] **Blueprint-Programmierung** (visuell, Bausteine verbinden) → erzeugt Lua-Code (name.bp → name.lua)
  - [~] Blueprint → Lua: Node „Lua-Code“ (eigener Schnipsel) und Node „Lua-Funktion aufrufen“ (Funktion aus einer .lua-Datei)
  - [~] Lua → Blueprint: „Funktion“-Nodes werden exportiert, der Blueprint ist per `require("name")` als Lua-Modul nutzbar
  - [~] `require` im BIOS (sucht im aktuellen Ordner, / und /lib; Modul-Cache pro Programmlauf)
  - [~] Eigene Nodes aus Lua: Funktionen mit `--@node`-Kommentar erscheinen in der Node-Palette (Ein-/Ausgänge aus der Signatur)
  - [~] Editor-GUI: Knoten hinzufügen, verschieben, verbinden, löschen, Werte eingeben
  - [~] Knoten: Ereignisse (Start, Redstone, Taste, Timer, Monitor-Berührung), Aktionen, Verzweigung, Schleife,
        Variablen, Mathe, Vergleiche, Text
  - [~] Speichern als `.bp` + erzeugtes `.lua`, Laden, „Speichern & Ausführen“
- Keine weitere Sprache (kein JS/TS)

## Blöcke

- [~] Computer (Terminal-GUI, Ein/Aus, Neustart, Abbrechen)
- [x] **Drei Computer (Wunsch von Marcel, 21.12.)** – Entwürfe in `tools/assets/design_computer.py`:
  1. **Tower** (`computer_v2/tower_{off,on}`): moderner Tower, Mesh-Front mit Statusleiste, offene Glasseite mit
     Innenleben (Mainboard, Kühler, RAM, GPU, Lüfter), RGB im Betrieb. Kein eigener Bildschirm → braucht einen Monitor;
     Rechtsklick auf den Monitor öffnet die Konsole
  2. **All-in-One** (`computer_v2/{off,on}`): aufgebaut aus dem einzelnen Monitor (gleicher Rahmen, Glas, Fuß), Bildschirm
     zeigt im Betrieb den CrazyOS-Desktop, hinten tieferes Technik-Gehäuse mit Leuchtstreifen. Direkt anklicken
  3. **Advanced All-in-One** (`computer_v2/advanced_{off,on}`): wie 2, aber aus dem Advanced Monitor (Aluminium, blaue LED)
  - [x] In der Mod (Computer, Erweiterter All-in-One, Tower – im Spiel gesehen 22.12.)
- [~] Bildschirm (Monitor) – Graustufen · automatisch getestet
- [~] Erweiterter Bildschirm – Farben + Touch
- [~] Bildschirme zu großem Bildschirm zusammensteckbar (Multiblock) · automatisch getestet
  - [~] **Behoben (22.12.), im Spiel prüfen:** Rechtsklick mit Block auf Monitor löste Touch/Konsole aus statt zu setzen;
        Client zeichnete Ränder nicht neu. Früher: **Fehler (Marcel, im Spiel getestet):** Erweiterte Monitore lassen sich nicht zusammenbauen – z. B. 3 × 3 ergibt
        keinen großen Bildschirm
- [~] **Monitore neu gestalten und neu ordnen (Wunsch von Marcel, 21.12.)** – vier Monitore:
  1. Monitor (einzeln, nicht zusammensteckbar) – Graphit, grüne LED
  2. Advanced Monitor (einzeln, Stufe 2) – Aluminium, blaue LED
  3. Erweiterbarer Monitor (zusammensteckbar) – Stufe 1
  4. Advanced erweiterbarer Monitor (zusammensteckbar, Stufe 2)
  - [x] Entwurf fertig, von Marcel abgenommen (21.12.): `tools/assets/design_monitor.py` → `models/block/monitor_v2/`
        und `advanced_monitor_v2/` (`single`, `stand`, `ext/…`)
    - Einzeln: 1-Pixel-Rahmen, vertieftes Glas, Rückseite mit Gehäusebuckel, Lüftung und Halterung, schlanker Fuß
    - Erweiterbar: 2-Pixel-Rahmen nur am Außenrand, innen durchgehend Glas (**keine Balken dazwischen**); Rückwand
      nahtlos mit Außenkante, durchgehenden Kabeln und Verteilerkasten je Block; eigener breiter Fuß an der Rückwand
    - Größte Größe wie CC:Tweaked: 8 × 6 (`MonitorBlockEntity.MAX_W/MAX_H`)
  - [~] **Eingebaut (22.12.):** Monitor und Erweiterter Monitor bleiben einzeln, neu „Wandmonitor“ und „Erweiterter
        Wandmonitor“ (`expandable_monitor`, zusammensteckbar), Wiki. **Rezepte fehlen noch** – Marcel hat eigene Ideen
  - [~] Bisheriger Fehler: erweiterte Monitore lassen sich nicht zusammenbauen – behoben (siehe oben)
- [~] **Eingebaut (`MonitorStandItem`).** **Wunsch: kleiner Standfuß als Zubehör-Item** – an einen Monitor anklicken, Fuß sitzt unten hinter dem Bildschirm im
      selben Block (frei wählbar; bei großen Bildschirmen z. B. nur unter dem mittleren). Entwurf: Teil `stand`
- [~] **Funk / Ender-Netz – eingebaut (22.12.), im Spiel noch anschauen** (Paket `enet`, GameTests `enet_*`, Wiki `funk`/`enet`;
      Briefkasten nur im Speicher, Ender-Sender noch ohne Trichter-Anschluss) – Lua-API heißt **`enet`**
      (send, broadcast, receive, host, lookup, open/close; Ereignis `enet_message`). Drei Stufen zur Auswahl:
      Funkmodul (`radio_v2/modem`, 64 Blöcke, wenig Strom), Funkantenne mit Yagi (`radio_v2/antenna`, 256 Blöcke),
      Sendemast als Multiblock (`mast_base`, rot-weiße `mast_segment[_red]` abwechselnd, `mast_top`; 384 + 128 je
      Gitterteil, bis 16 Teile, Strom steigt mit der Höhe). Reichweite zählt beim Sender.
      **Weiterleiten (entschieden: Variante 3):** Antenne, Mast und Ender-Sender leiten standardmäßig von selbst
      weiter (Relais). Hängt ein Computer dran, kann er das abschalten oder selbst steuern (nur bestimmte Protokolle,
      Filter, Passwort – eigene Firewall).
      **Ender-Sender** (`radio_v2/ender[_on]`, Entwurf `design_ender.py`): Obsidian, Purpur, Endstäbe, schwebendes
      Enderauge – sendet in alle Dimensionen (Nether, End) zu anderen Ender-Sendern, braucht viel Strom.
      **Treibstoff je Zieldimension:** Nether → Lohenruten, End → Enderperlen, andere Dimensionen (auch aus anderen
      Mods) → per Datenpaket/JSON festlegbar (Dimension → Item + Menge), mit Standard für unbekannte Dimensionen.
      Gleiche Dimension: kein Treibstoff, nur Strom.
      **Chunk-Laden (entschieden: 1 + 2):** Sendemast und Ender-Sender halten ihren Chunk mit NeoForge-Chunk-Tickets
      geladen, solange sie Strom haben (kostet extra Strom; Konfiguration: abschaltbar, Grenze je Spieler, z. B. 4).
      Funkmodul und Funkantenne laden nichts. Dazu Briefkasten: Ist das Ziel nicht geladen, hebt der letzte Mast die
      Nachricht auf (z. B. 5 Minuten oder 64 Nachrichten) und stellt sie zu, sobald das Ziel wieder geladen ist.
- [~] **Chunk-Anker + Datenbunker eingebaut (22.12.), im Spiel noch anschauen** (`/place structure crazypc:data_bunker`;
      Vorlage aus `tools/assets/gen_bunker.py`, Beute `chests/bunker_vault` 15 % Anker). Früher: **Wunsch: eigener Chunkloader (21.12.)** – sehr teuer im Betrieb (viel Strom), **nicht herstellbar**, nur in einer
      Struktur zu finden (Beute/Truhe in einer eigenen CrazyPC-Struktur). Aussehen, Reichweite (z. B. 3 × 3 Chunks) und
      Struktur noch entwerfen.
      **Entwurf (22.12.):** Chunk-Anker in `tools/assets/design_chunkloader.py` (`chunkloader_v2/anchor[_on]`, 3 × 3-Hologramm);
      Datenbunker in `tools/assets/design_bunker.py` (Haus oben mit Mast-Stumpf, Ebene 1 Serverhalle mit Zombie-Spawner,
      Ebene 2 Technik mit Skelett-Spawner und Flutung, Ebene 3 Tresor mit 2 Höhlenspinnen-Spawnern und Beutetruhe).
      **Vorgabe:** wenige echte CrazyPC-Blöcke (craften statt abbauen), nichts voll besetzt (Racks ohne Einschübe,
      Computer ohne Teile), Beute nur einzelne Teile, nie ein vollständiger Satz. Noch offen: Fundorte (Biome,
      Seltenheit), Wahrscheinlichkeit des Chunk-Ankers in der Truhe, Einbau (NBT, Loot-Tabellen, Block).
- [x] **Radio für Musik** (22.12.) – Block `radio`: Schallplatte, USB-Stick oder Musikordner der Welt (`crazypc/musik`),
  eigene Musik als MP3/OGG/WAV (MP3 über JLayer 1.0.1, LGPL, per Jar-in-Jar in der Mod). Frequenz 1–99, Sender/Empfang
  bis 256 Blöcke, Lua-Peripherie `radio`, Fenster, Wiki „Radio“, Test `musik_radio`. Dateien gehen in 256-KB-Stücken
  an die Spieler und landen in `crazypc_musik_cache`. Blockbench: `docs/blockbench/radio_musik.bbmodel`
  - [~] im Spiel angesehen (23.12.): Modell und Fenster in Ordnung, MP3 spielt; Einstieg mitten im Lied noch nicht eigens geprüft
  - [x] optional über Simple Voice Chat (API 2.6.27, nur compileOnly): eigene Lieder als Orts-Sprachkanal, 48 kHz,
    Lautstärke-Kategorie „Radio (CrazyPC)“; ohne Mod bzw. für Spieler ohne Voice-Chat weiter per Download.
    OGG geht über Voice nur mit Client-Klassen (Einzelspieler/LAN). Test `musik_voice`. Im Spiel noch nicht gehört.
- [x] **Musik und Funk am PC (Marcel, 23.12.)** – der PC wird Sendestation; Musik läuft über Boxen + Subwoofer,
      nicht über das Radio selbst. Mehr Geräte = mehr Strom, RAM, CPU, Hitze.
  - [x] Etappe 1 (23.12.): **Soundkarte** `sound_card_1–3` (2/4/8 Boxen, 0/1/2 Subwoofer), eigener Steckplatz,
        Lua-API `music` (`MusicApi`, `MusicPlayer`, `SoundGroup`), Ordner `/musik`, Programm `musik`, Wiki `soundkarte` +
        `music`, Verbrauch (FE, CPU, RAM, Wärme). Im Spiel mit und ohne Simple Voice Chat gemessen: Ton kommt an,
        Subwoofer hebt die Tiefen. Tests `soundkarte_lua`, `soundkarte_voice`
  - [x] Etappe 2 (23.12.): Radio-Block sendet nicht mehr; Knopf „Abspielen“ (Platte/Stick/Ordner) oder „Empfang“
  - [x] Etappe 3 (23.12.): Senden/Empfangen am PC über die Funkgeräte des Ender-Netzes (`MusicBroadcast`):
        `music.broadcast(freq)`, `music.tune(freq)`, Ereignis `music_signal`, Tasten F/E im Programm `musik`.
        Relais leiten weiter (Protokoll `music`), Sendung bleibt in der Dimension, +1 FE/t je 16 Blöcke Reichweite.
        Im Spiel mit und ohne Simple Voice Chat gemessen (PC und Radio-Block). Test `musik_funk`
  - [x] Etappe 4 (23.12.): Lua-API `broadcast` (`DataBroadcast`, `BroadcastApi`): Daten und Bilder auf FM 1–99, Bandbreite
        je Funkgerät (4/16/32/64 KB/s), ab halber Reichweite Rauschen, Relais frischen auf. Programm `tv`,
        `gpu.drawImage` mit Vergrößerung, Wiki `broadcast`. Im Spiel: Bild + Ton, Rauschen auf 50 Blöcke,
        Antenne als Relais. Tests `daten_funk`, `daten_rauschen`
    - [x] Weiterleitung von Musik über Antenne und Mast geprüft (Test `musik_relais`: Radio in 200 bzw. 500 Blöcken)
- [x] **Wunsch: Soundkarte (21.12.)** – siehe „Musik und Funk am PC“, Etappe 1
- [~] **Neue Blöcke eingebaut (21.12.)** – GameTests 26/26, im Spiel noch anschauen: Erweiterter All-in-One,
      Tower (Konsole über Monitor), Monitor-Standfuß, Subwoofer, Disketten-Array + USB-Hub (`MultiDriveModel`),
      Stromkabel (Leitungsart 17, `PowerNetworks`, 20 000 FE/t je Netz), Powercell und Wassertank (`StorageBlockEntity`,
      `StorageModel`, bis 10 × 10 × 10, Füllstand/Ladung sichtbar, Pumpe nimmt Wasser aus Tank), Server-Racks
      verschmelzen sichtbar zur Wand (gleiche Richtung, bis 10 × 10 × 10). Wiki-Seiten ergänzt.
      Noch offen: Rack-Wand zählt im Netz noch nicht als *ein* Server, Strom-Funken als Partikel, animierte
      Texturen, Steuergerät für Server, Kohlegenerator
- [~] **Neues Design eingebaut (21.12.)** – im Spiel noch anschauen: Computer = All-in-One (`computer_v2`), Monitore
      als `MonitorModel` (einzeln = `single`, im Verbund Teile je Außenkante, Bild 0,5 px hinter dem Rahmen),
      Tastatur + Maus, Laufwerk, Lautsprecher, Kreativ-Energie, Server-Rack (`server_rack_v2/single` + Einschübe),
      Industriepumpe, Radiator, Leitungen als Glasröhren mit **4 festen Plätzen** (Platz wird im Bündel gespeichert,
      übernimmt den Platz der gleichen Leitung im Nachbarblock), alle Items in 32 × 32. Formen von Laufwerk und
      Tastatur angepasst. Noch offen: Advanced All-in-One, Tower, Standfuß-Item, Subwoofer, Disketten-Array, USB-Hub,
      Stromkabel, Tank, Powercell, Multiblöcke, Strom-Funken, animierte Texturen
- [x] **Neues Design Tastatur + Maus (Wunsch von Marcel, 21.12.)** – Entwurf `tools/assets/design_keyboard.py` →
      `keyboard_v2/{off,on}`: flache Tastatur mit Tastenreihen und Leertaste vorn, Kabel nach hinten, daneben Maus auf
      Mauspad; im Betrieb (Tippmodus) Hintergrundbeleuchtung blau-violett und leuchtendes Mausrad. Eingebaut 21.12.
- [~] Tastatur: Rechtsklick = Tippmodus (Tasten gehen an den Computer, Bild live auf dem Monitor, Leiste mit Vorschau, Esc beendet);
      Schleichen + Rechtsklick = normales Fenster
- [x] **Neues Design Laufwerk (21.12.)** – Entwurf `tools/assets/design_drive.py` → `disk_drive_v2/…` (gleiche Teile
      wie bisher: base, floppy, usb_1–3, led_off/on/busy): flaches Graphit-Gehäuse auf Füßen, Diskettenschacht mit
      Lichtkante, USB-Buchse, Status-LED, Lüftung, Akzentstreifen. Eingebaut 21.12.
- [x] **Neues Design Lautsprecher (21.12.)** – Entwurf `tools/assets/design_speaker.py` → `speaker_v2`: schlanke
      Regalbox auf Füßen, Hochtöner (Alu) und Tieftöner mit Sicke und Membran, Bassreflex-Schlitz, blaue LED,
      Akzentstreifen an der Seite. Eingebaut 21.12.
- [x] **Wunsch: Subwoofer mit Bassregler (21.12.)** – Entwurf `subwoofer_v2` (in `design_speaker.py`): würfelförmige
      Box mit großem Tieftöner, zwei Bassreflex-Rohren, oben Drehregler mit Leuchtring für den Bass. Braucht: Block,
      Rechtsklick dreht den Regler (Blockzustand 0–10, Ring zeigt Stellung), mehr Bass/Lautstärke bei Tönen der
      Lautsprecher in der Nähe bzw. im selben Netz, Lua (`subwoofer.setBass(n)`), Rezept, Wiki
- [x] **Neues Design Kreativ-Energieblock (21.12.)** – Entwurf `tools/assets/design_energy.py` → `creative_energy_v2`:
      Graphit-Rahmen mit Eckpfeilern, klare Fenster rundum, leuchtender Plasmakern (Magenta → Blau) mit Halteringen,
      Deckel mit Blitzsymbol im Leuchtring, Sockel mit Lüftung und Energiebuchse. Eingebaut 21.12.
- [x] **Neues Design Server-Rack (21.12.)** – Entwurf `tools/assets/design_rack.py` → `server_rack_v2/{frame, blade_N[_on]}`
      (gleiche Einschubhöhen, ServerRackModel zeichnet die Teile weiter dazu): Lochblech-Seiten, Alu-Schienen mit
      Rasterlöchern, Einschübe nur mit schmalen Ohren (LEDs links, Griff rechts) → Teile frei sichtbar; oben Lüftung,
      Wasser-Schnellkupplungen (blau Zulauf, rot Rücklauf) und Netzwerkbuchse – löst auch „wo ist das Wasser
      angeschlossen“. Eingebaut 21.12.
- [x] **Neues Design Pumpe (21.12.)** – Entwurf `tools/assets/design_pump.py` → `pump_v2/{off,on}`: Bodenplatte,
      liegender Motor mit Kühlrippen, Alu-Pumpenkopf mit Sichtfenster (Wasser + Laufrad, leuchtet im Betrieb),
      Anschlüsse seitlich (blau Zulauf, rot Rücklauf) und oben, Strombuchse hinten, Status-LED. Eingebaut 21.12.
- [x] **Neues Design Pumpe (21.12.)** – Industriepumpe, Entwurf `tools/assets/design_pump.py` (+ `pump_textures.py`)
      → `pump_v2/{off,on}`: Grundrahmen mit Warnstreifen, Elektromotor mit Kühlrippen, Typenschild, Lagerschilden
      und Lüfterhaube, Klemmenkasten mit Warnaufkleber und Betriebslampe, blau lackiertes Spiralgehäuse mit
      Schraubenkranz und Fließpfeil, Flansche seitlich und oben, Manometer (Nadel im Betrieb im grünen Bereich)
- [x] **Neues Design Radiator (21.12.)** – Industriestil passend zur Pumpe, Entwurf `tools/assets/design_radiator.py`
      → `radiator_v2/{off,on}`: Stahlrahmen mit Eckpfosten, Alu-Lamellenblock, blaue Wasserkästen mit Typenschild,
      Flansch-Stutzen (blau Zulauf West, rot Rücklauf Ost), oben zwei Lüfter hinter Schutzgittern (im Betrieb
      verwischte Flügel und leuchtende Nabe). Eingebaut 21.12.
- [x] **Neues Design Leitungen (21.12.)** – Entwurf `tools/assets/design_conduit.py` → `conduit_v2/…`: Glasröhren mit
      sichtbarem Inhalt (Wasser blau, Strom glühender Strang, Netzwerk als Glasfaser in der Kabelfarbe), dunkle
      Stahlringe an den Blockkanten, Knoten als Glaswürfel mit Stahlecken. **Höchstens 4 Leitungen je Block** (wie
      Ender IO) auf 4 festen Plätzen: eine Leitung übernimmt beim Setzen den Platz der gleichen Leitung im Nachbarblock
      (sonst ersten freien) und behält ihn → nichts verrutscht. Glas braucht Render-Typ translucent.
  - [~] **Eingebaut (22.12.):** Funken an verbundenen Stromkabeln (`ConduitBlock.animateTick`; zeigt nicht, ob gerade
        wirklich Strom fließt – das weiß nur der Server). Früher: Strom: gelegentlich kleine Blitz-/Funken-Partikel als Effekt (nur Client, `animateTick`, kleine Zufallschance,
        nur wenn Strom fließt) – nicht als Textur
  - [~] **Eingebaut (22.12.):** animierte Texturen (`design_conduit.py`, `.mcmeta`), im Spiel ansehen. Früher: Bewegung (Wasser fließt, Lichtpulse in der Glasfaser) später als animierte Texturen (.mcmeta), kostet kaum Leistung
- [x] **Wunsch: Wassertank (Multiblock)** – Entwurf `tools/assets/design_storage.py` → `tank_v2/…`: Glaswände, Stahlkanten
      mit Schrauben, Stahlplatten oben/unten mit Revisionsdeckel, Wasser zeigt den Füllstand des ganzen Tanks
- [x] **Wunsch: Powercell (Multiblock)** – Entwurf `powercell_v2/…`: Graphitwände mit Zellenfenstern, geladene Blöcke
      leuchten orange (Ladestand von unten nach oben), Alu-Kanten mit orangem Akzent, Lüftungsplatten oben/unten
- [x] **Neues Design Items (21.12.)** – 27 Entwürfe in 32 × 32 unter `textures/item/v2/` (`tools/assets/design_items.py`
      + `items_parts.py`): CPU/GPU/RAM je Stufe (Akzent blau/violett/orange + 1–3 Punkte), HDD, SSD, NVMe, Lüfter,
      Kühlkörper mit Heatpipes, Wasserkühler mit Acrylfenster, Server-Einschub, Diskette, USB-Sticks, Glasfaser-Rolle
      (wird eingefärbt), Wasserrohr, **Stromkabel (neu)**, Silberbarren, Handbuch, **Monitor-Standfuß (neu)**, defektes Teil.
      Eingebaut (Item-Modelle zeigen auf `item/v2/…`)
- [x] (im Spiel gesehen 23.12.) Wassertank: Füllstands-Skala auf den senkrechten Kanten, Wasserhöhe zeigt den Füllstand (8 Stufen) – eingebaut, im Spiel mit Wasser prüfen
- [x] (im Spiel gesehen 23.12.) **Fenster für Powercell und Wassertank (22.12., Marcels Wunsch)** – Rechtsklick öffnet ein Fenster statt Chat-Nachricht, zeigt den ganzen
      Multiblock (Füllbalken, Inhalt/Fassung, Zu-/Abfluss je Tick, Blöcke und Maße; `StorageMenu`/`StorageScreen`). GameTests, im Spiel noch ansehen
- [x] (im Spiel gesehen 23.12.) **Kühlflüssigkeit (22.12., Marcels Wunsch)** – Item `coolant` (Kanister), in den Wassertank füllen (nie mit Wasser gemischt, türkis im Glas);
      Pumpe an so einem Tank: Kreislauf × 1,5 (`CoolingLoops.COOLANT`). GameTest `kuehlfluessigkeit`, Wiki. **Rezept fehlt** – Marcel hat eigene Ideen
- [~] **Für Tank und Powercell eingebaut (`StorageBlockEntity`, siehe „Neue Blöcke eingebaut“); Server-Rack siehe Serverwand.** **Multiblöcke allgemein (Wunsch 21.12.)**: Wassertank, Powercell und Server-Rack verschmelzen als beliebiger
      Quader, **höchstens 10 × 10 × 10**. Teile je Block: Außenwand nur außen, Rahmenkanten nur wo zwei Außenseiten
      zusammenstoßen. Braucht: Erkennung des Quaders (beim Setzen/Abbauen), Steuerblock, gemeinsamer Inhalt
- [~] **Netzwerk-Geräte** (Marcel, 23.12.: alle vier, jeweils als kleiner Block UND als Einschub fürs Server-Rack – dasselbe Item kann beides). Paket `netdev`, Modelle `tools/assets/design_netdev.py`, Tests `netz_switch/router/bruecke/speicher/rack/item`, Wiki `netzwerkgeraete`, im Spiel angesehen.
  - [x] Switch: verbindet verschiedene Kabelfarben zu einem Netz, Anschlüsse einzeln an/aus (Fenster + Lua)
  - [x] Router: verbindet zwei Netze, lässt nur Erlaubtes durch (z. B. Nachrichten ja, Geräte nein)
  - [x] Funkbrücke: zwei gekoppelte Geräte verbinden zwei Kabelnetze ohne Kabel, begrenzte Reichweite
  - [x] Netzwerkspeicher: Festplatten im Gerät, gemeinsamer Ordner für alle Computer im Netz
- [x] (Modelle im Spiel gesehen 23.12.) **Eingebaut (Disketten-Array, USB-Hub, `MultiDriveBlockEntity`).** **Wunsch: Laufwerke Stufe 2 (21.12.)** – das Laufwerk oben ist Stufe 1 (erstes, das man baut)
  - Disketten-Array: 5 Diskettenschächte übereinander, je eigene LED (`floppy_array_v2/…`, Teile je Schacht)
  - USB-Hub: 4 USB-Buchsen nebeneinander, je eigene LED, Kabel zum Computer (`usb_hub_v2/…`, Teile je Buchse/Stufe)
  - Braucht: eigene Blöcke mit mehreren Medien, Blockzustand je Schacht/Buchse, Lua (`drive`-Peripherie mit Schachtnummer
    oder je Medium ein Laufwerk im Netz), Rezepte, Wiki
- [~] Laufwerk für Disketten **und** USB-Sticks (je ein Medium) · automatisch getestet
  - [~] Am Block sichtbar, was steckt (Diskette schaut aus dem Schacht, USB-Stick in Stufenfarbe in der Buchse)
  - [~] Status-LED: aus = leer, grün = Medium steckt, gelb blinkend = Zugriff
  - [~] Lua: `getMediaType()` ("floppy"/"usb"), `getCapacity()`
- [~] Lautsprecher · automatisch getestet
- [~] **Kreativ-Energieblock** (unendlich Strom zum Testen) · automatisch getestet

## Aussehen

- [~] **Im Spiel gesehen (22.12.), behoben:** Teile-Fenster-Beschriftungen („Platte“, „Temp 20°“, Titel je Bauform) ·
      Wiki-Seitenleiste (… und Tooltip bei langen Namen, helles Plättchen hinter Symbolen) · Generator „Speicher 50.000 FE“ ·
      `setTextScale` im Wandmonitor-Verbund (Test `gpu_textgroesse`) · Bunker: Geländeanpassung `beard_box`.
      Wasser im Technikraum/Tresor bleibt so (Marcel: egal)

- [~] 3D-Modelle für alle Blöcke (Sockel, eingerückter Korpus, Deckel; Computer mit vertieftem Bildschirm,
      Monitore mit Rückengehäuse, Lautsprecher mit Membran, Energieblock als Rahmen mit leuchtendem Kern).
      Erzeugt mit `tools/assets/models3d.py` (über `gen_json.py`); bisher nur als Vorschau geprüft, im Spiel noch ansehen

## Computerteile

- [~] CPU (Stufe 1–3) → Befehle pro Tick
- [~] RAM (Stufe 1–3) → Speichergrenzen
- [~] Speicher: **HDD, SSD, NVMe** (Kapazität, Geschwindigkeit, Stromverbrauch unterschiedlich)
- [~] Diskette (128 KB)
- [~] USB-Sticks: 512 KB (blau), 2 MB (violett), 8 MB (orange), mit Rezepten
- [~] Kühlung: Lüfter, Kühlkörper
- [~] **Grafikkarte** (Stufe 1–3, optional, eigener Slot) · automatisch getestet
  - [~] Ohne GPU: Graustufen, keine Pixelgrafik, 1 Monitor
  - [~] Farben: GPU 1 = 16 Farben, GPU 2 = Palette änderbar, GPU 3 = 256er-Palette
  - [~] Pixelgrafik (Lua-API `gpu`): 2×3 / 4×6 / 6×9 Pixel pro Zeichen, auf eigenem Bildschirm und Monitoren (`gpu.bind`)
  - [~] Monitore gleichzeitig: 2 / 4 / 8
  - [~] Strom und Hitze steigen mit der Zeichenlast; Pixelbudget pro Tick (kein Server-Lag)
  - [~] Demo-Programm `grafik [seite]` und Hilfe (`help gpu`, `help laufwerk`)
  - [x] Pixeldarstellung im Spiel angesehen (22.12., `grafik top` auf 3 × 2-Wandmonitor)
- [~] Teile-Inventar im Computer (Schleichen + Rechtsklick)

## Netzwerk, Server, Wasserkühlung (Wunsch von Marcel, 21.12.)

- [~] **Leitungsbündel wie Ender IO**: bis zu 9 Leitungen in einem Block, laufen im 3 × 3-Raster nebeneinander,
      Anschlussplatten an Geräten. Eigenes Blockmodell (`client/ConduitModel`), Teile vorberechnet, nur Umfärben beim Zeichnen
  - [~] Netzwerkkabel in 16 Farben (gleiche Farbe = gleiches Netz), Umfärben mit Farbstoff (1 oder 8 Stück)
  - [~] Wasserleitung
  - [~] Rechtsklick mit Leitung = hinzufügen, Schleichen + Rechtsklick = herausnehmen, leere Hand auf Platte = ab-/anklemmen
- [~] **Netzwerk** · automatisch getestet
  - [~] Geräte am Kabel mit festem Namen (`monitor_0`, `drive_1`, `speaker_2`) in `peripheral`; GPU-Monitorgrenze zählt sie mit
  - [~] Lua-API `network`: send, broadcast, receive, getComputers, lookup, isConnected, getID, getCooling; Ereignis `network_message`
  - [~] Netzsuche mit Zwischenspeicher (nur neu, wenn sich Leitungen ändern), höchstens 4096 Leitungen pro Netz
- [~] **Server-Rack** mit 4 Einschüben (Blades): je ein Computer ohne Bildschirm, 4 RAM-Plätze, gemeinsamer Strompuffer (200 000 FE),
      Einschübe im selben Rack immer verbunden, Teile/ID/Name bleiben im Einschub-Item · automatisch getestet
  - [~] Teile-Fenster mit „Entnehmen“, Modell zeigt leere/aus/an-Schächte mit LEDs
  - [~] **Behoben (22.12.), im Spiel prüfen** (`CrazyPC.sneakUse`). Früher: **Fehler (Marcel, im Spiel getestet):** Schleichen + Rechtsklick mit einem Item in der Hand öffnet das Teile-Fenster
        nicht (Server-Rack, vermutlich auch Computer). Ursache: Minecraft überspringt beim Schleichen mit Item in der Hand
        die Block-Benutzung. Soll trotzdem gehen, damit man z. B. mit einer Grafikkarte in der Hand das Fenster öffnen kann
  - [~] Eingebaute Teile sichtbar (Wunsch von Marcel): offene Einschübe, CPU mit Kühler, RAM-Riegel, Grafikkarte,
        Speicher – CPU/RAM/GPU in Stufenfarbe. Eigenes Blockmodell `client/ServerRackModel`, Anblick als Zahl je
        Einschub (`block/RackLook`) per Block-Update an den Client
  - [~] **Behoben (22.12.), im Spiel prüfen:** Teile ab Stufe 2 wurden übersprungen (`ServerRackModel.add`). Früher: **Fehler (Marcel, im Spiel getestet):** Einschub voll bestückt (zweiter von unten), aber von außen ist nur der
        Wasserkühler zu sehen – CPU, RAM, Grafikkarte, Speicher fehlen. Verdacht: die in Stufenfarbe eingefärbten Teile
        (`BakedColors` in `ServerRackModel.add`) werden nicht gezeichnet; prüfen, ob auch Lüfter/Kühlkörper fehlen
  - [~] **Eingebaut 22.12.: Teile-Fenster färbt den Wasserkühler-Platz blau (Wasser fließt) / gelb (keins), Hinweis beim Drüberfahren, Test in `wasserkuehlung`; *wo* zeigt die Anschlussplatte der Leitung.** **Wasseranschluss sichtbar machen** – am Server-Rack und am normalen Computer soll man sehen, wo bzw. ob Wasser
        angeschlossen ist (z. B. Anschlussstutzen am Gehäuse, Anzeige im Teile-Fenster)
  - [~] **Eingebaut 22.12. (`ServerWall`, GameTest `serverwand`, Wiki): Wand zählt als ein Server – Strom ausgeglichen, alle Einschübe verbunden, Netzkabel und Wasserleitung an einem Rack gelten für die ganze Wand, Kreislauf zählt die Wand einmal. Noch nicht: Anschlüsse nur einmal je Wand im Modell; im Spiel ansehen.** **Wunsch: Racks zu einer Serverwand verbinden** – über-, neben- und hintereinander, bis 10 × 10 × 10, zählt als ein
        Server (bisher ist jedes Rack einzeln; verbunden sind sie nur über Netzwerkkabel). Design steht
        (`design_rack.py`): Rahmen in Teilen – innen nur dünne Trennbleche, außen Seitenwände/Deckel/Boden,
        Wasser- und Netzanschlüsse nur einmal je Wand. Braucht: Nachbar-Erkennung (Blockzustand oder ModelData),
        Steuer-Rack, gemeinsamer Speicher/Leistung, Wasser für die ganze Wand
  - [~] **Holo-Steuertisch = Stufe 2 (Marcel): alle Server statt 16, „Alle an/aus“, Lua startAll/stopAll/runAll (GameTest `holo_konsole`).** **Eingebaut 22.12.: Server-Konsole (KVM-Rack) und Holo-Steuertisch – Marcels Wahl aus 3 Entwürfen (`design_console.py`, Blockbench in docs).** Fenster mit Liste aller Computer im Netz (Status, Last, Temperatur, Wasser; An/Aus, Neustart, Konsole öffnen – auch für weit entfernte Racks, solange man an der Konsole steht, `RemoteConsoles`), Lua-Peripherie `server_console` (list, start, stop, reboot, run), GameTest `server_konsole`, Wiki. **Rezepte fehlen** (Marcel), im Spiel ansehen. **Wunsch: Server-Steuerung (21.12.)** – etwas, womit man viele Server/Racks bequem steuert, weil es schon
        eine Menge werden: z. B. Steuerpult/Konsole oder ein KVM-artiger Block mit Übersicht aller Server im Netz
        (Name, an/aus, Last, Temperatur, Wasser), Server starten/stoppen, Programme verteilen, Konsole einzelner
        Server öffnen; dazu Lua-Befehle. Form noch offen – mit Marcel klären
- [~] **Wasserkühlung**: Pumpe (Strom + Wasser daneben, 8 FE/t, läuft nur bei Bedarf), Radiator, Wasserkühler-Bauteil · automatisch getestet
  - [~] Je Pumpe bis 4 Radiatoren, Leistung gleichmäßig auf alle Wasserkühler verteilt (höchstens 5 je Kühler)
  - [~] Rechtsklick auf Pumpe/Radiator zeigt den Zustand
- [~] **Biomabhängige Temperatur**: Umgebung 20 °C (gemäßigt), Schnee ≈ 8 °C, Wüste ≈ 38 °C, Nether +12 °C; gilt für Computer,
      Einschübe und Radiatoren
- [~] **Feste Plätze je Leitungsart (22.12., Marcels Wunsch):** Wasser Platz 1, Strom 2, Netzwerk Weiß–Grau 3,
      Hellgrau–Schwarz 4 – überall gleich, auch einzeln (dann außermittig). Pro Block ein Netzwerkkabel je Farbgruppe.
      Alte Welten werden beim Laden umsortiert; Kupplungsstück nur noch für Altlasten mit zwei Kabeln derselben Gruppe.
      Test `leitung_plaetze`; Blockbench `docs/blockbench/leitungen_ausgerichtet.bbmodel`. Im Spiel noch ansehen.
- [x] Früher (Platz vom Nachbarn): **Fehler (Marcel, im Spiel getestet, Screenshot 21.12.):** Je mehr Leitungen in einem Bündel, desto mehr verschiebt
      sich alles – dieselbe Farbe liegt in benachbarten Blöcken an verschiedenen Stellen, die Leitungen springen und laufen
      nicht durch. Ursache: `ConduitGeometry.point(i, n)` hängt von der Anzahl im jeweiligen Block ab. Lösung: jede
      Leitungsart bekommt eine feste Lage (unabhängig von der Anzahl), bzw. die Lage richtet sich nach dem Nachbarn
- [~] **Umgebaut 22.12. wie Ender IO (Leitungen eng als 2 × 2-Bündel, kein Würfel/Gehäuse – Marcel: „kein extra Block“; Ecken so dick wie die Röhre, biegen einzeln ab; im Spiel noch ansehen):** **Abzweigungen sehen unschön aus (Marcel, Screenshot 21.12.):** Linie mit 9 Leitungen, eine davon zweigt ab – die
      Leitungen kommen einzeln aus ihrer Spur seitlich heraus, mit Klötzen an den Knoten, kein sauberer Übergang.
      Idee wie Ender IO: Wo ein Bündel abbiegt/abzweigt, ein gemeinsames Knotengehäuse zeichnen, aus dem die Leitungen
      geordnet herauslaufen; gerade Strecken ohne Knotenklötze
- [~] Im Spiel ansehen (Leitungsbündel-Modell, Rack, Pumpe, Radiator, Einfärben der Kabel-Items) – Leitungsbündel und Abzweigungen ohne Würfel gesehen 22.12., Rest offen
- [~] **Stromkabel – schon eingebaut (`ConduitTypes.POWER`, `PowerNetworks`)** – Leitung für FE im Leitungsbündel (wie Netzwerkkabel und Wasserleitung), verbindet
      Stromquellen mit Computer, Server-Rack, Pumpe usw.
- [x] **Kohlegenerator eingebaut, im Spiel angesehen (23.12., Beschriftung im Fenster überlappte – behoben)** (`generator`, Rezept vorläufig – Marcel hat eigene Ideen, 40 FE/t, Puffer 50 000 FE, Fenster,
      Trichter, Rauch, Komparator; Entwurf `tools/assets/design_generator.py`, GameTests `generator_*`). Früher: **Wunsch: Stromgenerator mit Kohle** – erst einmal einfach (Basic): verbrennt Kohle/Holzkohle, erzeugt FE,
      gibt Strom an Nachbarn bzw. ans Stromkabel ab
- [~] **JEI im Testprofil (22.12.):** JEI 31.25.0.136 + MezzConfig 0.7.6 von Modrinth; dafür alle Mouckivill-Mods abgeschaltet (`.disabled`), weil mouckirezepte JEI verbietet

## Energie, Auslastung, Hitze

- [~] Energieverbrauch in FE/RF (NeoForge-Energie-API, kompatibel mit anderen Mods)
- [~] Verbrauch hängt ab von CPU-Auslastung, RAM, Speicherart
- [~] CPU-Auslastung und RAM-Auslastung messen, per Lua abfragbar
- [~] Hitze (per Config ein-/ausschaltbar): Last erzeugt Wärme, Kühlung durch Lüfter/Kühlkörper/Wasser/Eis
- [~] Überhitzung: einzelne Teile gehen kaputt (keine große Explosion)

## Betriebssystem (Lua, im Mod enthalten)

- [~] BIOS + Shell mit Dateisystem
- [~] Programme: ls, cd, cat, mkdir, rm, cp, mv, edit, lua, clear, help, reboot, shutdown, label,
      peripherals, redstone, monitor, hw (Hardware-Info)
- [~] APIs: term, fs, os, redstone, peripheral, colors, keys, computer/hw (Auslastung, Temperatur, Energie)

## Design: modern, nicht retro (Wunsch von Marcel)

- [~] Terminal-GUI: dunkles, flaches Design, abgerundete Ränder, Akzentfarbe, Statusleiste mit
      CPU/RAM/Temperatur/Energie-Anzeigen, flache Buttons
- [~] Teile-GUI im selben Stil
- [~] Blueprint-Editor im selben Stil (Raster, farbige Knoten, Kurven als Verbindungen)
- [~] Texturen: glatte dunkle Gehäuse, leuchtende Bildschirme, dünne Akzentlinien
- [~] CrazyOS-Desktop statt reinem Terminal: obere Leiste (CPU/RAM/Temp/Energie), App-Leiste links
  - [~] Editor wie VS Code: Explorer, Tabs, Zeilennummern, Lua-Syntaxfarben, Auswahl, Rückgängig, Einrücken, Strg+S, F5/„Ausführen“
  - [~] Dateimanager: Pfadleiste, Ordner/Datei anlegen, öffnen, ausführen, umbenennen, löschen
  - [~] Systemmonitor mit Verlaufsdiagrammen
  - [~] Terminal-App (70×25), moderne Eingabezeile `~/ordner ❯`
  - [~] Blueprint-App: Palette mit Suche, Verbinden per Ziehen, Wertfelder, Zoom, Rückgängig, Speichern/Öffnen/Ausführen, „Lua ansehen“
  - [x] Blueprint-App überarbeitet (nach Marcels Vorbild): Bibliothek links mit Suche und Kategorien, Ziehen auf die Fläche,
        Reiter „Graph“/„Lua“, Felder in Bausteinen, eckige Verbindungen, Übersichtskarte, Statusleiste, Hinweis-Pillen
  - [x] CrazyOS-Fenster füllt den Bildschirm
  - [x] Code-Editor: Übersicht (Minikarte) rechts, klicken/ziehen zum Springen
  - [x] Dateien als UTF-8 (alte Latin-1-Dateien werden weiter gelesen) – im Spiel geprüft
  - [x] Terminal wächst im großen Fenster mit (Viertel-Stufen) – im Spiel geprüft
  - [x] Speichern unter: Nachfrage vor dem Überschreiben; Namensvorschlag wird beim Tippen ersetzt – im Spiel geprüft

- [x] Design überarbeitet (23.12.): vier Oberflächen zur Wahl – Schreibtisch, Startseite, Kommandozentrale, Klassisch. Umschalten in der App „Einstellungen“ (dort auch Hintergrundbild und Leuchtfarbe), gilt pro Spieler (`config/crazypc-client.toml`). Alle vier im Spiel angesehen, Test `os_geraete`. Entwürfe: `docs/entwuerfe/crazyos_*.png`

## Sonstiges

- [~] Sounds (Start, Herunterfahren, Diskette rein/raus, Fehler, Überhitzung) – erzeugt, als .ogg via Blender
- [~] Texturen und Modelle
- [~] Rezepte – nur Vanilla-Zutaten, gegen Vanilla-Konflikte geprüft
- [~] Übersetzungen (Deutsch + Englisch), seit 24.12. für die ganze Mod
- [~] Loot-Tabellen, Spitzhacken-Tag
- [x] Generator-Skripte für alle Assets in `tools/assets/` (Texturen, Sounds, JSON, Rezepte)
- [~] Kreativ-Tab

## Oberflächen bauen (Marcel, 23.12.: „dass man so wirklich ein richtiges OS baut“)

- [x] Klicks: genaue Pixelposition und Spielername in allen Mausereignissen, Ziehen und Scrollen auf erweiterten Monitoren
      (`monitor_drag`, `monitor_up`, `monitor_scroll`)
- [x] Klang: `music.setVolume/setBass/setTreble` (0–100), mit und ohne Simple Voice Chat
- [x] Lua-Sammlung `ui` (`rom/lib/ui.lua`, `ui_teile.lua`): Knopf, Schalter, Drehregler, Schieber, Liste, Balken, Eingabefeld, Fenster
- [x] Blueprint: Kategorie „Oberfläche“ mit denselben Bausteinen, dazu Musik-Bausteine
- [x] Beispielprogramm `radiosender [monitor]` – nicht vorinstalliert, sondern Fund im Datenbunker auf Diskette, USB-Stick
      oder HDD (nie NVMe): nur Tresortruhe, 1 % (je besser, desto seltener). Weitere Programme: Datei nach `data/crazypc/lua/programme/`,
      Name in `ProgramMedia.PROGRAMS` und `gen_bunker.py`
- [x] **Trollprogramme als Bunker-Fund** (Marcel, 23.12.): `turbo_cpu`, `diamant_finder`, `virenscanner`, `gratis_strom`,
      `bunker_code`, `update` – Tresortruhe 25 %, Fässer 5 %. Regel für weitere: **darf nichts kaputt machen** (keine Dateien
      ändern, kein Redstone, nichts senden, mit Strg+T beendbar; Test `programm_scherze` prüft das)
- [~] **Leistungstest** (Marcel, 23.12.): viele PCs und Server gleichzeitig mit laufenden Programmen, Monitoren und
      Musik; FPS und TPS messen, jeweils mit und ohne laufende Programme, danach Bremsen beheben
  - Stand 23.12.: Testserver „CrazyPC Test“ im Panel auf dem Mini-PC (Port 25566, Whitelist, Datenpaket `last:bau1…6`).
    Je 100 PCs, ein Spieler, vorher → nachher: Grafik-Monitore 352 → 901 FPS, ui-Programm 336 → 923, Text-Monitore 277 → 344;
    Tick auf dem Mini-PC im Schnitt höchstens rund 8 ms von 50 (kaum verändert, einzelne Spitzen um 30 ms)
  - Umgebaut: `MonitorSync` (nur Änderungen senden), `MonitorText` (Text zeilenweise, nur von vorn) (im Testprofil eingespielt)
  - [x] Auf dem Testserver im Spiel geprüft: spät dazukommender Spieler sieht ein stehendes Farbbild richtig; Antippen meldet den Spielernamen
  - [x] Serverwand und Musik gemessen (Test `leistung_wand`): 100 Einschübe bzw. 100 Musik-PCs im Schnitt unter 1,1 ms je Tick
  - [x] Musik mit Simple Voice Chat: Server rechnet nur noch um, wenn jemand in Hörweite ist (vorher immer). 100 Lieder auf dem Mini-PC:
        niemand da 0 %, mittendrin rund 1,8–2,7 Kerne; höchstens 8 Liedstarts je Tick (Ruckler beim Näherkommen 249 → rund 100 ms)
- [x] Fenster auch als Blueprint-Baustein (`ui_window`, Feld „Im Fenster“ bei allen Bausteinen; Lua: `open()`, `set()`, `hidden`)

## Blöcke auslesen und Mod-API (Marcel, 23.12.)
- [x] Kisten, Öfen, Tanks, Stromspeicher, Schilder und Komparator-Werte direkt am Computer lesen, Gegenstände und Flüssigkeit
      bewegen – über die NeoForge-Capabilities, also auch bei anderen Mods (`world/BlockPeripheral`, `BlockMethods`)
- [x] Adapter am Netzwerkkabel: liest jeden Block vor dem Messkopf, Redstone ein und aus an allen Seiten
- [x] Blueprint-Bausteine dazu (`BlockNodes`)
- [x] Mod-API im Paket `api` (`CrazyPcApi`): eigene Befehle für Blöcke, Lua-Bibliotheken, Programme
- [x] Erster Zwischenstand auf GitHub: privates Repository `CrazyPC_Mod`, Branch `entwicklung`

## Testpaket und Testbench (Marcel, 23.12.)
- [x] Prism-Instanz „CrazyPC Testpaket 0.1.0“ und Pack-Datei (`.mrpack`) für einen zweiten Spieler
- [x] Testserver auf demselben Stand, Online-Modus und Whitelist an, JEI und Jade auch auf dem Server
- [x] Testbench am Welt-Spawn (`tools/testbench/world` in den Weltordner kopieren, dann `/function testbench:bau`):
      Touch, Fässer und Redstone, zwei Computer im Netz, Klavier, Wand mit allen Teilen
- [x] Fehler behoben: Nach dem Laden der Welt startete ein Computer, bevor sein Monitorverbund stand („Monitor nicht bereit“)

## Boxen und Chunk-Anker (Marcel, 23.12.)
- [x] Auswahlrahmen und Kollision aller Blöcke folgen den Konturen der Modelle (`block/BlockShapes.java`); nach jeder
      Modelländerung `python3 tools/assets/check_shapes.py` ausführen
- [x] Wandmonitore im Verbund: Kabel auf der Rückseite ragte seitlich durch den Rahmen, dunkle Streifen an der Naht
- [x] Chunk-Anker: Fenster mit Karte 7 × 7, 60 FE/t je Chunk, läuft nur mit laufendem Computer (daneben oder am Kabel),
      Lua (`chunk_anchor`) und drei Blueprint-Bausteine
- [x] Im Spiel angesehen (24.12.): Rahmen, Monitorverbund von hinten, Anker-Fenster
- [x] Neuer Stand auf Testserver, Prism-Instanz und `.mrpack` (24.12., immer zusammen)
- [~] Kabel und Leitungen (24.12.): neu eingebaut (`tools/assets/design_conduit_v6.py` → `textures/block/conduit_v3/`), Aufbau wie
      Ender IO, gedämpfte Farben – Marcels Urteil im Spiel fehlt noch
- [~] Schraubenschlüssel `crazypc:wrench` wie Ender IO (24.12.): Fenster am Anschluss mit einem Reiter je Leitung, Strom mit
      Einfügen/Entnehmen, Netzwerk und Wasser an/aus; Schleichen + Rechtsklick baut die angezielte Leitung aus
- [x] Jede Leitung im Bündel einzeln anvisieren (24.12.): heller Umriss nur um diese (`ConduitOutline`), Jade nennt ihren Namen
- [x] Naht an der Blockkante beseitigt (24.12.): Textur wird gespiegelt statt gedreht
- [x] Linksklick baut nur die umrandete Leitung ab (24.12.)
- [~] Leitungen als Item neu (24.12.): 3D-Stück statt schräger Stift – Marcels Urteil fehlt noch
- [~] Item-Pipe `crazypc:item_pipe` (Marcel, 24.12.): 16 Items/s je Entnahme-Anschluss, jedes Inventar (auch andere Mods), teilt
      sich Platz 4 mit der zweiten Farbgruppe – Marcels Urteil fehlt
- [~] Anschlussfenster ausgebaut (Marcel, 24.12.): Wasser von Tank zu Tank mit Einfügen/Entnehmen (Tank ist jetzt auch für andere
      Mods ein NeoForge-Tank), Redstone an jeder Leitung (Netzwerk hat nur an/aus und Redstone, keine Richtung), bei Items und
      Wasser Verteilung, Filter mit 9 Plätzen und Leitungs-Upgrade I–III (4-, 16-, 64-fach) – Marcels Urteil fehlt
- [~] Farbadapter `crazypc:cable_adapter` (Marcel, 24.12.): verbindet an der Blockkante zwei Netzwerkkabel verschiedener Farbe, ohne
      Strom und ohne Fenster – im Spiel noch ansehen

## Server-Konsole und Kabel (Marcel, 24.12.)
- [x] Server-Konsole 10 FE/t, Holo-Steuertisch 30 FE/t, dazu 1 FE/t je Server; ohne Strom dunkles Fenster, Server und Netz
      laufen weiter. Switch 5 FE/t und Router 10 FE/t (Marcel, 24.12.; im Rack aus dem Rack), Funkbrücke 10 FE/t,
      Netzwerkspeicher 5 FE/t plus Festplatten
- [x] Konsolen leiten das Netz weiter (Farben getrennt) und verbinden sich direkt mit Konsole, Rack oder Computer daneben
- [x] Mittlere Maustaste nimmt die angezielte Leitung aus dem Bündel (`ConduitBlock#getCloneItemStack`)
- [x] Im Spiel angesehen (24.12.)

## Ingame-Wiki
- [~] Handbuch-Item „CrazyPC-Handbuch“ (Buch + Redstone, Rechtsklick öffnet das Wiki) und CrazyOS-App „Wiki“
- [~] 32 Seiten in 6 Kategorien (neu: „Netzwerk und Server“ mit Leitungen, Netzwerk, Server-Rack, Wasserkühlung; dazu `network`) (`assets/crazypc/wiki/`, Index in `index.txt`, Markdown-Auswahl mit Links und Item-Bildern)
- [~] Suche (einfach lostippen), Zurück, Bildlauf; `tools/assets/check_wiki.py` prüft Links, Items und Symbole
- [~] Stil wie CrazyOS: Kopfkarte mit Symbol, Einleitung, Tipp-/Achtung-Kästen, Tabellen, Code mit Syntaxfarben,
      Item-Karten, „Zurück / Weiter“-Karten, Seitenleiste mit Symbolen und Kategoriefarben, weicher Bildlauf
- [x] Im Spiel angesehen (22.12., CrazyOS-App Wiki)
- [~] Englische Seiten (22.12.): `wiki/en/` mit eigenem Index, gleiche Seiten-IDs; bei nicht-deutscher Spielsprache
      geladen (fehlende Seite → deutsch). Oberflächentexte der Wiki in den lang-Dateien. `check_wiki.py` prüft beide Sprachen

## Rückmeldung zu den neuen Geräten (Marcel, 24.12.)
- [x] Fenster für Chat-Gerät, Sensor-Station, Stromzähler (Verlauf der letzten Minute) und Rechen-Beschleuniger (Ausprobieren), aus einem Baukasten (`DevicePanel`)
- [x] Fragezeichen im Fenster erklärt das Gerät und öffnet die Seite im Handbuch, auch beim Spieler-Lager
- [x] Kartenleser und Nummernpad steuert immer der Computer, mitgeliefertes Programm `tuer`; ohne laufenden Computer bleibt die Tür zu
- [x] Keycard an einen Spieler binden (Schleichen + Rechtsklick); das Fenster zeigt, wem welche Karte gehört und wer zuletzt da war
- [x] Drucker mit Tinte in jeder Farbe; fehlende Farben mischt er aus Schwarz, Rot, Gelb und Blau
- [x] Hinweise an der Maus: Strom-Werte bei Blöcken, Kurzbeschreibung mit gehaltener Strg-Taste
- [x] Spieltests `geraete_fenster`, `drucker_farben`; `tuer_*` auf die neue Steuerung umgestellt

## Eisenbahn, Stufe 1 und 2 (Marcel, 24.12.)
- [x] Weiche `crazypc:rail_switch`: Lua oder Blueprint (Hand und Redstone am 24.12. auf Marcels Wunsch entfernt); verriegelt, solange eine Lore darauf ist
- [x] Gleismelder `crazypc:rail_sensor`: meldet und zählt Loren mit Name, Art, Richtung und Tempo
- [x] Halteschiene `crazypc:rail_stop`: hält Loren genau in der Mitte an und schickt sie auf Befehl los (`stop`, `open`, `send`)
- [x] Signal `crazypc:rail_signal`: nur eine Lampe, die das Programm stellt; misst, ob der Abschnitt frei ist. Es hielt erst selbst
      Loren an, das war für Minecraft unlogisch – Marcel wollte dafür eine eigene Schiene und alles über den PC
- [x] Normale Minecraft-Schienen und Loren bleiben unverändert

## Bürogeräte, Tablet und Unicode (Marcel, 24.12.)
- [x] Drucker `crazypc:printer`: druckt Text und Bilder, Kopierer; Ausdruck in den Rahmen oder direkt an die Wand
- [x] Fax mit eigener Nummer über Kabel oder Funk, Befehle `drucken` und `faxen`
- [x] CrazyOS-App „Malen“ (`.img`), dazu die Lua-Bibliothek `image`
- [x] Telefon `crazypc:phone`: Sprache über Simple Voice Chat, ohne den Mod als Textgespräch; Programme können abnehmen
- [~] Echte Sprache zwischen zwei Spielern ist noch nicht ausprobiert, dafür braucht es zwei Leute
- [x] Tablet `crazypc:tablet`: Bildschirm eines gekoppelten, laufenden PCs in Funkreichweite, Sicherheitsblock gilt
- [x] Rechen-Beschleuniger `crazypc:accelerator`: Prüfsummen, AES, Packen, Zufall, Musik in kleine WAV umwandeln
- [x] Unicode: alle Schriftzeichen tippen und anzeigen, breite Zeichen belegen zwei Felder, Lua-Bibliothek `unicode`
- [x] Wiki, Editor-Vorschläge und Bausteine auf Deutsch und Englisch, 6 neue Spieltests, im Spiel angesehen

## Ausstellung zum Ansehen
- Welt „CrazyPC Flach“, bei x = 30–62, z = 20–31: fast alle Blöcke nebeneinander. Neu aufbauen: `/function schau:schau`
  (Datenpaket `schau` in der Welt). Das Radio dort ist absichtlich aus.
- [x] In der Mod: `/crazypc showcase` baut die Ausstellung mit allen Blöcken, Teilen und 18 laufenden Computern, `/crazypc showcase
  build <spieler>` für einen anderen Besitzer (auch von der Konsole), `/crazypc showcase remove confirm` räumt ab. Baut nur auf leerer Fläche.
  Bauplan ändern: `tools/assets/gen_showcase.py`; Programme (auch die Spiele): `data/crazypc/lua/demos`, zweisprachig. Test: `ausstellung`
- Testserver: Eingang bei 330 −60 560
- [x] Bibliotheken für ComputerCraft-Programme: `window`, `paintutils`, `vector`, `settings`, `bit32` (laden erst bei Bedarf), dazu `textutils.unserializeJSON`, `fs.find`, `peripheral.getName`, `colors.fromBlit/packRGB/unpackRGB` (25.12.)

## Boxen und Klang (26.12.)
- [x] 10 neue Boxen, Entwurf in `docs/blockbench/boxen_entwurf.bbmodel`, erzeugt mit `tools/assets/design_boxes.py` (ersetzt `speaker_v2`
  und `subwoofer_v2`). Fünf davon verbinden sich zu großen: `box/StackBoxBlock`, Größen und Reichweiten in `box/BoxKind`
- [x] Eigene Lautstärke, Bass und Höhen je Box, im Fenster und per Lua; bewegte Membranen nach `music/BeatMap`
- [x] Gemessen mit 203 spielenden Boxen: höchstens 0,5 ms je Bild, mit 60-FPS-Grenze keine messbare GPU-Last
- [x] Erweiterungsblock: zusätzliche Kartenplätze für einen Computer (`expansion/ExpansionUnit`)
- [x] Fenster „Ton“ (`/crazypc sound`) für Spieler und Serverbetreiber, Musik lauter, Sichtweite der Membranen einstellbar
- [x] Membranen folgen getrennt Bass, Mitten und Höhen; Hochtöner sind eigene Teile (`boxen/bewegt/*_hoch`)

## Telefon mit Pegelanzeige (27.12.)
- [x] Zwei Balken im Gespräch zeigen, wer spricht. Gemessen am Server (`music/voice/VoiceMeter`), übertragen als `DataSlot` in `PhoneMenu`.
  Mit der echten Voice-Mod in beiden Versionen geprüft, Ablauf in `tools/spiel/telefontest.sh`

## Tastatur zum Spielen (28.12.)
- [x] Tastatur findet ihren Computer auch über Netzwerkkabel (`keyboard/KeyboardLink`)
- [x] Funktastatur: an einen Computer gebunden, 32 Blöcke weit (`keyboard/WirelessKeyboardItem`), Entwurf in `docs/blockbench/funktastatur.bbmodel`
- [x] Maus im Tippmodus auf erweiterten Monitoren und in der Vorschau (`client/TypingMouse`), neues Ereignis `monitor_move`, Maustaste als letzter Wert
- [x] Alt gibt die Figur kurz frei, ohne den Tippmodus zu beenden (`client/TypingPause`)

## Bahnübergang (30.12.2026)

- [x] Bahnübergang `crazypc:rail_crossing` (`rail/RailCrossing`): schließt nur durch Redstone oder Programm, keine Suche nach Zügen. Warnung, dann senkt sich der Balken; Länge 1 bis 6 Blöcke, Glocke abschaltbar
- [x] Unsichtbare Sperre `rail_crossing_arm` unter dem geschlossenen Balken, nur in Luft; verschwindet mit der Schranke
- [x] Balken und Blinklichter zeichnet `client/CrossingRenderer`, Modelle aus `tools/assets/design_crossing.py`, Entwurf in `docs/blockbench/bahnuebergang.bbmodel`
- [x] Lua, Ereignis `rail_crossing`, Blueprint-Baustein, Wiki, Rezept, Ausstellung (Stand Eisenbahn, mit Hebel), drei Spieltests; in beiden Versionen im Spiel angesehen

## Fahrscheine (30.12.2026)

- [x] Ticketautomat `crazypc:ticket_machine` und Ticketschranke `crazypc:ticket_gate` (Paket `ticket/`). Gesteuert wird nur vom angeschlossenen Computer:
  Er legt Fahrscheine, Bereiche und Preise fest und entscheidet, was die Schranke annimmt
- [x] Einzelfahrt und Tageskarte; die Einzelfahrt verschwindet beim Einlösen. Die Schranke nimmt auf Wunsch auch Bezahlung ohne Fahrschein
- [x] Fenster nur für den Besitzer: Verkäufe und Einnahmen am Automaten, Durchgänge an der Schranke
- [x] Wiki, Rezepte, Lua, Ausstellung, Programm `demos/fahrschein.lua`, Entwurf in `docs/blockbench/tickets.bbmodel`, drei Spieltests

## Fehlersuche in der ganzen Mod (30.12.2026)

- [x] `parallel.waitForAny` in einer Schleife endete mit „too many coroutines“; dazu neu `coroutine.close`
- [x] „Neue Datei“ leerte eine vorhandene Datei mit demselben Namen
- [x] Speichern von mehr als 30 000 Zeichen warf den Spieler vom Server, jetzt kommt eine Meldung
- [x] Windows: AltGr zählte im Editor als Strg, `{` kommentierte die Zeile aus
- [x] Programme mit Leerzeichen im Namen oder in Unterordnern starteten nicht (Schreibtisch, Dateien, `edit` mit Strg+R)
- [x] `fs.move` und `fs.copy` prüfen ungültige Ziele, Umbenennen kopiert nicht mehr; `string.format` mit Breite, Unendlich und großen Zahlen
- [x] Neustart und Absturz: Der alte Lauf eines Programms meldet dem neuen nichts mehr
- [x] Geräte merken sich keine Computer aus entladenen Chunks mehr; Kabelnetze rechnen neu, wenn ein Chunk an ihrer Grenze lädt oder entlädt
- [x] Kleinigkeiten: `ls -a`, Listen beim Kürzerwerden, `musik` bei unbekannter Länge
