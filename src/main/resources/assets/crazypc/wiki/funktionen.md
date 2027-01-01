# Lua-Funktionen
Alles, was in jedem Programm sofort da ist. Dieselbe Liste schlägt dir der Editor beim Tippen vor. Wie die Sprache selbst funktioniert, steht unter [Die Sprache Lua](sprache).

## Grundfunktionen
| Funktion | Was sie macht |
|---|---|
| `print(…)` | Text ausgeben, danach neue Zeile |
| `write(text)` | Text ausgeben ohne neue Zeile |
| `printError(…)` | Text in Rot ausgeben |
| `read()` | Eingabe des Spielers lesen |
| `sleep(sekunden)` | kurz warten |
| `pairs(tabelle)` | alle Einträge einer Tabelle durchgehen |
| `ipairs(liste)` | Liste der Reihe nach durchgehen |
| `type(wert)` | Art des Werts: "number", "string", "table" … |
| `tostring(wert)` | in Text umwandeln |
| `tonumber(text)` | in eine Zahl umwandeln, sonst nil |
| `pcall(funktion, …)` | Funktion aufrufen und Fehler abfangen |
| `xpcall(funktion, beiFehler)` | wie pcall, mit eigener Fehlerfunktion |
| `error(text)` | mit einer Fehlermeldung abbrechen |
| `assert(bedingung, text)` | Fehler, wenn die Bedingung nicht stimmt |
| `select(nummer, …)` | Werte ab dieser Nummer, "#" zählt sie |
| `next(tabelle, schlüssel)` | nächster Eintrag einer Tabelle |
| `require(name)` | Bibliothek laden, z. B. "ui" |
| `load(code)` | Lua-Text in eine Funktion verwandeln |
| `loadstring(code)` | wie load |
| `loadfile(pfad)` | Datei als Funktion laden |
| `dofile(pfad)` | Datei ausführen |
| `setmetatable(tabelle, meta)` | Metatabelle setzen |
| `getmetatable(tabelle)` | Metatabelle abfragen |
| `rawget(tabelle, schlüssel)` | lesen ohne Metatabelle |
| `rawset(tabelle, schlüssel, wert)` | schreiben ohne Metatabelle |
| `rawequal(a, b)` | vergleichen ohne Metatabelle |
| `rawlen(tabelle)` | Länge ohne Metatabelle |
| `unpack(liste)` | Liste in einzelne Werte zerlegen |
| `collectgarbage()` | Arbeitsspeicher aufräumen |

## string – Texte
Geht auch direkt am Text: `name:upper()` ist dasselbe wie `string.upper(name)`. Suchmuster sind unter [Die Sprache Lua](sprache) erklärt.

| Funktion | Was sie macht |
|---|---|
| `string.format(muster, …)` | Text zusammensetzen, z. B. "%d Stück" |
| `string.len(text)` | Länge |
| `string.sub(text, von, bis)` | Ausschnitt |
| `string.upper(text)` | in Großbuchstaben |
| `string.lower(text)` | in Kleinbuchstaben |
| `string.rep(text, anzahl)` | wiederholen |
| `string.reverse(text)` | umdrehen |
| `string.find(text, muster)` | suchen, liefert Anfang und Ende |
| `string.match(text, muster)` | passenden Teil holen |
| `string.gmatch(text, muster)` | alle passenden Teile durchgehen |
| `string.gsub(text, muster, ersatz)` | ersetzen |
| `string.byte(text, stelle)` | Zeichennummer |
| `string.char(nummer, …)` | Zeichen aus Nummer |

## table – Listen
| Funktion | Was sie macht |
|---|---|
| `table.insert(liste, wert)` | hinten anfügen |
| `table.remove(liste, stelle)` | entfernen, ohne Stelle das letzte |
| `table.concat(liste, trenner)` | Liste zu einem Text verbinden |
| `table.sort(liste, vergleich)` | sortieren |
| `table.pack(…)` | Werte in eine Liste packen |
| `table.unpack(liste)` | Liste in einzelne Werte zerlegen |

## math – Rechnen
| Funktion | Was sie macht |
|---|---|
| `math.random(von, bis)` | Zufallszahl |
| `math.randomseed(zahl)` | Startwert für den Zufall |
| `math.floor(x)` | abrunden |
| `math.ceil(x)` | aufrunden |
| `math.abs(x)` | Betrag, immer positiv |
| `math.max(…)` | größte Zahl |
| `math.min(…)` | kleinste Zahl |
| `math.sqrt(x)` | Wurzel |
| `math.pow(x, y)` | x hoch y |
| `math.exp(x)` | e hoch x |
| `math.log(x)` | Logarithmus |
| `math.log10(x)` | Logarithmus zur Basis 10 |
| `math.fmod(x, y)` | Rest beim Teilen |
| `math.modf(x)` | ganze Zahl und Rest |
| `math.sin(x)` | Sinus (Bogenmaß) |
| `math.cos(x)` | Kosinus (Bogenmaß) |
| `math.tan(x)` | Tangens (Bogenmaß) |
| `math.asin(x)` | Arkussinus |
| `math.acos(x)` | Arkuskosinus |
| `math.atan(x)` | Arkustangens |
| `math.atan2(y, x)` | Winkel eines Punktes |
| `math.deg(x)` | Bogenmaß in Grad |
| `math.rad(x)` | Grad in Bogenmaß |
| `math.pi` | Kreiszahl 3,14159… |
| `math.huge` | unendlich |
| `math.maxinteger` | größte ganze Zahl |
| `math.mininteger` | kleinste ganze Zahl |

## coroutine – Koroutinen
| Funktion | Was sie macht |
|---|---|
| `coroutine.create(funktion)` | Koroutine anlegen |
| `coroutine.resume(co, …)` | fortsetzen |
| `coroutine.yield(…)` | pausieren |
| `coroutine.status(co)` | Zustand: "suspended", "running", "dead" |
| `coroutine.running()` | laufende Koroutine |
| `coroutine.wrap(funktion)` | Koroutine als Funktion |
| `coroutine.close(co)` | wartende Koroutine beenden und ihren Platz freigeben |
| `coroutine.isyieldable()` | darf hier pausiert werden? |

## unicode – Schriftzeichen
Gehört nicht zum normalen Lua, sondern zu CrazyOS. Nützlich für Emojis und breite Zeichen, siehe [Malen, Bilder und Schriftzeichen](malen).

| Funktion | Was sie macht |
|---|---|
| `unicode.width(text)` | Breite in Feldern, Emojis zählen doppelt |
| `unicode.len(text)` | Zahl der Zeichen |
| `unicode.sub(text, von, bis)` | Ausschnitt nach Zeichen |
| `unicode.char(nummer, …)` | Zeichen aus Unicode-Nummern |
| `unicode.code(text, stelle)` | Unicode-Nummer eines Zeichens |
| `unicode.fit(text, felder)` | kürzen, bis es in so viele Felder passt |
| `unicode.next(text, position)` | Position nach dem nächsten Zeichen |
| `unicode.prev(text, position)` | Position vor dem letzten Zeichen |

## bit32 – Bits
| Funktion | Was sie macht |
|---|---|
| `bit32.band(…)` | und |
| `bit32.bor(…)` | oder |
| `bit32.bxor(…)` | entweder oder |
| `bit32.bnot(zahl)` | alle Bits umdrehen |
| `bit32.btest(…)` | ist ein gemeinsames Bit gesetzt? |
| `bit32.lshift(zahl, stellen)` | nach links schieben |
| `bit32.rshift(zahl, stellen)` | nach rechts schieben |
| `bit32.arshift(zahl, stellen)` | nach rechts, Vorzeichen bleibt |
| `bit32.lrotate(zahl, stellen)` | nach links drehen |
| `bit32.rrotate(zahl, stellen)` | nach rechts drehen |
| `bit32.extract(zahl, stelle, breite)` | Bits herauslesen |
| `bit32.replace(zahl, wert, stelle, breite)` | Bits ersetzen |

## Was CrazyOS noch mitbringt
Für den Computer selbst gibt es eigene Bibliotheken: [term](term) für den Bildschirm, [fs](fs) für Dateien, `os` für [Ereignisse](ereignisse) und Zeit, [redstone](redstone), [peripheral](peripherie) für Geräte, [gpu](grafik) für Pixelgrafik und [ui](ui) für Knöpfe.

Alle normalen Lua-Funktionen erklärt ausführlich das offizielle [Lua-Handbuch (englisch)](https://www.lua.org/manual/5.2/).
