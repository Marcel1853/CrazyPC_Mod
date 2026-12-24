# Ideen von Marcel

Gesammelt am 24.12.2026. Hier steht, was noch kommt; Fertiges wandert nach `ERLEDIGT.md`.

## Elektrische Eisenbahn

Großes Vorhaben, gedacht für später im Spiel. Ähnlicher Umfang wie bei bekannten Eisenbahn-Mods, aber alles elektrisch, am Computer
steuerbar und komplett selbst gebaut. In Stufen, damit nach jeder schon etwas fährt:

- [ ] **1. Weichen und Melder:** Weiche, die ein Computer (Lua und Blueprint) oder Redstone stellt. Gleismelder sagt, welche Lore gerade vorbeifährt
- [ ] **2. Signale:** rot und grün, von Hand programmiert oder automatisch, damit nie zwei Züge im selben Abschnitt sind
- [ ] **3. Züge:** Loren miteinander verbinden, auch Kistenloren. Elektrische Lok, die Strom braucht
- [ ] **4. Fahren:** Lok nach Programm oder Fahrplan zum Ziel schicken – oder der Spieler fährt selbst. Falsch gestellte Weiche = falscher Weg
- [ ] **5. Bahnhof:** Belader und Entlader für Kistenloren, passend zu Item-Pipe und automatischem Lager. Ladestelle für die Lok
- [ ] **6. Rohstoffe:** neue Schienen (Stromschiene, schnellere Schiene), dafür neue Erze und Zwischenteile
- [ ] Vorher klären: normale Minecraft-Schienen und Loren sollen weiter funktionieren, auch zusammen mit anderen Mods

## GPS-Bodenstation

Ein richtiges Bauwerk aus eigenen Blöcken, das man nach Plan aufbaut – keine Blöcke, die einfach zusammenwachsen wie beim Tank.

- [ ] **Neue Blöcke:** Fundament, Gittermast, Stromschiene (leitet Strom im Bauwerk nach oben), Signalverstärker, Atomuhr, Parabolschüssel, Steuerpult
- [ ] **Aufbau:** Fundament unten, Atomuhr und Verstärker in der Mitte, Mast nach oben, Schüssel ganz oben mit freiem Himmel
- [ ] **Bauhilfe:** Das Steuerpult zeigt fehlende Blöcke durchsichtig an ihrem Platz und sagt, was noch fehlt (kein Strom, kein Himmel)
- [ ] **Anlauf:** Die Atomuhr braucht viel Strom und eine Weile, bis sie genau geht. Vorher ist die Position ungenau
- [ ] **Reichweite und Genauigkeit:** Eine Station deckt einen großen Umkreis grob ab. Ab drei Stationen ist die Position auf den Block genau
- [ ] **Nutzen:** `gps.locate()` in Lua und ein Baustein im Blueprint, dazu Tablet und später die Lok. Ohne Station gibt es keine Position
- [ ] Privat oder für alle: Der Besitzer entscheidet, wer sein GPS benutzen darf
