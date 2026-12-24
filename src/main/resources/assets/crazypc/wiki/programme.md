# Befehle im Terminal
Diese Programme sind auf jedem Computer schon dabei. Tipp einfach den Namen ein und drück Enter.

## Dateien
| Befehl | Wirkung |
|---|---|
| `ls` | zeigt, was im Ordner liegt |
| `cd <ordner>` | wechselt den Ordner |
| `mkdir`, `cp`, `mv`, `rm` | Ordner anlegen, kopieren, verschieben, löschen |
| `cat <datei>` | zeigt den Inhalt einer Datei |
| `edit <datei>` | öffnet den Editor |

## Aus dem Internet
| Befehl | Wirkung |
|---|---|
| `import <adresse> [datei]` | lädt ein Programm von Pastebin oder GitHub und speichert es |
| `import run <adresse>` | startet es gleich, ohne es zu speichern |
| `pastebin get <code> [datei]`, `pastebin run <code>`, `wget <adresse> [datei]` | wie bei CC:Tweaked |

Als Adresse geht ein Pastebin-Code, eine GitHub-Seite oder kurz `nutzer/projekt/datei.lua`. In der App **Dateien** macht der Knopf **Importieren** dasselbe. In Lua gibt es `http.get(adresse)`; zurück kommt ein Griff mit `readAll()` und `readLine()` oder `nil` und der Grund.

> Hinweis: Fremde Programme laufen nur auf deinem Computer im Spiel, können dort aber Dateien ändern. Programme, die Teile von CC:Tweaked brauchen, die es hier nicht gibt, laufen nicht. Wer den Server betreibt, legt in der Konfiguration fest, welche Seiten erlaubt sind.

## System
| Befehl | Wirkung |
|---|---|
| `hw` | Teile, Strom und Temperatur – `hw watch` aktualisiert laufend |
| `strom` | Verbrauch aller Geräte im Netzwerk – `strom watch` aktualisiert laufend |
| `id`, `label <name>` | Nummer und Name des Computers |
| `peripherals` | welche Geräte angeschlossen sind |
| `time`, `clear`, `echo` | Uhrzeit, Bildschirm leeren, Text ausgeben |
| `reboot`, `shutdown` | neu starten, ausschalten |

## Geräte und Spaß
| Befehl | Wirkung |
|---|---|
| `monitor <seite> <programm>` | startet ein Programm auf einem Monitor |
| `redstone` | zeigt alle Redstone-Ein- und -Ausgänge |
| `grafik [seite]` | kleine Vorführung der [Grafikkarte](gpu) |
| `musik [datei]` | Musik-Player, braucht eine [Soundkarte](soundkarte) |
| `tv senden <frequenz>` / `tv <frequenz>` | bewegte Bilder über Funk senden und ansehen, siehe [broadcast](broadcast) |
| `lua` | Lua zum Ausprobieren, `exit()` beendet |
| `help [thema]` | Kurzhilfe |
