# Server-Konsole
Wenn es viele Server werden, steuerst du sie von einem Platz aus. Es gibt die Steuerung in zwei Stufen:

| | Server-Konsole | Holo-Steuertisch |
|---|---|---|
| Aussehen | Rack mit herausgezogener Konsolenschublade | Sockel mit schwebendem Hologramm |
| Server in der Liste | bis 16 | alle |
| Strom | 10 FE/t + 1 je Server | 30 FE/t + 1 je Server |
| Knöpfe „Alle an“ / „Alle aus“ | – | ja |
| Lua `startAll`, `stopAll`, `runAll` | – | ja |

@items crazypc:server_console crazypc:holo_console

## Einrichten
Schließe die Konsole mit einer **Netzwerkleitung** an dasselbe Netz wie deine [Server-Racks](server) und Computer an. Steht ein Rack, ein Computer oder eine zweite Konsole direkt daneben, geht es auch ohne Leitung. Rechtsklick öffnet die Übersicht.

Die Konsole leitet das Netz weiter: Eine Leitung auf der einen Seite hinein und auf einer anderen wieder hinaus. Verschiedene Leitungsfarben bleiben dabei getrennt.

Außerdem braucht sie **Strom**. Ohne Strom bleibt das Fenster dunkel und Befehle bewirken nichts. Die Server laufen weiter und das Netz bleibt verbunden.

## Die Übersicht
Für jeden Computer und jeden Einschub im Netz eine Zeile:

| Spalte | Bedeutung |
|---|---|
| Punkt | grün = läuft, grau = aus, rot = abgestürzt |
| Last | Auslastung des Prozessors |
| Temp. | Temperatur – gelb ab 60 °C, rot ab 80 °C |
| Tropfen | blau = Kühlwasser fließt, gelb = Wasserkühler ohne Wasser |

Oben rechts: wie viele Server laufen und ihre durchschnittliche Last. Mit dem Mausrad blätterst du.

## Knöpfe
- **An / Aus** – Server starten oder herunterfahren
- **Neu** – neu starten
- **>_** – die Konsole des Servers öffnen, **egal wie weit das Rack entfernt ist**, solange du an der Konsole stehst (8 Blöcke)

## Lua
Ein Computer im selben Netz findet die Konsole als Peripherie `server_console`:

```lua
local k = peripheral.find("server_console")
for _, s in ipairs(k.list()) do
  print(s.id, s.label, s.on, s.cpu .. " %", s.temperature .. " °C", s.water)
end
k.start(12)              -- Server 12 starten
k.stop(12)               -- herunterfahren
k.reboot(12)             -- neu starten
k.run(12, "backup")      -- Programm auf Server 12 starten (muss laufen)

-- nur Holo-Steuertisch: liefern die Anzahl
k.startAll()
k.stopAll()
k.runAll("update")       -- Programm auf alle laufenden Server verteilen
```

`list()` liefert je Server: `id`, `label`, `on`, `state` ("off", "running", "crashed"), `cpu` (Prozent), `temperature`, `water` ("none", "dry", "flowing") und `blade` (Einschub im Rack). Den eigenen Computer kann man nicht starten oder stoppen.

Zum Strom: `isPowered()`, `getEnergy()`, `getEnergyCapacity()` und `getEnergyUsage()` (FE/t). Ohne Strom ist `list()` leer.
