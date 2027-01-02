# CrazyPC live

*[English](README.md)*

Ein Beispiel für die Internet-Funktion `web` von CrazyPC: Ein Computer in Minecraft und eine Seite in deinem Browser steuern sich gegenseitig.

![Links Minecraft, rechts der Browser](bild.png)

| Seite | Was sie zeigt | Womit im Programm |
|---|---|---|
| Start | Lampen schalten, Text und Farbe schicken, Heimnetz-Schutz prüfen | `redstone`, `web.allowed` |
| Malen | ein Bild, an dem beide Seiten zugleich malen | `link.send`, `blit`, `monitor_touch` |
| Klavier | Töne in Minecraft und im Browser | `speaker.playNote` |
| Wetter | der Computer fragt selbst bei open-meteo.com nach | `web.get`, `web.link` |
| Werte | CPU, RAM, Temperatur und Strom als Verlauf | `hw` |

## Das brauchst du

- **Auf dem PC:** Python ab 3.9. Für den Tunnel dazu `ssh`, das bei Linux, macOS und Windows 10/11 meist schon dabei ist.
- **In Minecraft:** einen Computer, der ins Internet darf. Im Einzelspieler geht das sofort, auf einem Server gibt dich ein Betreiber mit `/crazypc web add <Name>` frei.
- **Am Computer, wenn du magst:** einen Monitor oben drauf (für die Farben eine Grafikkarte), links und rechts je eine Redstone-Lampe und einen Lautsprecher. Ohne Monitor läuft alles auf dem eigenen Bildschirm.

## So geht es

1. Diesen Ordner herunterladen und darin starten: `python3 server.py --tunnel`
2. Im Browser `http://localhost:8137` öffnen.
3. Das Programm in Minecraft holen: `import Marcel1853/CrazyPC_Mod/examples/web-live/live.lua`
4. Den Befehl eingeben, den der Server anzeigt: `live <adresse> <schlüssel>`

Der Computer merkt sich beides in `live.cfg`, danach genügt `live`. Nach einem Neustart des Tunnels gibt es eine neue Adresse, dann den neuen Befehl eingeben. `Strg+C` beendet Server und Tunnel.

## Warum ein Tunnel?

CrazyPC erreicht nur verschlüsselte Adressen im Internet. Dein Heimnetz ist immer gesperrt, damit kein Programm auf einem Minecraft-Server an deinen Router kommt. Der Tunnel gibt dem kleinen Server deshalb vorübergehend eine Internetadresse.

- `--tunnel` nutzt den fremden Dienst [localhost.run](https://localhost.run). Die Daten laufen über ihn, schick also nichts Geheimes.
- Von außen erreichbar ist nur der Zugang für Minecraft (Port 8138), und der verlangt den Schlüssel aus `key.txt`. Die Seite für den Browser bleibt auf deinem PC.
- Gib `key.txt` nicht weiter. Löschst du die Datei, entsteht beim nächsten Start ein neuer Schlüssel. In Minecraft steht er in `live.cfg`, schütze den Computer also, wenn andere herankommen.

Hast du einen eigenen Server mit `https`, lass den Tunnel weg und leite die Adresse auf Port 8138 weiter.

## Selbst erweitern

Alle Nachrichten sind kleine JSON-Tabellen mit einem `type`. Für etwas Neues brauchst du drei Stellen: `receive` in `live.lua`, `clean` in `server.py` (lässt nur Bekanntes durch) und `on` in `index.html`.

Erstellt mit KI (Claude Opus 5.6 von Anthropic über Claude Code). Wetterdaten: [Open-Meteo.com](https://open-meteo.com), CC BY 4.0.
