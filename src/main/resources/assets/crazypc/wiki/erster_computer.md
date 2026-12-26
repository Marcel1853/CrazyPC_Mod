# Der erste Computer
Von den Rohstoffen bis zum ersten eigenen Programm.

1. **Computer bauen.** Du brauchst Plastikplatten, Eisenplatten, eine Glasscheibe und eine Platine – wie du dahin kommst, steht unter [Maschinen](maschinen). Stell ihn irgendwo hin, wo du ihn gut erreichst.
2. **Teile einsetzen.** Schleichen + Rechtsklick öffnet das Teile-Fenster. Ohne Prozessor, Arbeitsspeicher und Festplatte startet der Computer nicht.
3. **Strom anschließen.** Jede Energiequelle mit FE oder RF passt. Im Kreativmodus reicht die [Kreativ-Energiequelle](kreativ) direkt daneben.
4. **Einschalten.** Ein Rechtsklick öffnet CrazyOS. Ist der Computer noch aus, klickst du auf „Einschalten“.
5. **Losschreiben.** Im Terminal tippst du `edit hallo.lua` – und schon kann es losgehen.

## Diese Teile brauchst du mindestens
@items crazypc:cpu_1 crazypc:ram_1 crazypc:hdd

Die HDD ist die einfachste [Festplatte](speicher): Du baust sie direkt an der Werkbank. Eine SSD fährt schneller hoch, braucht aber einen Montageautomaten.

Eine [Grafikkarte](gpu) ist nicht nötig. Sie bringt aber Farben und Pixelgrafik mit – spätestens bei Spielen willst du eine haben.

## Dein erstes Programm
Schreib im Editor diese Zeilen:
```lua
local name = "Steve"
print("Hallo " .. name .. "!")
print("Heute ist Tag " .. os.day())
```
Speichern mit **Strg+S**, dann im Terminal einfach `hallo` eintippen:
```shell
hallo
```

> Tipp: Wenn ein Programm hängt, bricht **Strg+T** es ab.

Wie es weitergeht, erfährst du in [Lua in 5 Minuten](lua). Alles über die Programmiersprache steht unter [Die Sprache Lua](sprache).
