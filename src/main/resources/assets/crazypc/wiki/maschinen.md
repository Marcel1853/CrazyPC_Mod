# Maschinen
Vier Maschinen machen aus Rohstoffen Bauteile. Alle brauchen [Strom](strom); ein [Kohlegenerator](generator) direkt daneben reicht für den Anfang.

@items crazypc:crusher crazypc:press crazypc:extractor crazypc:assembler

| Maschine | Verbrauch | Aufgabe |
|---|---|---|
| Mahlwerk | 20 FE/t | mahlt Erze, Kohle, Quarz und Sand zu Staub und verwertet [durchgebrannte Teile](hitze) |
| Presse | 20 FE/t | macht Platten, Draht, Lötzinn und Siliziumscheiben |
| Harzpresse | 20 FE/t | presst aus jedem Gummibaumstamm 1 Harz |
| Montageautomat | 40 FE/t | baut Platinen, Chips und Computerteile zusammen |

## So kommst du zum ersten Computer
1. **Generator, Mahlwerk und Presse** baust du an der Werkbank, nur mit Material aus Minecraft.
2. **Kohle mahlen**, den Staub mit [Gummiharz](rohstoffe) zu Plastikgranulat mischen und zu Plastikplatten pressen.
3. **Kupfer zu Draht** und **Zinn zu Lötzinn** pressen. Draht, Plastik und Redstone ergeben Kleinteile.
4. **Platine (Stufe 1)** an der Werkbank bauen, damit dann den **Montageautomaten**.
5. **Sand oder Quarz mahlen**, im Ofen oder [Schmelzofen](schmelzofen) zu Silizium schmelzen und zu Scheiben pressen. Daraus macht der Montageautomat Mikrochips.
6. **CPU, RAM und SSD** im Montageautomaten bauen und in den [Computer](erster_computer) einsetzen.

Alle Rezepte stehen unter [Maschinenrezepte](maschinenrezepte) und in JEI, falls du die Mod installiert hast.

## Bedienung
- Die Reihenfolge der Zutaten ist egal. Liegt etwas Fremdes dabei, startet die Maschine nicht.
- Ohne Strom bleibt der Fortschritt stehen und geht danach weiter.
- Trichter und [Itemleitungen](leitungen) füllen von allen Seiten ein und holen nur fertige Teile heraus. Jede Zutat landet dabei nur in einem Platz.
- Ein Komparator misst, wie voll die Maschine ist.

## Upgrades
Rechts oben am Fenster sitzt eine Lasche. Ein Klick darauf klappt das Feld für die Upgrades auf. Vorn an der Maschine leuchtet für jede eingesetzte Sorte ein Lämpchen.

@items crazypc:machine_upgrade_speed crazypc:machine_upgrade_factory crazypc:machine_upgrade_eco

| Upgrade | Höchstens | Wirkung je Stück |
|---|---|---|
| Tempo-Upgrade | 4 | 50 % schneller, der Verbrauch steigt im selben Maß |
| Fabrik-Upgrade | Mahlwerk 4, Presse und Harzpresse 2 | eine weitere Reihe aus Eingang und Ausgang |
| Stromspar-Upgrade | 4 | 15 % weniger Strom |

- **Reihen:** Jede arbeitet für sich, auch mit verschiedenen Zutaten, und jede laufende Reihe braucht Strom. Dazu kommen je Fabrik-Upgrade 10 % beim Mahlwerk und 25 % bei Presse und Harzpresse.
- **Verteilen:** Der Knopf unter dem Strombalken verteilt alles gleichmäßig auf die Reihen, auch was Trichter und Leitungen bringen. Ausgeschaltet bleibt alles in dem Platz, in den du es legst.
- **Fabrik-Upgrade herausnehmen:** Was in der wegfallenden Reihe lag, kommt in dein Inventar.
- In den **Montageautomaten** passen nur Tempo- und Stromspar-Upgrades. Beide gibt es auch für den [Schmelzofen](schmelzofen).

> Tipp: Mit installiertem JEI zeigt ein Klick auf den Pfeil im Fenster alle Rezepte, und „+“ legt die Zutaten gleich hinein.
