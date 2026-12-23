# Arbeitsspeicher (RAM)
Der Arbeitsspeicher legt fest, wie viel ein Programm gleichzeitig im Kopf behalten darf: Tabellen, Texte und Coroutinen.

@items crazypc:ram_1 crazypc:ram_2 crazypc:ram_3

## Die drei Stufen
| Stufe | Text | Coroutinen |
|---|---|---|
| 1 | 256 KB | 16 |
| 2 | 1 MB | 48 |
| 3 | 4 MB | 128 |

> Tipp: Der Computer hat zwei RAM-Plätze. Zwei Riegel zählen zusammen – zwei kleine sind also ein günstiger Zwischenschritt.

Wird es zu viel, bricht das Programm mit einer Fehlermeldung ab. Wie voll der Speicher ist, verrät `hw.getRamUsage()`.
