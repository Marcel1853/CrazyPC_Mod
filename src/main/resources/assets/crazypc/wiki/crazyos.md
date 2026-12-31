# Desktop und Apps
CrazyOS ist die Oberfläche deines Computers. Wie sie aussieht, suchst du dir selbst aus.

## Die Apps
| App | Wofür |
|---|---|
| Editor | Lua-Dateien schreiben – mit Syntaxfarben und Dateibaum |
| Dateien | Ordner und Dateien anlegen, verschieben, löschen |
| Terminal | der Bildschirm des Computers mit der Befehlszeile |
| System | Prozessor, Speicher, Temperatur und Strom als Verlauf |
| Blueprint | Programme aus Bausteinen zusammenklicken – siehe [Blueprint-Editor](blueprint) |
| Wiki | dieses Handbuch |
| Einstellungen | Oberfläche, Hintergrundbild und Farbe wählen |

## Vier Oberflächen
@items crazypc:interface_stick_1 crazypc:interface_stick_2 crazypc:interface_stick_3

Ein neuer Computer kennt nur **Klassisch**. Die anderen Oberflächen kommen mit einem **Oberflächen-Stick**: Rechtsklick damit auf den Computer, den Einschub im Rack oder einen angeschlossenen Monitor. Der Stick wird nicht verbraucht und passt für beliebig viele Computer.

- **Zusammenlegen:** Nimm im Inventar einen Stick auf und klicke ihn mit der rechten Maustaste auf einen anderen. Danach hat einer alle Oberflächen von beiden.
- Die App [Baupläne](drucker) hat ihren eigenen Stick, er funktioniert genauso.
- Baust du einen Computer ab, ist die Installation weg. Einschübe behalten sie.

Unter **Einstellungen** wählst du dann das Aussehen. Es gilt nur für dich. Fehlt deine Oberfläche auf einem Computer, siehst du die höchste, die dort installiert ist.

| Oberfläche | So ist sie |
|---|---|
| Schreibtisch | Fenster zum Verschieben, deine Dateien als Symbole, Leiste mit Startmenü |
| Startseite | große Kacheln, Messwerte, zuletzt geöffnete Dateien, Suche – einfach lostippen |
| Kommandozentrale | Editor, Terminal, Geräte und Messwerte nebeneinander in einer Leuchtfarbe |
| Klassisch | Apps links, eine App füllt den Bildschirm |

## Fenster auf dem Schreibtisch
- **Verschieben:** an der Titelleiste ziehen. **Größe:** an der Ecke unten rechts ziehen.
- **Knöpfe:** gelb = ablegen, grün = ganz groß, rot = schließen. Doppelklick auf die Titelleiste macht auch groß.
- **Dateien** auf dem Schreibtisch öffnest du mit einem Doppelklick.

In der Kommandozentrale wechselst du mit **Alt+1** bis **Alt+6** den Bereich.

## Vorschläge beim Schreiben
In Lua-Dateien zeigt der Editor beim Tippen eine Liste mit passenden Funktionen, Variablen und Bausteinen, daneben eine kurze Erklärung.

| Taste | Wirkung |
|---|---|
| **↑** / **↓** | auswählen |
| **Tab** oder **Enter** | einsetzen, auch per Mausklick |
| **Esc** | Liste schließen |
| **Strg+Leertaste** | Liste jederzeit öffnen |

Hinter einem Punkt stehen die Funktionen der Bibliothek oder des Geräts: Nach `local m = peripheral.find("monitor")` schlägt `m.` alles vor, was ein Monitor kann. In Anführungszeichen gibt es Seiten, Gerätearten und [Ereignisse](ereignisse). In den Klammern siehst du, welche Angaben die Funktion braucht.

## Tastenkürzel im Editor
| Taste | Wirkung |
|---|---|
| Strg+S | speichern |
| F5 | Programm ausführen |
| Strg+Z / Strg+Y | rückgängig / wiederholen |
| Strg+/ | Zeile auskommentieren |
| Strg+W | Tab schließen |

> Tipp: Fehlen dem Computer Teile oder Strom, zeigt CrazyOS dir genau, was los ist.
