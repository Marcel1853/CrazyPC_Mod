# web – Internet
Damit fragen deine Programme beliebige Seiten im Internet: Wetter, Nachrichten, ein eigener Bot oder ein Chat. Zum Herunterladen von Programmen reicht [import](programme), dafür brauchst du keine Erlaubnis.

```lua
local antwort, grund = web.get("https://beispiel.de/wetter.json")
if antwort then
  print(antwort.code, antwort.json().temperatur)
else
  printError(grund)
end
```

## Wer darf das?
Im Einzelspieler darfst du es sofort. Auf einem Server dürfen es zuerst nur die Betreiber, die dann weitere Spieler freigeben.

- **Es zählt, wer den Computer gesetzt hat.** Wer gerade tippt, ist egal. Das gilt auch für Roboter und Automatik-Loks.
- Hat der Besitzer keine Erlaubnis, hilft es nicht, wenn ein Betreiber an den Computer geht.

### Wenn andere an deinen Computer gehen
Wer selbst ins Internet darf, kann alles. Für die übrigen Spieler gilt, sobald ein Programm auf deinem Computer im Internet war:

- Sie dürfen ihn bedienen und deine Programme starten. Die laufen weiter.
- **Programme und Autostart auf deinem Computer sind für sie gesperrt**: nicht ändern, nicht löschen, nicht umbenennen. Andere Dateien bleiben offen.
- Ihre eigenen Programme starten dort nicht, auch nicht von einem Stick.

Der Computer merkt sich, wer eine Datei zuletzt geschrieben hat. Vertraust du dem Programm eines anderen, öffne es und speichere es selbst.

War noch kein Programm im Internet, dürfen andere ihre Programme starten. Danach ist das Internet auf diesem Computer bis zum Neustart gesperrt.

`web` im Terminal zeigt, ob dieser Computer darf.

## Die Funktionen
| Funktion | Wirkung |
|---|---|
| `get(adresse[, einstellungen])` | Seite abrufen und warten; liefert die Antwort oder `nil` und den Grund |
| `send(adresse, daten[, einstellungen])` | Daten schicken und warten; Tabellen werden zu JSON |
| `save(adresse, datei)` | Antwort als Datei speichern |
| `start(adresse[, einstellungen])` | fragen ohne zu warten, liefert eine Nummer |
| `answer(nummer)` | Antwort abholen; `false`, solange sie unterwegs ist |
| `connect(adresse[, kopffelder])` | Dauerverbindung, siehe unten |
| `link(adresse, werte)` | Werte anhängen: `web.link("https://a.de/suche", {q = "Stein"})` |
| `encode(text)` | Text für eine Adresse umschreiben |
| `allowed([adresse])` | `true` oder `false` und der Grund |
| `guest()` | Name des Spielers ohne Erlaubnis, der gerade tippt, sonst `nil` |
| `left()` | freie Anfragen in dieser Minute |

**Die Antwort** ist eine Tabelle: `ok`, `code` (200 = gut), `text`, `headers` (Namen klein geschrieben), `address` und `json()`. Auch ein Fehler der Seite wie 404 ist eine Antwort, dann ist `ok` falsch.

**Einstellungen** sind eine Tabelle: `method` (GET, POST, PUT, PATCH, DELETE, HEAD, OPTIONS), `headers`, `data`, `timeout` in Sekunden (höchstens 30) und `binary = true` für Daten, die kein Text sind.

## Mehrere Seiten gleichzeitig
```lua
local nummer = web.start("https://beispiel.de")
while true do
  local ereignis, id = os.pullEvent("web_answer")
  if id == nummer then print(web.answer(id).text) break end
end
```

## Dauerverbindung
Für Seiten, die sich von selbst melden (WebSocket). Die Adresse beginnt mit `wss://`.

```lua
local leitung = assert(web.connect("wss://beispiel.de/chat"))
leitung.send("Hallo")
print(leitung.receive(10))   -- höchstens 10 Sekunden warten
leitung.close()
```

`receive()` ohne Zahl wartet beliebig lange. Kommt nichts oder ist die Verbindung zu, liefert es `nil` und den Grund. Dazu gibt es die [Ereignisse](ereignisse) `web_message`, `web_open` und `web_closed`.

## Ausprobieren: CrazyPC live
Ein fertiges Beispiel verbindet einen Computer mit einer Seite in deinem Browser. Beide Seiten steuern sich gegenseitig: Lampen schalten, Texte schicken, zusammen malen, Klavier spielen, Wetter holen und Messwerte ansehen.

1. Lade den Ordner `web-live` [auf GitHub](https://github.com/Marcel1853/CrazyPC_Mod/tree/master/examples/web-live) herunter und starte darin `python3 server.py --tunnel`.
2. Hol das Programm in Minecraft: `import Marcel1853/CrazyPC_Mod/examples/web-live/live.lua`
3. Gib den Befehl ein, den der Server anzeigt, und öffne `http://localhost:8137` im Browser.

Alles ist zum Abschauen und Umbauen gedacht. Was du brauchst und was der Tunnel macht, steht in der Anleitung im Ordner.

## Grenzen und Schutz
- Nur verschlüsselte Seiten (`https` und `wss`). Das Heimnetz und der Server selbst sind **immer** gesperrt, auch über Umwege.
- Je Computer vier Anfragen gleichzeitig, je Spieler 60 pro Minute. Nachrichten haben höchstens 64 KB.
- Leitet eine Seite auf eine andere um, gehen deine Kopffelder und Daten nicht mit.
- Geht der Computer aus, enden alle Verbindungen.

> Hinweis: Schreib keine Passwörter oder Schlüssel in Programme auf Computern, an die andere herankommen. Schütze sie mit dem [Sicherheitsblock](sicherheit).

## Für Betreiber
In den [Einstellungen](einstellungen) unter „Eigene Anfragen“ oder mit Befehlen:

| Befehl | Wirkung |
|---|---|
| `/crazypc web` | zeigt, was gerade gilt |
| `/crazypc web off`, `on` | ausschalten, einschalten |
| `/crazypc web listed` | nur Betreiber und Spieler auf der Liste (Anfangswert) |
| `/crazypc web everyone` | alle Spieler |
| `/crazypc web add <Spieler>`, `remove` | auf die Liste setzen, streichen |

Außerdem einstellbar: gesperrte Seiten, nur bestimmte Seiten, Anfragen pro Minute, Größen und Zahl der Dauerverbindungen. Im Serverprotokoll steht, welcher Spieler welche Seite aufruft.
