# Strom
Ohne Strom läuft nichts. Computer nehmen FE (auch RF genannt) von jeder Seite an – aus Leitungen, Akkus oder Generatoren anderer Mods.

Im Computer selbst steckt ein kleiner Akku für **50 000 FE**. Damit überbrückt er kurze Pausen, ohne gleich auszugehen.

Den ersten eigenen Strom liefert der [Kohlegenerator](generator), ohne Brennstoff geht es mit [Solarpanels](solar). Über größere Strecken bringst du Strom mit [Stromleitungen](stromnetz); speichern kannst du ihn in Powercells.

## Wer braucht wie viel?
| Teil | Verbrauch |
|---|---|
| [CPU](cpu) | wenig im Leerlauf, deutlich mehr unter Last |
| [RAM](ram), [Festplatte](speicher) | ein fester, kleiner Anteil |
| [Lüfter](kuehlung) | ein wenig, solange sie laufen |
| [Grafikkarte](gpu) | mehr, je mehr sie zeichnet |
| [Monitor](monitor) | 0,5 FE/t je Block, erweitert 1 FE/t |
| [Laufwerk](laufwerk), [Disketten-Array, USB-Hub](mehrfachlaufwerke) | 1, 3 und 2 FE/t |
| [Lautsprecher](lautsprecher), [Subwoofer](subwoofer) | 0,5 und 1 FE/t, bei Musik zusätzlich über die Soundkarte |

Monitore, Laufwerke und Lautsprecher brauchen **keinen eigenen Stromanschluss**: Sie hängen am Strom des Computers, an dem sie stehen oder mit dem sie per Netzwerkkabel verbunden sind. Teilen sich mehrere laufende Computer ein Gerät, teilen sie sich auch seinen Verbrauch.

Wie viel dein Computer gerade zieht, zeigt `hw` im Terminal. In Lua fragst du es mit `hw.getEnergyUsage()` ab (FE pro Tick), den Anteil der Geräte mit `hw.getDeviceEnergyUsage()`.

## Verbrauch im ganzen Netz
`strom` im Terminal zeigt alle Geräte im [Netzwerk](netzwerk) mit ihrem Verbrauch und die Summe: Computer, Server, Switch, Router, Netzwerkspeicher, Konsolen, Funkgeräte und mehr. Maschinen und Pumpen zählen mit, wenn ein Adapter davor steht.

- `strom watch` aktualisiert jede Sekunde.
- `monitor left strom watch` zeigt es auf einem [Monitor](monitor), hier dem an der linken Seite.
- In Lua: `network.getEnergyUsage()` für die Summe, `network.getEnergyDevices()` für die Liste. Im [Blueprint](blueprint) heißt der Baustein **Netz-Verbrauch lesen**.

## Wenn der Akku leer ist
Dann schaltet sich der Computer ab. Keine Sorge: Deine Dateien bleiben erhalten. Sobald wieder Strom fließt, schaltest du ihn einfach neu ein.

> Hinweis: Wer ohne Strom spielen möchte, schaltet in den [Einstellungen](einstellungen) auf der Seite **Computer** „Strom nötig“ aus.
