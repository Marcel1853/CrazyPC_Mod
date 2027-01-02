# Blockbench-Dateien

Entwürfe und alle Modelle des neuen Designs als Blockbench-Projekte (`.bbmodel`, Texturen eingebettet).

- `<familie>_v2.bbmodel` – alle Modellteile einer Gerätefamilie nebeneinander (aus `models/block/<familie>_v2/`),
  `audio_energie_v2` = Lautsprecher, Subwoofer, Kreativ-Energie
- `chunk_anker_entwurf.bbmodel` – Chunk-Anker aus und an
- `funk_entwurf.bbmodel` – ursprünglicher Entwurf der Funkgeräte (aus Blockbenchs Sicherung)
- `monitor_eigener_entwurf.bbmodel`, `item_overview.png` – von Marcel gespeichert
- `kohlegenerator_entwurf.bbmodel` – Kohlegenerator aus und an
- `datenbunker_entwurf.bbmodel` – Datenbunker mit allen Ebenen (Gruppen `oben`, `ebene1` … zum Ausblenden)

Die Quelle der Wahrheit sind die Python-Skripte in `tools/assets/` (`design_*.py`) – sie erzeugen Modelle und Texturen.
Änderungen in Blockbench müssen dort nachgezogen werden, sonst überschreibt der nächste Lauf sie.
`tools/assets/to_bbmodel.py` schreibt Modelle ohne Blockbench als `.bbmodel`, `preview_model.py` rendert eine Vorschau.

Hinweis: Blockbench (Flatpak) darf nicht direkt ins Projekt schreiben – erst nach `~/Dokumente` speichern, dann hierher
verschieben.
- `sicherheitsblock.bbmodel` – Sicherheitsblock aus und an
- `maschinen.bbmodel` – Mahlwerk, Presse, Harzpresse (an und aus) und Montageautomat
- `gummibaumholz.bbmodel` – alle Teile aus Gummibaumholz samt Laub. **Ausnahme:** Hier und bei `barren.bbmodel` ist das Blockbench-Projekt die Quelle der Wahrheit,
  `design_wood.py` übernimmt die Texturen daraus
- `barren.bbmodel` – Zinn- und Silberbarren und Nuggets, übernommen von `design_resources.py`
- `solarpanel.bbmodel` – Solarpanel (Einzelblock), gebaut von `design_solar.py`
- `teile.bbmodel` – alle Rohstoffe und Zwischenteile im Minecraft-Stil (Roherze, Stäube, Platten, Granulat, Kleinteile …), ebenfalls Quelle der
  Wahrheit für `design_resources.py`
- `buerogeraete.bbmodel` – Drucker, Telefon, Rechen-Beschleuniger (`design_office.py`)
- `eisenbahn.bbmodel` – Weiche, Gleismelder, Halteschiene, Signal (`design_rail.py`)
- `tueren.bbmodel` – Kartenleser und Nummernpad (`design_doors.py`)
- `stationen.bbmodel` – Chat-Gerät, Sensor-Station, Stromzähler, Spieler-Lager (`design_stations.py`) und die Festplatte im Laufwerk (`design_drive.py`)
- `erweiterungsblock.bbmodel` – Erweiterungsblock aus und an (`design_expansion.py`)
- `boxen_entwurf.bbmodel` – alle Boxen (`design_boxes.py`)
- `boxen_bewegt.bbmodel` – die beweglichen Membranen der Boxen, `…_hoch` sind die Hochtöner (`design_boxes.py`)
- `mikrofon.bbmodel` – Mikrofon aus und bereit (`design_microphone.py`)
- `mikrofonstaender.bbmodel` – Mikrofonständer, in Blockbench gezeichnet und **Quelle der Wahrheit**, `design_microphone.py` übernimmt ihn
- `gps_station.bbmodel` – Entwurf der GPS-Bodenstation: ganze Station und jeder der neun Blöcke einzeln, in Blockbench gezeichnet und **Quelle der Wahrheit**
- `roboter_entwurf.bbmodel` – vier Entwürfe für einen programmierbaren Roboter: Raupe, Drohne, Krabbler, Helfer (noch nichts davon eingebaut)
- `roboter_block_entwurf.bbmodel` – sechs Entwürfe für den Roboter in Blockform: Würfel, Kapsel, Rahmen, Werkzeugkiste, Mini-Tower, Zweiteiler (noch nichts davon eingebaut)
- `roboter_block2_entwurf.bbmodel` – Roboter in Blockform im Stil der Computer: Bildschirm, Augen, Pult, Achtkant; dazu „Augen“ mit steckbaren Modulen links, rechts und hinten (noch nichts davon eingebaut)
- `roboter.bbmodel` – **ausgewählte Form** für den Roboter: Bildschirm mit Gesicht (bereit, Arbeit, Akku fast leer, Fehler, aus; „CrazyOS“ wird nicht benutzt) und Module Funk, Chunk-Loader, Sensor, Akku; `tools/assets/design_robot.py` baut daraus die Spielmodelle (bisher Gehäuse, Gesichter und Akku-Modul). Werkzeuge sind im Spiel die echten Items
- `zug.bbmodel` – beide Loks (mit Sitz und Automatik-Lok), Kupplungsstange, Zugleitstelle, Belader, Entlader und Schienen, erzeugt aus `design_train.py`
- `zug_aussehen.bbmodel` – die sechs wählbaren Aussehen: Automatik-Loks, Loks mit Sitz und Waggons, erzeugt aus `design_train.py` (`train_kit.py`, `train_looks.py`, `train_wagons.py`)
- `zug_entwurf.bbmodel` – die 21 Entwürfe, aus denen gewählt wurde (im Spiel sind A, C, E, I, Q und R), erzeugt aus `entwurf_zuege.py` und `entwurf_zuege_2.py`
- `ruestung_entwurf.bbmodel` – Entwurf der Rüstung: Helm mit klappbarem Visier, zweiter Helm mit Bildschirm (`helm2`, Beispielgesichter daneben), Brustplatte, Hose, Stiefel (`entwurf_ruestung.py`, noch nicht eingebaut)
- `maschinen_upgrades_entwurf.bbmodel` – Entwurf der Maschinen-Upgrades Tempo, Fabrik und Stromspar, dazu das Mahlwerk ohne und mit Lämpchen (`design_items.py`, `design_machines.py`)
- `schmelzofen_entwurf.bbmodel` – Entwurf des Schmelzofens (2 × 2 × 2): Ofenwand, Ofenkern, lose und gestapelte Blöcke, fertiger Ofen aus und an (verworfen)
- `schmelzofen_entwurf_2.bbmodel` – zweite Runde für den Schmelzofen: gemauert, Kupferkessel, offener Tiegel, glatter Würfel, Turm, dazu die Anschlüsse mit Kabeln (verworfen)
- `schmelzofen_entwurf_3.bbmodel` – **ausgewählte Form** des Schmelzofens in drei Stufen: je Ofenwand, Ofenkern, Anschluss für alle vier Leitungen, aufgebaut, fertig an und aus (im Spiel aus `design_smelter.py`)
