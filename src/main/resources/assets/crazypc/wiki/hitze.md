# Hitze und Kühlung
Wer viel rechnet, wird warm – auch in Minecraft. Je mehr Wärme die Teile erzeugen und je schwächer die Kühlung, desto heißer wird der Computer.

## Wie heiß ist zu heiß?
| Temperatur | Was passiert |
|---|---|
| unter 90 °C | alles im grünen Bereich |
| ab 90 °C | Rauch steigt auf, ein Warnton erklingt, Programme bekommen das Ereignis `overheat` |
| ab 110 °C | Teile können **durchbrennen** |

> Achtung: Ein durchgebranntes Teil ist kaputt und muss ersetzt werden. Behalte die Temperatur im Blick, wenn du große Teile einbaust.

@items crazypc:broken_part

## So bleibt er kühl
- **Lüfter** kühlen kräftig, brauchen aber etwas Strom.
- **Kühlkörper** kühlen schwächer, dafür ganz ohne Strom.
- **Wasser, Eis oder Schnee** neben dem Computer helfen zusätzlich.
- Für richtig viel Last gibt es die [Wasserkühlung](wasserkuehlung).

@items crazypc:fan crazypc:heatsink crazypc:water_block

## Das Biom macht's
Ein Computer kühlt nie unter die Umgebungstemperatur ab – und die hängt davon ab, wo er steht. Auf Wiesen und in Wäldern sind es 20 °C, im Schnee etwa 8 °C, in der Wüste bis zu 38 °C und im Nether noch mehr. Ein Rechenzentrum in der Wüste braucht also deutlich mehr Kühlung als eins im Eis.

## Die größten Hitzköpfe
Schnelle [Prozessoren](cpu) unter Last, die [Grafikkarte](gpu) beim Zeichnen und die [NVMe-SSD](speicher).

> Hinweis: In der CrazyPC-Konfiguration schaltet `heatEnabled = false` die Hitze ganz ab, `partDamage = false` nur das Durchbrennen.
