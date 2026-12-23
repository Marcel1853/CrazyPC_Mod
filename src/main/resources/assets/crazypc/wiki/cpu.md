# Prozessor (CPU)
Der Prozessor bestimmt, wie schnell dein Computer denkt: wie viele Lua-Schritte er in jedem Tick schafft.

@items crazypc:cpu_1 crazypc:cpu_2 crazypc:cpu_3

## Die drei Stufen
| Stufe | Schritte pro Tick | Strom | Wärme |
|---|---|---|---|
| 1 | 2 000 | gering | kaum |
| 2 | 6 000 | mittel | spürbar |
| 3 | 15 000 | hoch | viel |

Jede Stufe wird aus der vorigen gebaut.

> Achtung: Die Stufe-3-CPU wird unter Last richtig heiß. Plane mindestens einen [Lüfter](kuehlung) ein.

Wie sehr dein Prozessor gerade schuftet, zeigt `hw watch` im Terminal oder `hw.getCpuUsage()` in Lua.
