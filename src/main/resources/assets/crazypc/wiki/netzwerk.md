# Netzwerk
Mit Netzwerkleitungen hängst du Geräte zusammen, die nicht direkt nebeneinanderstehen. Ein Computer erreicht dann Monitore, Laufwerke und Lautsprecher am anderen Ende des Raums – und kann mit anderen Computern reden.

@items crazypc:network_cable_white crazypc:network_cable_lime crazypc:network_cable_orange crazypc:cable_adapter

## Farben trennen Netze
Gleiche Farbe, gleiches Netz. Eine rote und eine blaue Leitung verbinden sich nicht miteinander, auch wenn sie im selben Bündel liegen. So baust du mehrere getrennte Netze nebeneinander.

> Tipp: Gib jedem Bereich deiner Basis eine eigene Farbe, zum Beispiel Rot für die Lagerverwaltung und Grün für die Farm.

## Die Farbe wechseln
Soll eine rote Leitung im nächsten Raum schwarz weitergehen, nimmst du den **Farbadapter**:
1. Lege die rote Leitung bis zur Wand und die schwarze direkt im Block daneben weiter.
2. Klicke mit dem Farbadapter auf das Ende einer der beiden Leitungen.

Ab da sind beide ein Netz. Der Adapter braucht keinen Strom. Schleichen + Rechtsklick mit einem Farbadapter nimmt ihn wieder heraus.

Mehrere Farben verbinden, einzeln schalten oder nur Bestimmtes durchlassen kannst du mit einem [Switch oder Router](netzwerkgeraete).

## Geräte im Netz
Geräte an der Leitung bekommen einen festen Namen wie `monitor_0`, `drive_2` oder `speaker_1`. Du benutzt sie genauso wie Geräte direkt neben dem Computer:

```lua
for _, name in ipairs(peripheral.getNames()) do
  print(name .. ": " .. peripheral.getType(name))
end

local mon = peripheral.wrap("monitor_0")
mon.write("Hallo durchs Netzwerk!")
```

> Hinweis: Auch die [Grafikkarte](gpu) zählt Monitore an der Leitung mit. Ohne Grafikkarte steuert ein Computer nur einen Monitor an.

## Computer reden miteinander
Computer am selben Netz schicken sich Nachrichten – mehr dazu unter [network – Nachrichten](network).

```lua
network.broadcast("Hallo zusammen!")
local von, text = network.receive()
print(von .. " sagt: " .. text)
```
