# Radio
Musik für deine Basis: Das Radio spielt Schallplatten und deine eigene Musik als MP3, OGG oder WAV.

@items crazypc:radio

Rechtsklick öffnet das Radio-Fenster. Oben steht das laufende Lied (beim Empfang auch die Frequenz), darunter liegt der Platz für eine Schallplatte oder einen USB-Stick.

Solange es spielt, braucht das Radio **2 FE/t** – aus einer [Stromleitung](stromnetz) oder einer Stromquelle direkt daneben. Der eingebaute Speicher reicht für gut anderthalb Minuten. Ist er leer, schweigt das Radio und spielt mit neuem Strom von selbst weiter.

## Woher kommt die Musik?
| Im Platz | Das Radio spielt |
|---|---|
| Schallplatte | die Platte, immer wieder von vorn |
| USB-Stick | alle Lieder auf dem Stick, eins nach dem anderen |
| nichts | den Musikordner der Welt |

Ein neu hingestelltes Radio ist still. Es spielt, sobald du Play drückst oder etwas einlegst.

**Musikordner:** Kopiere deine Dateien in den Ordner `crazypc/musik` im Weltordner (im Einzelspieler `saves/<Welt>/crazypc/musik`). Das Radio findet sie nach einer Sekunde, Unterordner gehen auch.

**USB-Stick:** Ein Stick hat seinen eigenen Ordner `crazypc/drives/<Nummer>` im Weltordner. Die Nummer steht im Tooltip des Sticks.

Mitspieler bekommen die Lieder automatisch vom Server, beim ersten Mal kurz verzögert. Sie werden im Ordner `crazypc_musik_cache` gespeichert und danach nicht mehr übertragen. Eine Datei darf höchstens 40 MB groß sein.

## Mit Simple Voice Chat
Ist die Mod **Simple Voice Chat** auf Server und Client installiert, läuft deine eigene Musik über den Voice-Chat: Alle hören dieselbe Stelle, und es muss nichts heruntergeladen werden. Die Lautstärke stellst du dann im Voice-Chat-Menü unter „Radio (CrazyPC)“ ein. Wer Simple Voice Chat nicht hat oder es stummschaltet, hört die Musik wie gewohnt über den Download.

> Auf einem reinen Server (ohne Einzelspieler) gehen über den Voice-Chat nur MP3 und WAV; OGG-Lieder laufen dort über den Download.

## Lieder von deinem PC
Mit **Simple Voice Chat** musst du nichts auf den Server hochladen:
1. Leg deine Lieder in den Ordner `crazypc_musik` in deinem Minecraft-Profil. Er entsteht, sobald du eine Welt oder einen Server betrittst. Unterordner zählen nicht.
2. Lass den Platz im Radio leer und drück im Radio-Fenster auf **PC**.
3. Drück auf Play. Das Lied geht jetzt zum Server und fängt an, sobald es da ist.

- Alle in der Nähe mit Simple Voice Chat hören mit. Ohne die Mod gibt es den Knopf nicht, und niemand bekommt deine Datei.
- Der Server löscht die Lieder beim nächsten Start wieder. Verlässt du den Server, sind sie weg.
- Andere Spieler sehen die Namen deiner Lieder und können sie auch auf Computern abspielen. Leg nur hinein, was alle sehen dürfen.
- Am Computer liegen sie unter `/spieler/<Name>`, siehe [music](music).

**Für Serverbetreiber:** Musik über den Voice-Chat kostet den Server Rechenzeit. Begrenzen kannst du das in den [Einstellungen](einstellungen) auf der Seite **Voice-Chat** oder mit diesen Befehlen, auch in der Serverkonsole. Beides wirkt sofort und bleibt gespeichert:

| Befehl | Wirkung |
|---|---|
| `/crazypc voice` | zeigt, was gerade gilt |
| `/crazypc voice off` / `on` | Voice-Chat für CrazyPC aus oder ein; aus heißt: Musik läuft über Minecraft |
| `/crazypc voice listed` | nur Spieler auf der Liste nutzen den Voice-Chat |
| `/crazypc voice everyone` | wieder alle |
| `/crazypc voice add <Spieler>` / `remove <Spieler>` | Liste ändern |

Wer nicht auf der Liste steht, hört die Musik trotzdem, nur eben über den Download. Mit Freunden reden geht immer, das regelt Simple Voice Chat selbst.

## Funk empfangen
Mit dem rechten Knopf wechselst du zwischen **Abspielen** (eigene Musik) und **Empfang**. Im Empfang stellst du mit **−** und **+** eine Frequenz von 1 bis 99 ein, oder mit dem Mausrad über der Anzeige (mit Umschalt in Zehnerschritten). Das Radio spielt dann mit, was ein Computer auf dieser Frequenz sendet.

Sendet ein Computer aus einem Netz mit [Sicherheitsblock](sicherheit), empfängst du ihn nur, wenn du dort mindestens **Hören** darfst.

Das Radio selbst kann nicht senden: Dafür brauchst du einen [Computer mit Soundkarte und Funkgerät](music).

## Mit Lua steuern
```lua
local r = peripheral.find("radio")
for i, titel in ipairs(r.list()) do print(i, titel) end
r.select(2)            -- Lied 2 abspielen
print(r.getState().title)
```

| Funktion | Bedeutung |
|---|---|
| `play()` / `stop()` | Wiedergabe an oder aus |
| `next()` / `previous()` | nächstes / voriges Lied |
| `select(n)` | Lied Nummer n aus `list()` spielen |
| `list()` | Titel aller Lieder der Quelle |
| `getState()` | Tabelle mit `playing`, `powered`, `title`, `frequency`, `volume`, `mode`, `source`, `track`, bei eigenen Liedern auch `position` und `length` in Sekunden |
| `setFrequency(f)` / `getFrequency()` | Frequenz 1–99 |
| `setVolume(v)` / `getVolume()` | Lautstärke dieses Radios, 0–100 |
| `setMode("play"/"receive")` | eigene Musik oder Empfang |

## Lautstärke
Jedes Radio hat unten rechts im Fenster seinen eigenen Regler: ziehen oder Mausrad. Er gilt für alle, die dieses Radio hören, auch beim Empfang. Schallplatten spielt Minecraft selbst, sie sind immer gleich laut.

> Nur für dich leiser stellst du Radios in den Minecraft-Einstellungen unter „Musikblöcke“.
