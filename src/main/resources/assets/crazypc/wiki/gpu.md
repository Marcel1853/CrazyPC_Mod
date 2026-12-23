# Grafikkarte (GPU)
Die Grafikkarte ist kein Muss – aber sie macht aus dem grauen Terminal einen bunten Bildschirm, auf dem du sogar einzelne Pixel malen kannst.

@items crazypc:gpu_1 crazypc:gpu_2 crazypc:gpu_3

## Was sie freischaltet
- **Farben** auf dem eigenen Bildschirm und auf erweiterten [Monitoren](monitor)
- **Pixelgrafik** über die Lua-API [gpu](grafik)
- **Mehr Monitore** gleichzeitig

## Die drei Stufen
| Stufe | Pixel pro Zeichen | Farben | Monitore |
|---|---|---|---|
| ohne | – | Graustufen | 1 |
| 1 | 2 × 3 | 16 | 2 |
| 2 | 4 × 6 | 16, frei einstellbar | 4 |
| 3 | 6 × 9 | 256 | 8 |

## Strom und Hitze
Solange sie zeichnet, braucht die Grafikkarte zusätzlich Strom und erzeugt Wärme. Je höher die Stufe und je mehr auf dem Bildschirm passiert, desto mehr.

> Tipp: Neugierig? Tipp im Terminal `grafik` ein – das Programm zeigt, was deine Karte kann.
