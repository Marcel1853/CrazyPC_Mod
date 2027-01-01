# Chunk-Anker und Datenbunker
Der **Chunk-Anker** hält **1 bis 49 Chunks** um sich herum geladen – auch wenn kein Spieler in der Nähe ist. Maschinen, Computer und Funkgeräte laufen dort weiter.

@items crazypc:chunk_anchor

## Betrieb
- Braucht einen **laufenden Computer**: direkt daneben oder über eine Netzwerkleitung. Ohne Computer schaltet er ab.
- Braucht viel [Strom](strom): **60 FE/t je Chunk** (9 Chunks = 540 FE/t, 49 Chunks = 2940 FE/t). Ohne Strom schaltet er ab.
- Der Computer muss selbst in einem gewählten Chunk stehen, sonst geht alles aus, sobald kein Spieler mehr in der Nähe ist.
- Im Betrieb leuchten Kern und Lämpchen, darüber schwebt ein Raster aus 3 × 3 Feldern.
- Rechtsklick zeigt Karte, Zustand und Strom. Eingestellt wird der Anker nur **per Programm**, mit Lua oder Blueprint.
- Ohne Einstellung hält er 3 × 3 Chunks geladen.

```lua
local anker = peripheral.find("chunk_anchor")
anker.setRadius(2)            -- 5 × 5 Chunks, möglich ist 0 bis 3
anker.setChunk(3, 0, true)    -- dazu ein einzelner Chunk: 3 nach Osten
anker.setEnabled(true)        -- false schaltet ihn aus
print(anker.getStatus())
```

> Hinweis: Der Chunk-Anker lässt sich **nicht herstellen**. Es gibt ihn nur im Datenbunker.

## Der Datenbunker
Ein verlassener CrazyPC-Bunker, selten in **Ebenen, Wäldern, Taigas und Wiesen** der Oberwelt. Oben steht ein kleines Betonhaus mit dem Stumpf eines Sendemasts – darunter liegen drei Ebenen:

| Ebene | Was dort ist |
|---|---|
| 1 – Serverhalle | Reihen ausgeschlachteter Server-Racks, Kontrollpult, Zombie-Spawner |
| 2 – Technik | alte Kühlanlage, Tanks, überfluteter Bereich, Lagerraum, Skelett-Spawner |
| 3 – Tresor | Tresortür (Knopf daneben), zwei Höhlenspinnen-Spawner, die Beutetruhe im Gitterkäfig |

In der Tresortruhe liegt **mit etwas Glück (15 %) der Chunk-Anker**, dazu ein, zwei Computerteile und Rohstoffe. Die Fässer im Lager enthalten Kleinkram.
Manchmal steckt dazwischen eine Diskette, ein USB-Stick oder eine HDD mit einem **fertigen Programm**; der Name steht am Item. Ob es hält, was der Name verspricht, merkst du erst beim Starten – kaputt geht davon nichts. Auch kleine Spiele und Vorführungen sind dabei, zum Beispiel `flatter` oder `viergewinnt`; die meisten brauchen einen Monitor oben auf dem Computer und eine Grafikkarte. Richtig gute Programme wie `radiosender` (siehe [ui](ui)) sind extrem selten: Vielleicht findest du in deiner Welt nie eins.
Auch fertige **Baupläne** liegen dort, zum Beispiel eine Traumvilla mit Pool. In der Hand zeigen sie das Bauwerk als Hologramm, und ein [Roboter](roboter) baut es auf. Schau es dir vorher lieber genau an.

> Tipp: Die meisten Geräte im Bunker sind nur leere Hüllen – brauchbare Technik musst du selbst bauen.
