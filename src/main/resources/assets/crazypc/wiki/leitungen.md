# Leitungen verlegen
Wasser, Strom, Items, Redstone und Netzwerk verlegst du wie bei Ender IO: Mehrere Leitungen teilen sich einen Block und laufen ordentlich nebeneinander her. In einen Block passen bis zu **4 Leitungen**. Jede Art hat überall denselben festen Platz, auch wenn sie allein liegt – darum laufen Strecken, Ecken und Abzweige immer gerade weiter. Die Leitungen sind dunkle Rohre mit einem Streifen: blau für Wasser, orange für Strom, türkis für Items, rote Schrägstriche für Redstone, beim Netzwerk in ihrer Farbe.

@items crazypc:network_cable_red crazypc:network_cable_blue crazypc:water_pipe crazypc:item_pipe crazypc:redstone_conduit crazypc:wrench crazypc:facade crazypc:conduit_upgrade_1

## So geht's
1. Nimm eine Leitung in die Hand und klicke auf einen Block. Dort entsteht ein Leitungsbündel.
2. Klickst du mit einer anderen Leitung auf das Bündel, kommt sie einfach dazu.
3. Leitungen verbinden sich von selbst mit Nachbarbündeln und mit Geräten daneben. An Geräten siehst du eine Anschlussplatte mit einem Kästchen je Leitung.
4. Wo mehrere Leitungen abbiegen oder abzweigen, sitzt ein dunkler Kasten.

## Die festen Plätze
| Platz | Leitung |
|---|---|
| 1 | Wasserleitung **oder** Redstoneleitung |
| 2 | Stromleitung |
| 3 | Netzwerkleitung Weiß, Orange, Magenta, Hellblau, Gelb, Limette, Rosa, Grau |
| 4 | Netzwerkleitung Hellgrau, Türkis, Lila, Blau, Braun, Grün, Rot, Schwarz **oder** die Itemleitung |

In einem Block hat also jeweils eine Netzwerkleitung aus jeder Farbgruppe Platz – zum Beispiel Limette und Rot, aber nicht Limette und Gelb.

## Leitungen wieder entfernen
| Aktion | Wirkung |
|---|---|
| Schleichen + Rechtsklick mit einer Leitung | Leitung daneben setzen, auch an Geräten mit Fenster |
| Schleichen + Rechtsklick mit dem Schraubenschlüssel | die angezielte Leitung herausnehmen |
| Abbauen (Linksklick) | nur die umrandete Leitung fällt heraus |

## Anschlüsse einstellen
Rechtsklick mit dem **Schraubenschlüssel** (oder leerer Hand) auf einen Anschluss öffnet sein Fenster. Jede Leitung hat dort einen eigenen Reiter.

| Leitung | Schalter |
|---|---|
| Stromleitung, Itemleitung, Wasserleitung am Tank | **Einfügen** (ins Gerät) und **Entnehmen** (aus dem Gerät) |
| Redstoneleitung | **Signal ausgeben** (ans Gerät) und **Signal aufnehmen** (vom Gerät) |
| Netzwerkleitung, Wasserleitung an Pumpe, Radiator, Computer | **Verbunden** an oder aus |

Der Pfeil am Kästchen zeigt die Richtung. Sind beide Schalter aus, ist die Leitung an diesem Gerät getrennt.

| Einstellung | Wirkung |
|---|---|
| **Redstone** (jede Leitung außer der Redstoneleitung) | *immer an*, nur *mit Signal* oder nur *ohne Signal*. Das Signal muss am Leitungsblock mit diesem Anschluss ankommen, von außen oder über die Redstoneleitung im selben Block. |
| **Verteilung** (Items, Wasser) | welches Ziel beim Entnehmen zuerst dran ist: *reihum*, *nächstes*, *fernstes* oder *zufällig* |
| **Filter** (Items, Wasser) | bis zu 9 Items; *Nur diese* oder *Alles außer*. Bei Wasser klickst du mit einem vollen Eimer hinein. Das Item wird nicht verbraucht. |
| **Upgrade** (Items, Wasser) | Leitungs-Upgrade I, II oder III am Entnahme-Anschluss: 4-, 16- oder 64-fache Menge |
| **Upgrade** (Strom) | ein Leitungs-Upgrade an einem Anschluss macht das ganze [Stromnetz](stromnetz) 1,5-, 2- oder 3-mal so schnell |

> Tipp: So trennst du einzelne Geräte vom Netz, ohne die Leitung umzulegen.

## Items verschieben
Die **Itemleitung** schließt an alles mit Inventar an: Kisten, Öfen, Trichter und Maschinen aus anderen Mods.
1. Verbinde die Inventare mit der Itemleitung. Am Anfang steht jeder Anschluss auf **Einfügen**.
2. Öffne den Anschluss an der Kiste, aus der geholt werden soll, und schalte **Entnehmen** ein und **Einfügen** aus.
3. Die Leitung holt bis zu **16 Items pro Sekunde** je Entnahme-Anschluss und verteilt sie reihum.

Steht ein Anschluss auf beidem, ist die Kiste ein Zwischenlager: Sie nimmt, was sonst nirgends hinpasst, und füllt die Ziele. Welche Seite du anschließt, zählt – ein Ofen nimmt von oben Zutaten, von der Seite Brennstoff und gibt unten Fertiges ab.

## Von Tank zu Tank pumpen
Verbinde beide Tanks mit der Wasserleitung und stelle den Anschluss am vollen Tank auf **nur Entnehmen**. Dann fließt **1 Eimer pro Sekunde** in die anderen Tanks, auch in Tanks und Maschinen aus anderen Mods. Stehen alle Anschlüsse auf beidem, fließt nichts – so bleibt ein Kühlkreislauf in Ruhe.

## Redstone weiterleiten
Die **Redstoneleitung** bringt ein Signal beliebig weit, ohne dass es schwächer wird. Das stärkste Signal, das irgendwo hineingeht, liegt im ganzen Netz an. Sie schließt sich von selbst an Hebel, Staub, Lampen, Türen, Kolben, Computer und andere Redstone-Blöcke an.
- An anderen Blöcken, etwa Stein oder Maschinen aus anderen Mods, klickst du mit dem **Schraubenschlüssel** auf die Seite des Blocks, an der die Leitung vorbeiläuft.
- Staub und gewöhnliche Blöcke geben ihr Signal um 1 schwächer an die Leitung ab. So hält es sich nicht selbst am Leben.
- Liegt sie mit anderen Leitungen in einem Block, schaltet ihr Signal deren Anschlüsse mit *mit Signal* oder *ohne Signal*.

### Einzeln schalten mit Mini-PC
Ein **Mini-PC** im Anschluss der Redstoneleitung gehört nur dem Computer. So löst du in einer ganzen Reihe Crafter genau einen aus, alles in derselben Leitung.
1. Leg durch denselben Leitungsblock auch ein Netzwerkkabel zum Computer.
2. Klick mit dem Schraubenschlüssel auf den Anschluss und steck den Mini-PC in den grünen Platz.

```lua
local r = peripheral.find("redstone_conduit")
r.setName("crafter_1", "Bretter")
r.pulse("Bretter")               -- kurzes Signal, nur hier
r.setOutput("redstone_lamp_1", true)  -- an, bis du es ausschaltest
print(r.getInput("lever_1"))     -- Signal vom Block
```

| Funktion | Wirkung |
|---|---|
| `getPlaces()` | alle Anschlüsse: `{name, block, input, output, canInput, canOutput}` |
| `setName("crafter_1", "Bretter")` | eigener Name |
| `setOutput(name, an)`, `setAnalogOutput(name, stärke)` | Signal an, aus oder mit Stärke 0 bis 15 |
| `pulse(name[, sekunden])` | kurzes Signal, ohne Angabe 0,1 Sekunden |
| `getInput(name)`, `getAnalogInput(name)` | Signal vom Block |
| `getOutput(name)`, `getAnalogOutput(name)` | was gerade ausgegeben wird |

- Beim Schalten geht statt eines Namens auch `"*"` für alle oder eine Liste wie `{"crafter_1", "crafter_2"}`.
- Ändert sich ein Eingang, kommt das Ereignis `redstone` mit dem Gerätenamen.
- Anschlüsse **ohne** Mini-PC arbeiten wie immer mit dem gemeinsamen Signal der Leitung.

## Leitungen verstecken
Eine **Fassade** lässt Leitungen wie einen normalen Block aussehen. Darauf kann man auch laufen.

| Aktion | Wirkung |
|---|---|
| Schleichen + Rechtsklick mit der Fassade auf einen Block | übernimmt sein Aussehen, der Block bleibt stehen |
| Rechtsklick mit der Fassade auf Leitungen | verdeckt sie |
| Fassade abbauen | nimmt nur die Fassade ab, die Leitungen bleiben |

Es gehen alle ganzen Blöcke ohne eigenes Fenster, auch Grasblöcke. Hinter Glas bleiben die Leitungen zu sehen.

Hältst du den **Schraubenschlüssel** in der Hand, werden alle Fassaden unsichtbar und du siehst die Leitungen. Schleichen + Rechtsklick in die Luft wechselt zwischen allen Leitungen und nur einer Sorte, z. B. nur Strom. Die anderen kannst du dann auch nicht aus Versehen abbauen.

## Welche Leitungen gibt es?
| Leitung | Wofür |
|---|---|
| Netzwerkleitung (16 Farben) | verbindet Computer, Server und Geräte – siehe [Netzwerk](netzwerk) |
| Wasserleitung | verbindet Pumpe, Radiator, Wasserkühler und Tank – siehe [Wasserkühlung](wasserkuehlung) |
| Itemleitung | bringt Items von Kiste zu Kiste oder Maschine |
| Redstoneleitung | bringt ein Redstone-Signal zu Lampen, Türen, Computern und Maschinen |
| Stromleitung | bringt Strom zu Computern, Racks und Pumpen – siehe [Stromleitung](stromnetz) |

Netzwerkleitungen färbst du mit Farbstoff um: eine Leitung und ein Farbstoff, oder acht Leitungen um einen Farbstoff herum.
