# Befehle im Terminal
Diese Programme sind auf jedem Computer schon dabei. Tipp einfach den Namen ein und drück Enter.

## Schneller tippen
Beim Tippen steht der passende Vorschlag **grau** hinter dem Cursor: zuerst Befehle, die du schon einmal eingegeben hast, dann Programme, Dateien und Ordner.

| Taste | Wirkung |
|---|---|
| Tab | Vorschlag übernehmen, noch einmal: nächster Vorschlag |
| → am Zeilenende | Vorschlag übernehmen |
| ↑ / ↓ | frühere Befehle durchblättern |

**Kopieren:** Halte die **Umschalttaste** und ziehe mit der Maus über den Text, oder klicke mit Umschalt auf eine Zeile. Beim Loslassen liegt er in der Zwischenablage, ohne `lua>` davor. Im Editor fügst du ihn mit **Strg+V** ein. So kommt ein Test aus der Lua-Konsole direkt in dein Programm.

`history` listet alle Befehle seit dem Start auf. In der `lua`-Konsole ergänzt Tab auch Namen wie `redstone.setOutput(`. Eigene Vorschläge für dein Programm: `shell.setCompletion("name", function(wort) return {"enden"} end)`.

## Dateien
| Befehl | Wirkung |
|---|---|
| `ls` | zeigt, was im Ordner liegt |
| `cd <ordner>` | wechselt den Ordner |
| `clone` | alles auf eine neue Festplatte kopieren – siehe [Festplatten](speicher) |
| `mkdir`, `cp`, `mv`, `rm` | Ordner anlegen, kopieren, verschieben, löschen |
| `cat <datei>` | zeigt den Inhalt einer Datei |
| `edit <datei>` | öffnet den Editor |

## Andere Programmiersprachen
Zusatzmods können weitere Sprachen mitbringen. Welche es ist, erkennt CrazyOS an der **Dateiendung**: `spiel.bas` läuft dann genauso wie `spiel.lua`, auch als `startup.bas` und mit `require`. Der Editor zeigt die passenden Farben. `os.languages()` nennt alle Sprachen auf diesem Computer.

> Du willst selbst eine Zusatzmod schreiben? Die Anleitung mit fertiger Beispiel-Mod liegt [auf GitHub](https://github.com/Marcel1853/CrazyPC_Mod/blob/master/docs/MOD_API.de.md).

## Aus dem Internet
| Befehl | Wirkung |
|---|---|
| `import <adresse> [datei]` | lädt ein Programm von Pastebin oder GitHub und speichert es |
| `import run <adresse>` | startet es gleich, ohne es zu speichern |
| `pastebin get <code> [datei]`, `pastebin run <code>`, `wget <adresse> [datei]` | wie bei CC:Tweaked |

Als Adresse geht ein Pastebin-Code, eine GitHub-Seite oder kurz `nutzer/projekt/datei.lua`. In der App **Dateien** macht der Knopf **Importieren** dasselbe. In Lua gibt es `http.get(adresse)`; zurück kommt ein Griff mit `readAll()` und `readLine()` oder `nil` und der Grund.

### Beispiele ausprobieren
Fertige Beispielprogramme stecken nicht in der Mod, sie liegen [auf GitHub](https://github.com/Marcel1853/CrazyPC_Mod/tree/master/examples). Hol sie mit `import` und der Adresse der Datei:

| Adresse | Was es ist |
|---|---|
| `Marcel1853/CrazyPC_Mod/examples/hologram/sonne.lua` | Sonnensystem als [Hologramm](hologramm) |
| `Marcel1853/CrazyPC_Mod/examples/hologram/uhr.lua` | Uhr als Hologramm |
| `Marcel1853/CrazyPC_Mod/examples/hologram/werte.lua` | Messwerte als Hologramm |
| `Marcel1853/CrazyPC_Mod/examples/web-live/live.lua` | Computer und Browser verbinden, siehe [web](web) |

Eigene Programme können auch beliebige Internetseiten fragen, siehe [web](web).

> Hinweis: Fremde Programme laufen nur auf deinem Computer im Spiel, können dort aber Dateien ändern. Programme, die Teile von CC:Tweaked brauchen, die es hier nicht gibt, laufen nicht. Wer den Server betreibt, legt in der Konfiguration fest, welche Seiten erlaubt sind.

## System
| Befehl | Wirkung |
|---|---|
| `hw` | Teile, Strom und Temperatur – `hw watch` aktualisiert laufend |
| `strom` | Verbrauch aller Geräte im Netzwerk – `strom watch` aktualisiert laufend |
| `id`, `label <name>` | Nummer und Name des Computers, Nummer des Laufwerks |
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
| `gps`, `gps senden` | Position zeigen, Signal der [GPS-Station](gps) senden |
| `roboter neu`, `roboter status`, `roboter steuern` | Programme, Daten und Fernsteuerung für den [Roboter](roboter) |
| `zug`, `zug nach`, `zug plan`, `zug stop` | Züge ansehen, losschicken und Fahrpläne geben, siehe [Elektrische Züge](zuege) |
| `tv senden <frequenz>` / `tv <frequenz>` | bewegte Bilder über Funk senden und ansehen, siehe [broadcast](broadcast) |
| `tuer [autostart]` | steuert Kartenleser und Nummernpad, siehe [Keycard und Nummernpad](tueren) |
| `drucken <datei> [kopien]`, `faxen <nummer> <datei>` | druckt oder faxt eine Datei, siehe [Drucker und Fax](drucker) |
| `lua` | Lua zum Ausprobieren, `exit()` beendet |
| `help [thema]` | Kurzhilfe |
