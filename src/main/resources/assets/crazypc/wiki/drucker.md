# Drucker und Fax
Druckt Texte und Bilder auf Papier. Den Ausdruck hängst du in einen Rahmen oder klebst ihn an die Wand.

@items crazypc:printer crazypc:printout crazypc:building_plan

## Drucken
Leg **Papier** und **Farbstoff** ein. Jede Farbe hat ihren eigenen Tank, ein Farbstoff reicht für 8 Seiten. Tintenbeutel gehen als Schwarz, Weiß ist das Papier. Verbinde den Drucker mit dem Computer, direkt daneben oder mit einem [Netzwerkkabel](leitungen). Trichter und Item-Pipe füllen ihn auch.

| Befehl | Wirkung |
|---|---|
| `drucken <datei> [kopien]` | druckt Text oder ein Bild (`.img`) |
| `faxen <nummer> <datei>` | schickt es an einen anderen Drucker |

Bilder malst du in der App [Malen](malen), dort gibt es auch einen Knopf zum Drucken.

Eine Seite braucht jede Farbe, die auf ihr vorkommt. Fehlt eine, mischt der Drucker sie: Aus **Schwarz, Rot, Gelb und Blau** entsteht jede andere. Zeig im Fenster auf einen Tank, um den Vorrat zu sehen.

## Baupläne
@items crazypc:plan_stick crazypc:plan_paper crazypc:building_plan

Zuerst brauchst du den **App-Stick: Baupläne** aus dem Montageautomaten. Rechtsklick damit auf den Computer installiert die App. Der Stick wird nicht verbraucht und passt für beliebig viele Computer.

Die App **Baupläne** in CrazyOS druckt Bauwerke von deinem eigenen PC. Leg die Dateien in den Ordner `crazypc_bauplaene` in deinem Minecraft-Profil, der Knopf **Ordner öffnen** bringt dich hin. Die Ordner von Litematica, Create und WorldEdit zeigt die App auch.

| Datei | Programm |
|---|---|
| `.litematic` | Litematica |
| `.schem` | WorldEdit |
| `.nbt` | Create (Bauplan und Feder), Konstruktionsblock |

Wähl links ein Bauwerk aus. Rechts stehen Größe und Material. **Drucken** schickt es zum angeschlossenen Drucker. Das kostet ein Blatt **Blaupausenpapier** und eine Seite Tinte aus **jedem** Farbtank. Alle 15 Farben müssen da sein, gemischt wird bei Bauplänen nicht. Eine volle Runde Farbstoffe reicht für 8 Baupläne. Jeder Bauplan gilt für genau dieses Bauwerk.

Blaupausenpapier kommt ins Papierfach. Normale Seiten druckt der Drucker nur auf weißes Papier. Am bequemsten sind zwei Drucker, in der App wählst du den mit dem blauen Papier aus.

Ein Bauwerk darf höchstens 256 Blöcke lang, breit und hoch sein. Der Inhalt von Kisten und Tiere kommen nicht mit.

## Eigenes Bauwerk aufnehmen
Nimm **Blaupausenpapier** in die Hand. Das geht auch ohne Computer, das Papier wird dabei nicht verbraucht.

1. **Rechtsklick** auf den Block an einer Ecke. Ein Rahmen zeigt den Bereich und folgt deinem Blick
2. **Rechtsklick** auf die Ecke gegenüber. Schleichen + Mausrad schiebt sie in Blickrichtung, zum Beispiel nach oben
3. Noch ein **Rechtsklick**, Namen eintippen, **Speichern**

Leuchtet der Rahmen rot, ist der Bereich zu groß. Die Datei liegt danach in deinem Ordner `crazypc_bauplaene`. Drucken kannst du sie in der App, und auch WorldEdit kann sie öffnen. Bei Blöcken mit eigenem Fenster, etwa Truhen, hilft Schleichen + Rechtsklick.

## Bauplan als Hologramm
Nimm den gedruckten Bauplan in die Hand. Das Bauwerk steht dann durchsichtig dort, wo du hinschaust.

| Bedienung | Wirkung |
|---|---|
| Schleichen + Mausrad | dreht das Bauwerk |
| Rechtsklick | setzt es fest |
| danach Schleichen + Mausrad | schiebt es in Blickrichtung |
| danach Rechtsklick | öffnet das Fenster mit dem Material |

Richtig gesetzte Blöcke verschwinden aus dem Hologramm, falsche leuchten **rot**. Im Fenster steht, wie viele Blöcke fertig sind und was du je Material brauchst, dabeihast und was noch fehlt. **Drehen** dreht das Bauwerk, **Lösen** macht es wieder beweglich.

Der Platz steht auf dem Blatt. Du kannst den Bauplan also weglegen oder weitergeben, das Bauwerk bleibt an seiner Stelle.

## Aufhängen
Rechtsklick mit dem Ausdruck an eine Wand klebt ihn dort fest. Noch ein Rechtsklick dreht ihn, ein Schlag nimmt ihn wieder ab. In einen Rahmen passt er auch.

## Fax
Jeder Drucker hat eine eigene **Faxnummer**, sie steht oben im Fenster. Leg einen Ausdruck in den Scanner, tipp die Nummer ein und klick auf **Faxen**. Mit **Kopie** vervielfältigst du ihn.

Beide Drucker erreichen sich, wenn sie am selben Netz mit einem laufenden Computer hängen oder wenn die Computer an beiden Enden über [Funk](funk) verbunden sind. Wer keine Faxe will, schaltet das im Fenster ab.

## Mit einem Programm
```lua
local p = peripheral.find("printer")
p.printText("Vorrat: 64 Eisen", "Liste")
p.print{image = image.load("bild.img"), title = "Karte", copies = 2}
p.fax(101, "Bitte Kohle nachlegen")
```

| Funktion | Wirkung |
|---|---|
| `print{text, image, title, copies, size, color}` | druckt eine Seite; `size` 1 bis 4, `color` z. B. `colors.red` |
| `printText(text[, titel, kopien])` | Text, lange Texte auf mehrere Seiten |
| `printImage(bild[, titel, kopien])` | Bild, höchstens 128 × 128 Punkte |
| `printScreen([titel, kopien])` | was dein Programm mit [gpu](grafik) gemalt hat |
| `fax(nummer[, text, titel])` | faxen, ohne Text das Blatt im Scanner |
| `copy([anzahl])` | Blatt im Scanner kopieren |
| `getInk([farbe])` | Seiten je Farbe, z. B. `getInk(colors.red)` |
| `getPaper()`, `getQueue()`, `getState()`, `getNumber()` | Vorräte (Papier auch mit Sorte: `"paper"` oder `"plan"`), Warteschlange, Zustand, Faxnummer |

Ist alles gedruckt, kommt das Ereignis `printed`. Kommt ein Fax an, meldet er `fax` mit Nummer und Titel.
