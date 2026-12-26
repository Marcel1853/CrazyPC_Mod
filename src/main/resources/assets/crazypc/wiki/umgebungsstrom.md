# Wärme- und Leere-Generator
Zwei Generatoren für Nether und End, ganz ohne Brennstoff. Beide liefern höchstens **200 FE pro Tick**, fünfmal so viel wie ein [Kohlegenerator](generator).

@items crazypc:heat_generator crazypc:void_generator

## Wärmegenerator
Er misst die Temperatur: die Wärme der Gegend und dazu alles, was ihn in den **26 Blöcken rundherum** berührt, auch über Eck. Ab 40 °C gibt es Strom, bei 1240 °C ist die Grenze erreicht.

| Rundherum | Wirkung je Block |
|---|---|
| Lava | 40 °C, fließende Lava 20 °C |
| Lavakessel | 40 °C |
| Feuer, Lagerfeuer | 15 °C |
| Magmablock | 12 °C |
| Wasser, Eis, Schnee | kühlt um 20 °C |
| weiterer Wärmegenerator | kühlt um 60 °C |

**Im Nether** ist es von allein 200 °C warm, und alles Heiße zählt das Anderthalbfache. Dort reichen etwa 18 Lavablöcke für die volle Leistung. In der Oberwelt kommst du auch rundherum in Lava nur auf etwa 170 FE/t, in der Wüste etwas höher, im Schnee etwas tiefer.

Lava und Feuer werden nicht verbraucht.

## Leere-Generator
Er braucht **offenen Abgrund unter sich**: Unter ihm und den acht Feldern daneben darf bis ganz nach unten kein Block sein. Jede freie Säule zählt.

- **Im End** gibt es die volle Leistung, wenn alle neun Säulen frei sind und es mindestens 40 Blöcke in die Tiefe geht. Bau ihn über die Kante einer Insel hinaus.
- **In anderen Welten** zählt der Abgrund nur ein Viertel. Normalerweise ist dort unten Grundgestein, dann gibt es nichts. In einer Welt voller Leere, etwa Skyblock, sind es bis zu 50 FE/t.
- Stehen mehrere direkt nebeneinander, teilen sie sich den Abgrund: Jeder Nachbar kostet 10 %.

## Strom abnehmen
Beide speichern **50 000 FE** und geben bis zu 1 000 FE/t an Geräte und [Stromleitungen](stromnetz) daneben ab. **Rechtsklick** zeigt Messwert, Leistung und Speicher. Gemessen wird alle zwei Sekunden.

> Tipp: Eine Stromleitung unter dem Leere-Generator versperrt eine Säule. Schließ sie lieber an der Seite zur Insel oder oben an.
